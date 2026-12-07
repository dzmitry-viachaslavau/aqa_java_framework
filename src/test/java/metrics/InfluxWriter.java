package metrics;

import config.Config;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Collects test results and sends them to InfluxDB 2, where the Grafana dashboards of
 * {@code docker-compose.monitoring.yml} read them.
 *
 * <p>Every result becomes one point of the measurement {@code test_result} in the InfluxDB line
 * protocol:
 *
 * <pre>
 * test_result,suite=api,class=api.brands.BrandsReadTest,test=...,status=passed,attempt=1,
 *     run_id=1234,branch=main,job=test-api duration_ms=153i 1764172800000
 * </pre>
 *
 * <p>Tags are what the dashboards group and filter by: {@code suite} (api, ui, karate),
 * {@code status} (passed, failed, aborted, skipped), {@code attempt} (1 for the first run, 2 and
 * more for Surefire reruns) and {@code run_id}. A test that has a failed and a passed attempt
 * with the same {@code run_id} is flaky. {@code run_id} is the GitLab pipeline id, or
 * {@code local-<start time>} outside CI, so all jobs of one pipeline make one run.
 *
 * <p>Results are buffered and sent in one request by {@link #flush()}. The writer is disabled
 * when {@link Config#influxUrl()} is not set: points are dropped and nothing is sent. A failed
 * request is logged and never fails the test run.
 *
 * <p>One instance per JVM ({@link #INSTANCE}), shared by {@link InfluxTestListener} and
 * {@link InfluxKarateHook}, and by {@link ApiLatencyFilter} for the {@code api_request}
 * points; all methods are thread-safe, so tests may report from parallel
 * threads.
 */
public final class InfluxWriter {

  /** The writer of this JVM. */
  public static final InfluxWriter INSTANCE = new InfluxWriter();

  private static final Logger LOG = LoggerFactory.getLogger(InfluxWriter.class);
  private static final String MEASUREMENT = "test_result";

  private final String url = Config.influxUrl();
  private final String runId = env("GITHUB_RUN_ID", "local-" + System.currentTimeMillis());
  private final String branch = env("GITHUB_REF_NAME", "local");
  private final String job = env("GITHUB_JOB", "local");
  private final String sha = shortSha(env("GITHUB_SHA", "local"));
  /** Attempts per test id: Surefire reruns a failed test in the same JVM. */
  private final Map<String, Integer> attempts = new ConcurrentHashMap<>();
  private final List<String> lines = new ArrayList<>();
  private final AtomicLong lastTimestamp = new AtomicLong();
  private final HttpClient http = HttpClient.newBuilder()
      .connectTimeout(Duration.ofSeconds(5))
      .build();

  private InfluxWriter() {
  }

  /**
   * Whether results are sent anywhere.
   *
   * @return {@code true} when {@link Config#influxUrl()} is set
   */
  public boolean enabled() {
    return url != null;
  }

  /**
   * Buffers the result of one test execution. The attempt number is counted here: the first
   * report of {@code testId} is attempt 1, a rerun of the same test is attempt 2 and so on.
   *
   * @param testId     id that stays the same between reruns of the test (the JUnit unique id,
   *                   or feature and scenario name for Karate)
   * @param suite      {@code api}, {@code ui} or {@code karate}
   * @param className  test class, or the feature file for Karate
   * @param testName   test method or scenario name
   * @param status     {@code passed}, {@code failed}, {@code aborted} or {@code skipped}
   * @param durationMs how long the test ran, in milliseconds
   */
  public void record(
      String testId,
      String suite,
      String className,
      String testName,
      String status,
      long durationMs) {
    if (!enabled()) {
      return;
    }
    int attempt = attempts.merge(testId, 1, Integer::sum);
    String line = MEASUREMENT
        + ",suite=" + tag(suite)
        + ",class=" + tag(className)
        + ",test=" + tag(testName)
        + ",status=" + tag(status)
        + ",attempt=" + attempt
        + runTags()
        + " duration_ms=" + durationMs + "i"
        + " " + System.currentTimeMillis();
    synchronized (lines) {
      lines.add(line);
    }
  }

  /**
   * Buffers a ready line protocol point for the tests bucket; it is sent by the next
   * {@link #flush()} together with the test results. Used by writers of other measurements, such
   * as {@link ApiLatencyFilter}. Does nothing when the writer is disabled.
   *
   * @param line one line protocol point with a millisecond timestamp
   */
  public void buffer(String line) {
    if (!enabled()) {
      return;
    }
    synchronized (lines) {
      lines.add(line);
    }
  }

  /**
   * The attempt number that the next {@link #record} of this test will get: 1 before its first
   * report, 2 before the first rerun and so on. Lets other measurements of a running test (UI
   * failures) carry the same {@code attempt} as its {@code test_result}.
   *
   * @param testId the JUnit unique id of the test
   * @return the attempt the test is running now
   */
  public int currentAttempt(String testId) {
    return attempts.getOrDefault(testId, 0) + 1;
  }

  /**
   * The current time in milliseconds, but always greater than the previous value handed out in
   * this JVM. InfluxDB keeps one point per series and timestamp, so writers whose points can end
   * in the same millisecond with the same tags (API requests, UI actions) use it to keep them all.
   *
   * @return unique, increasing millisecond timestamp
   */
  public long uniqueTimestamp() {
    long now = System.currentTimeMillis();
    return lastTimestamp.updateAndGet(last -> Math.max(now, last + 1));
  }

  /**
   * Sends the buffered results in one request and empties the buffer. Does nothing when the
   * writer is disabled or the buffer is empty. A failure is logged, not thrown.
   */
  public void flush() {
    List<String> batch;
    synchronized (lines) {
      if (lines.isEmpty()) {
        return;
      }
      batch = new ArrayList<>(lines);
      lines.clear();
    }
    write(Config.influxBucket(), batch);
  }

  /**
   * Tags that identify the current run, ready to append to a line protocol measurement:
   * {@code ,run_id=...,branch=...,job=...,sha=...}. Other writers (the Gatling report publisher)
   * use them so that their points can be joined with test results of the same run.
   *
   * @return run tags with a leading comma, values escaped
   */
  public String runTags() {
    return ",run_id=" + tag(runId)
        + ",branch=" + tag(branch)
        + ",job=" + tag(job)
        + ",sha=" + tag(sha);
  }

  /**
   * Sends line protocol points to a bucket in one request. Does nothing when the writer is
   * disabled or there are no points. A failure is logged, not thrown.
   *
   * @param bucket target bucket, e.g. {@link Config#influxBucket()} or
   *               {@link Config#influxPerfBucket()}
   * @param points line protocol lines with millisecond timestamps
   * @return {@code true} when InfluxDB accepted the points
   */
  public boolean write(String bucket, List<String> points) {
    if (!enabled() || points.isEmpty()) {
      return false;
    }
    String body = String.join("\n", points);
    try {
      HttpRequest request = HttpRequest.newBuilder(URI.create(url + "/api/v2/write"
              + "?org=" + encode(Config.influxOrg())
              + "&bucket=" + encode(bucket)
              + "&precision=ms"))
          .timeout(Duration.ofSeconds(10))
          .header("Authorization", "Token " + Config.influxToken())
          .header("Content-Type", "text/plain; charset=utf-8")
          .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8))
          .build();
      HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
      if (response.statusCode() >= 300) {
        LOG.warn("InfluxDB rejected points: {} {}", response.statusCode(), response.body());
        return false;
      }
      return true;
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      LOG.warn("Sending points to InfluxDB was interrupted");
    } catch (Exception e) {
      LOG.warn("Cannot send points to InfluxDB at {}: {}", url, e.toString());
    }
    return false;
  }

  /**
   * Escapes a tag value for the line protocol: comma, equals sign and space get a backslash, a
   * line break becomes a space, and an empty value (not allowed in a tag) becomes
   * {@code unknown}.
   *
   * @param value raw tag value, may be {@code null}
   * @return value safe to put after {@code tag=}
   */
  public static String tag(String value) {
    if (value == null || value.isBlank()) {
      return "unknown";
    }
    return value
        .replace("\\", "\\\\")
        .replace("\r", " ")
        .replace("\n", " ")
        .replace(",", "\\,")
        .replace("=", "\\=")
        .replace(" ", "\\ ");
  }

  private static String encode(String value) {
    return URLEncoder.encode(value, StandardCharsets.UTF_8);
  }

  private static String shortSha(String value) {
    return value.length() > 7 ? value.substring(0, 7) : value;
  }

  private static String env(String name, String defaultValue) {
    String value = System.getenv(name);
    return (value == null || value.isBlank()) ? defaultValue : value;
  }
}
