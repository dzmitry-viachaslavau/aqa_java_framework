package metrics;

import config.Config;
import config.DriverFactory;
import org.junit.jupiter.api.extension.AfterEachCallback;
import org.junit.jupiter.api.extension.AfterTestExecutionCallback;
import org.junit.jupiter.api.extension.BeforeEachCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.openqa.selenium.Capabilities;
import org.openqa.selenium.HasCapabilities;
import org.openqa.selenium.support.events.WebDriverListener;

import java.util.Arrays;

/**
 * JUnit 5 extension that writes the per-test UI metrics of the Grafana dashboard "UI tests" and
 * tells {@link UiActionListener} which test is running.
 *
 * <p>Measurements, all in the tests bucket with the run tags of {@link InfluxWriter#runTags()}:
 *
 * <ul>
 *   <li>{@code ui_session}: how long the browser took to start ({@code start_ms}), with tags
 *       {@code browser}, {@code browser_version} and {@code mode} ({@code local},
 *       {@code headless} or {@code remote}). Written by {@link #browserStarted(long)}, which
 *       {@code BaseUITest} calls right after {@link DriverFactory#create}.</li>
 *   <li>{@code ui_failure}: a test method that threw. Tags {@code exception} (simple class
 *       name), {@code page} and {@code method} (the Page Object method on the exception's stack,
 *       or {@code test} and the test method when the test itself threw) and {@code attempt}, the
 *       same as in its {@code test_result}; field {@code message}, the first line, at most 200
 *       characters.</li>
 * </ul>
 *
 * <p>Registered on {@code BaseUITest} with {@code @ExtendWith}. Its {@code beforeEach} runs
 * before the {@code @BeforeEach} methods of the class, so the test is known when the browser
 * starts. Does nothing unless {@code INFLUX_URL} is set; then {@link #listeners()} is empty and
 * the driver is not decorated at all.
 */
public class UiMetricsExtension
    implements BeforeEachCallback, AfterTestExecutionCallback, AfterEachCallback {

  private static final int MESSAGE_LENGTH = 200;
  /** Class and test name of the test running in this thread, already escaped as tag values. */
  private static final ThreadLocal<String[]> CURRENT = new ThreadLocal<>();

  /**
   * Listeners for {@link DriverFactory#create}: a new {@link UiActionListener} when metrics are
   * sent, nothing otherwise.
   *
   * @return listeners to attach to the browser of the next test
   */
  public static WebDriverListener[] listeners() {
    return InfluxWriter.INSTANCE.enabled()
        ? new WebDriverListener[] {new UiActionListener()}
        : new WebDriverListener[0];
  }

  /**
   * Writes the {@code ui_session} point of the browser that has just started for the current
   * test.
   *
   * @param startMs how long {@link DriverFactory#create} took, in milliseconds
   */
  public static void browserStarted(long startMs) {
    InfluxWriter writer = InfluxWriter.INSTANCE;
    if (!writer.enabled()) {
      return;
    }
    try {
      String browser = "unknown";
      String version = "unknown";
      if (DriverFactory.get() instanceof HasCapabilities driver) {
        Capabilities caps = driver.getCapabilities();
        browser = caps.getBrowserName();
        version = caps.getBrowserVersion();
      }
      String mode = Config.remoteUrl() != null ? "remote" : Config.headless() ? "headless" : "local";
      writer.buffer("ui_session"
          + ",browser=" + InfluxWriter.tag(browser)
          + ",browser_version=" + InfluxWriter.tag(version)
          + ",mode=" + mode
          + testTags()
          + writer.runTags()
          + " start_ms=" + startMs + "i"
          + " " + writer.uniqueTimestamp());
    } catch (RuntimeException ignored) {
      // metrics must never break a test
    }
  }

  /**
   * Class and test tags of the test running in this thread, ready to append to a line protocol
   * point: {@code ,class=...,test=...}. The test name is built as in {@link InfluxTestListener},
   * so the points join with {@code test_result}.
   *
   * @return tags with a leading comma; {@code unknown} values outside a test
   */
  static String testTags() {
    String[] test = CURRENT.get();
    return test == null
        ? ",class=unknown,test=unknown"
        : ",class=" + test[0] + ",test=" + test[1];
  }

  @Override
  public void beforeEach(ExtensionContext context) {
    String method = context.getRequiredTestMethod().getName();
    boolean parameterized = context.getUniqueId().contains("[test-template-invocation:");
    String testName = parameterized
        ? method + " " + context.getDisplayName()
        : context.getDisplayName();
    CURRENT.set(new String[] {
        InfluxWriter.tag(context.getRequiredTestClass().getName()), InfluxWriter.tag(testName)});
  }

  @Override
  public void afterTestExecution(ExtensionContext context) {
    InfluxWriter writer = InfluxWriter.INSTANCE;
    if (!writer.enabled() || context.getExecutionException().isEmpty()) {
      return;
    }
    try {
      Throwable error = context.getExecutionException().get();
      String[] where = UiActionListener.caller(Arrays.stream(error.getStackTrace())
          .map(f -> new String[] {f.getClassName(), f.getMethodName()})
          .toList());
      writer.buffer("ui_failure"
          + ",exception=" + InfluxWriter.tag(error.getClass().getSimpleName())
          + ",page=" + InfluxWriter.tag(where[0])
          + ",method=" + InfluxWriter.tag(where[1])
          + ",attempt=" + writer.currentAttempt(context.getUniqueId())
          + testTags()
          + writer.runTags()
          + " message=\"" + message(error) + "\""
          + " " + writer.uniqueTimestamp());
    } catch (RuntimeException ignored) {
      // metrics must never break a test
    }
  }

  @Override
  public void afterEach(ExtensionContext context) {
    CURRENT.remove();
  }

  /**
   * First line of the error message, shortened and escaped for a line protocol string field.
   *
   * @param error the failure
   * @return message without quotes problems, at most {@value #MESSAGE_LENGTH} characters
   */
  private static String message(Throwable error) {
    String text = error.getMessage() == null ? "" : error.getMessage().strip();
    int lineBreak = text.indexOf('\n');
    if (lineBreak >= 0) {
      text = text.substring(0, lineBreak).strip();
    }
    if (text.length() > MESSAGE_LENGTH) {
      text = text.substring(0, MESSAGE_LENGTH);
    }
    return text.replace("\\", "\\\\").replace("\"", "\\\"").replace("\r", " ");
  }
}
