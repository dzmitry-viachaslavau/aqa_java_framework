package aws.parser;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.SQSBatchResponse;
import com.amazonaws.services.lambda.runtime.events.SQSEvent;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.services.cloudwatch.CloudWatchClient;
import software.amazon.awssdk.services.cloudwatch.model.Dimension;
import software.amazon.awssdk.services.cloudwatch.model.MetricDatum;
import software.amazon.awssdk.services.cloudwatch.model.StandardUnit;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.S3Object;

import java.io.IOException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * SQS-triggered Lambda: a run's {@code run.json} marker lands in S3, S3 sends an event to SQS, and this handler
 * reads the run's Allure results, sends the totals to CloudWatch and writes {@code summary.json} next to them.
 * <p>
 * Expected layout in the bucket:
 * <pre>
 * runs/&lt;runId&gt;/allure-results/*-result.json
 * runs/&lt;runId&gt;/run.json        written last: {"suite":"api","branch":"main","commit":"..."}
 * runs/&lt;runId&gt;/summary.json    written by this handler
 * </pre>
 * A message that fails is reported back as a batch item failure, so only it is retried; after 3 attempts SQS moves
 * it to the DLQ.
 */
public class ResultsParserHandler implements RequestHandler<SQSEvent, SQSBatchResponse> {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    // created once per Lambda container and reused by warm invocations
    private final S3Client s3;
    private final CloudWatchClient cloudWatch;
    private final String namespace;

    public ResultsParserHandler() {
        // LocalStack passes AWS_ENDPOINT_URL to its Lambdas; the SDK picks the endpoint up by itself, and
        // path-style URLs avoid DNS for <bucket>.localhost
        boolean local = System.getenv("AWS_ENDPOINT_URL") != null;
        this.s3 = S3Client.builder()
                .httpClient(UrlConnectionHttpClient.create())
                .forcePathStyle(local)
                .build();
        this.cloudWatch = CloudWatchClient.builder().httpClient(UrlConnectionHttpClient.create()).build();
        this.namespace = System.getenv().getOrDefault("METRICS_NAMESPACE", "AQA/TestRuns");
    }

    ResultsParserHandler(S3Client s3, CloudWatchClient cloudWatch, String namespace) {
        this.s3 = s3;
        this.cloudWatch = cloudWatch;
        this.namespace = namespace;
    }

    @Override
    public SQSBatchResponse handleRequest(SQSEvent event, Context context) {
        List<SQSBatchResponse.BatchItemFailure> failures = new ArrayList<>();
        for (SQSEvent.SQSMessage message : event.getRecords()) {
            try {
                String bucket = bucketOf(message.getBody());
                for (String key : S3Events.markerKeys(message.getBody())) {
                    RunSummary summary = parseRun(bucket, key);
                    publish(summary);
                    s3.putObject(b -> b.bucket(bucket).key(S3Events.runPrefix(key) + "summary.json")
                                    .contentType("application/json"),
                            RequestBody.fromBytes(MAPPER.writeValueAsBytes(summaryJson(summary))));
                    context.getLogger().log("Parsed " + key + ": " + summary);
                }
            } catch (Exception e) {
                context.getLogger().log("Failed message " + message.getMessageId() + ": " + e);
                failures.add(new SQSBatchResponse.BatchItemFailure(message.getMessageId()));
            }
        }
        return new SQSBatchResponse(failures);
    }

    RunSummary parseRun(String bucket, String markerKey) throws IOException {
        String prefix = S3Events.runPrefix(markerKey);
        JsonNode marker = readJson(bucket, markerKey);
        List<JsonNode> results = new ArrayList<>();
        // the paginator follows continuation tokens: a full run has more than 1000 objects with attachments
        for (S3Object object : s3.listObjectsV2Paginator(b -> b.bucket(bucket).prefix(prefix + "allure-results/")).contents()) {
            if (object.key().endsWith("-result.json")) {
                results.add(readJson(bucket, object.key()));
            }
        }
        return AllureResults.summarize(S3Events.runId(markerKey), marker.path("suite").asText("all"), results);
    }

    private void publish(RunSummary summary) {
        Dimension suite = Dimension.builder().name("Suite").value(summary.suite()).build();
        Instant now = Instant.now();
        List<MetricDatum> data = List.of(
                datum("Tests", summary.total(), StandardUnit.COUNT, suite, now),
                datum("Passed", summary.passed(), StandardUnit.COUNT, suite, now),
                datum("Failed", summary.failed(), StandardUnit.COUNT, suite, now),
                datum("Broken", summary.broken(), StandardUnit.COUNT, suite, now),
                datum("Skipped", summary.skipped(), StandardUnit.COUNT, suite, now),
                datum("PassRate", summary.passRate(), StandardUnit.PERCENT, suite, now),
                datum("DurationSeconds", summary.durationMs() / 1000.0, StandardUnit.SECONDS, suite, now));
        cloudWatch.putMetricData(b -> b.namespace(namespace).metricData(data));
    }

    private static MetricDatum datum(String name, double value, StandardUnit unit, Dimension dimension, Instant time) {
        return MetricDatum.builder().metricName(name).value(value).unit(unit).dimensions(dimension).timestamp(time).build();
    }

    private JsonNode readJson(String bucket, String key) throws IOException {
        return MAPPER.readTree(s3.getObjectAsBytes(b -> b.bucket(bucket).key(key)).asByteArray());
    }

    private static String bucketOf(String sqsBody) throws IOException {
        return MAPPER.readTree(sqsBody).path("Records").path(0).path("s3").path("bucket").path("name").asText();
    }

    private static Map<String, Object> summaryJson(RunSummary s) {
        return Map.of("runId", s.runId(), "suite", s.suite(), "total", s.total(), "passed", s.passed(),
                "failed", s.failed(), "broken", s.broken(), "skipped", s.skipped(),
                "passRate", s.passRate(), "durationMs", s.durationMs());
    }
}
