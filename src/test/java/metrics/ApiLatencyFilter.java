package metrics;

import io.restassured.filter.Filter;
import io.restassured.filter.FilterContext;
import io.restassured.response.Response;
import io.restassured.specification.FilterableRequestSpecification;
import io.restassured.specification.FilterableResponseSpecification;

import java.util.Locale;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import java.util.regex.Pattern;

/**
 * RestAssured filter that reports the response time of every API request to InfluxDB through
 * {@link InfluxWriter}, for the Grafana dashboard "API latency".
 *
 * <p>Every request becomes one point of the measurement {@code api_request} in the tests bucket:
 *
 * <pre>
 * api_request,method=GET,endpoint=/brands/{id},status=200,status_class=2xx,
 *     run_id=1234,branch=main,job=test-api,sha=964e505 duration_ms=42i 1764172800000
 * </pre>
 *
 * <p>{@code endpoint} is the path template the client was called with ({@code /brands/{id}}),
 * not the resolved path, so all requests to one endpoint make one series whatever the id. The
 * query string is dropped. A path built by concatenation still groups: segments that look like
 * an id (a ULID, a number or a UUID) are replaced with {@code {id}}.
 *
 * <p>The time is the one RestAssured measured for the HTTP exchange itself
 * ({@link Response#getTimeIn(TimeUnit)}), so logging and Allure filters do not add to it,
 * whatever their order. A request that fails without a response (connection error) is not
 * reported.
 *
 * <p>Points go into the same buffer as the test results and are sent with them when the test
 * plan finishes. Several requests can end in the same millisecond with the same tags, and
 * InfluxDB keeps only one point per series and timestamp, so the timestamps are made unique and
 * increasing within the JVM. Does nothing unless {@code INFLUX_URL} is set.
 */
public class ApiLatencyFilter implements Filter {

  private static final String MEASUREMENT = "api_request";
  private static final Pattern ID_SEGMENT = Pattern.compile(
      "(?i)^([0-9A-HJKMNP-TV-Z]{26}|\\d+|[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12})$");
  private static final AtomicLong LAST_TIMESTAMP = new AtomicLong();

  @Override
  public Response filter(
      FilterableRequestSpecification request,
      FilterableResponseSpecification response,
      FilterContext context) {
    Response result = context.next(request, response);
    InfluxWriter writer = InfluxWriter.INSTANCE;
    if (writer.enabled()) {
      int status = result.statusCode();
      String line = MEASUREMENT
          + ",method=" + InfluxWriter.tag(request.getMethod().toUpperCase(Locale.ROOT))
          + ",endpoint=" + InfluxWriter.tag(endpoint(request.getUserDefinedPath()))
          + ",status=" + status
          + ",status_class=" + (status / 100) + "xx"
          + writer.runTags()
          + " duration_ms=" + result.getTimeIn(TimeUnit.MILLISECONDS) + "i"
          + " " + nextTimestamp();
      writer.buffer(line);
    }
    return result;
  }

  /**
   * Turns the path the client was called with into the {@code endpoint} tag: no query string,
   * a leading slash, no trailing slash, and id-like segments replaced with {@code {id}}.
   *
   * @param path user-defined path, e.g. {@code /users?page={page}} or {@code /brands/01JF...}
   * @return endpoint template, e.g. {@code /users} or {@code /brands/{id}}
   */
  static String endpoint(String path) {
    if (path == null || path.isBlank()) {
      return "/";
    }
    String clean = path.split("\\?", 2)[0];
    StringBuilder out = new StringBuilder();
    for (String segment : clean.split("/")) {
      if (segment.isEmpty()) {
        continue;
      }
      out.append('/').append(ID_SEGMENT.matcher(segment).matches() ? "{id}" : segment);
    }
    return out.isEmpty() ? "/" : out.toString();
  }

  /**
   * The current time in milliseconds, but always greater than the previous value handed out, so
   * two points of one series never share a timestamp.
   *
   * @return unique, increasing millisecond timestamp
   */
  private static long nextTimestamp() {
    long now = System.currentTimeMillis();
    return LAST_TIMESTAMP.updateAndGet(last -> Math.max(now, last + 1));
  }
}
