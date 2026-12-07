package lambda;

import static org.junit.platform.engine.discovery.DiscoverySelectors.selectPackage;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.platform.launcher.LauncherDiscoveryRequest;
import org.junit.platform.launcher.TagFilter;
import org.junit.platform.launcher.core.LauncherDiscoveryRequestBuilder;
import org.junit.platform.launcher.core.LauncherFactory;
import org.junit.platform.launcher.listeners.SummaryGeneratingListener;
import org.junit.platform.launcher.listeners.TestExecutionSummary;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.services.s3.S3Client;

/**
 * Lambda that runs one suite of the API tests and uploads its Allure results to S3.
 *
 * <p>The function package is the framework itself: the test classes plus every test dependency
 * (built with {@code mvn package -Plambda -DskipTests}). JUnit runs through the Platform Launcher,
 * the same engine Surefire uses, so tags, {@code junit-platform.properties} (parallel classes) and
 * the Allure and InfluxDB listeners behave as in CI. Only the {@code api} package is scanned: UI
 * tests need a browser, which a Lambda does not have.
 *
 * <p>Input (from Step Functions or {@code aws lambda invoke}):
 * <pre>{"runId": "42", "suite": "smoke", "tags": "smoke & !db"}</pre>
 * {@code tags} is a JUnit tag expression; {@code db} tests are excluded because they need direct
 * access to the database. The API URL comes from the function's {@code API_URL} variable (read by
 * {@code config.Config}).
 *
 * <p>Output: the totals of the suite, for the Choice state of the state machine. Results are written
 * to {@code runs/<runId>/allure-results/} in {@code RESULTS_BUCKET}, where the results parser picks
 * them up once the {@code run.json} marker is written.
 */
public class TestRunnerHandler implements RequestHandler<Map<String, String>, Map<String, Object>> {

  /** Lambda can write only to /tmp; the folder is emptied before each run of a warm container. */
  private static final Path RESULTS = Path.of("/tmp/allure-results");

  static {
    // Allure reads the folder once, when its lifecycle is first used, so it is set before any test
    System.setProperty("allure.results.directory", RESULTS.toString());
  }

  private final S3Client s3;
  private final String bucket;

  public TestRunnerHandler() {
    // LocalStack passes AWS_ENDPOINT_URL to its Lambdas; path-style URLs avoid DNS for the bucket
    this.s3 = S3Client.builder()
        .httpClient(UrlConnectionHttpClient.create())
        .forcePathStyle(System.getenv("AWS_ENDPOINT_URL") != null)
        .build();
    this.bucket = System.getenv("RESULTS_BUCKET");
  }

  @Override
  public Map<String, Object> handleRequest(Map<String, String> input, Context context) {
    String runId = require(input, "runId");
    String suite = input.getOrDefault("suite", "smoke");
    String tags = input.getOrDefault("tags", "smoke & !db");

    clean(RESULTS);
    LauncherDiscoveryRequest request = LauncherDiscoveryRequestBuilder.request()
        .selectors(selectPackage("api"))
        .filters(TagFilter.includeTags(tags))
        .build();
    SummaryGeneratingListener summary = new SummaryGeneratingListener();
    LauncherFactory.create().execute(request, summary);
    TestExecutionSummary result = summary.getSummary();
    result.getFailures().forEach(f -> context.getLogger().log(
        "FAILED " + f.getTestIdentifier().getDisplayName() + ": " + f.getException()));

    int uploaded = upload(runId);
    context.getLogger().log("Suite " + suite + " (" + tags + "): " + result.getTestsSucceededCount()
        + "/" + result.getTestsFoundCount() + " passed, " + uploaded + " files uploaded");

    Map<String, Object> output = new LinkedHashMap<>();
    output.put("runId", runId);
    output.put("suite", suite);
    output.put("found", result.getTestsFoundCount());
    output.put("succeeded", result.getTestsSucceededCount());
    output.put("failed", result.getTestsFailedCount());
    output.put("aborted", result.getTestsAbortedCount());
    output.put("skipped", result.getTestsSkippedCount());
    return output;
  }

  /** Uploads every file of the results folder; file names are UUIDs, so suites do not clash. */
  private int upload(String runId) {
    try (Stream<Path> files = Files.list(RESULTS)) {
      List<Path> list = files.filter(Files::isRegularFile).toList();
      for (Path file : list) {
        String key = "runs/" + runId + "/allure-results/" + file.getFileName();
        s3.putObject(b -> b.bucket(bucket).key(key), file);
      }
      return list.size();
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }

  private static void clean(Path dir) {
    try {
      if (Files.exists(dir)) {
        try (Stream<Path> paths = Files.walk(dir)) {
          paths.sorted(Comparator.reverseOrder()).forEach(p -> p.toFile().delete());
        }
      }
      Files.createDirectories(dir);
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }

  private static String require(Map<String, String> input, String key) {
    String value = input.get(key);
    if (value == null || value.isBlank()) {
      throw new IllegalArgumentException("Input field '" + key + "' is required");
    }
    return value;
  }
}
