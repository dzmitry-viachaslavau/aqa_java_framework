package metrics;

import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.net.URI;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * WebDriver listener that reports UI actions and page loads to InfluxDB through
 * {@link InfluxWriter}, for the Grafana dashboard "UI tests". Attached to the browser by
 * {@code BaseUITest} through {@link UiMetricsExtension#listeners()}.
 *
 * <p>Every action of a test ({@code get}, {@code navigate.to}, {@code click}, {@code sendKeys},
 * {@code clear}, {@code submit}) becomes one point of the measurement {@code ui_action}:
 *
 * <pre>
 * ui_action,action=click,page=LoginPage,method=loginAs,outcome=ok,class=ui.LoginTest,
 *     test=...,run_id=1234,branch=main,job=test-ui,sha=964e505 duration_ms=87i 1764172800000
 * </pre>
 *
 * <p>{@code page} and {@code method} name the Page Object method that made the call, found on
 * the call stack, so the dashboard can say which step of which page is slow without any change
 * in the Page Objects. Calls of {@code BasePage} helpers are counted to the page that called
 * them. A call made outside the Page Objects gets {@code page=test} and the test method.
 * {@code outcome} is {@code error} when the call threw (element not interactable, stale element
 * and so on). Lookups ({@code findElement}) are not counted: explicit waits poll them every
 * half a second, so they would measure the wait loop, not the page.
 *
 * <p>After every {@code get} and {@code navigate.to} the listener reads the Navigation Timing of
 * the new document from the browser and writes a point of {@code ui_page_load}: {@code url} is
 * the path template ({@code /product/{id}}), fields {@code ttfb_ms}, {@code dom_ready_ms},
 * {@code load_ms}, {@code fcp_ms} (first contentful paint, missing when the browser has none)
 * and {@code transfer_kb}.
 *
 * <p>One listener belongs to one browser: {@code BaseUITest} creates a new one per test.
 * Listener callbacks run in the test's thread, so the class and test tags come from
 * {@link UiMetricsExtension#currentTest()}. A failure of the metrics is never passed to the test.
 */
public class UiActionListener implements org.openqa.selenium.support.events.WebDriverListener {

  private static final Set<String> ELEMENT_ACTIONS = Set.of("click", "sendKeys", "clear", "submit");
  private static final Pattern LAMBDA = Pattern.compile("lambda\\$(.+?)\\$\\d+");
  private static final Pattern AJC_BODY = Pattern.compile("_aroundBody\\d+$");
  private static final String NAVIGATION_TIMING = """
      const n = performance.getEntriesByType('navigation')[0];
      if (!n) { return null; }
      const fcp = performance.getEntriesByName('first-contentful-paint')[0];
      return [n.responseStart - n.startTime, n.domContentLoadedEventEnd - n.startTime,
          n.loadEventEnd - n.startTime, fcp ? fcp.startTime : -1, n.transferSize];
      """;

  /** Start of the action in progress in this thread, in nanoseconds; 0 when none. */
  private final ThreadLocal<Long> startedAt = ThreadLocal.withInitial(() -> 0L);
  /** URL opened by the call that is finishing in this thread, read in afterAnyCall. */
  private final ThreadLocal<String> loadedUrl = new ThreadLocal<>();
  /** The real driver this listener is attached to, seen on its first call. */
  private volatile WebDriver driver;

  @Override
  public void beforeAnyCall(Object target, Method method, Object[] args) {
    if (target instanceof WebDriver real) {
      // navigate() is called on the driver before navigate().to(url): keep it for afterTo
      driver = real;
    }
    if (action(target, method) != null) {
      startedAt.set(System.nanoTime());
    }
  }

  @Override
  public void afterAnyCall(Object target, Method method, Object[] args, Object result) {
    finish(target, method, "ok");
    // afterGet / afterTo run before this callback: reading the timing there would add the
    // script to the duration of the get
    String url = loadedUrl.get();
    if (url != null) {
      loadedUrl.remove();
      if (driver != null) {
        pageLoaded(driver, url);
      }
    }
  }

  @Override
  public void onError(
      Object target, Method method, Object[] args, InvocationTargetException e) {
    finish(target, method, "error");
  }

  @Override
  public void afterGet(WebDriver driver, String url) {
    loadedUrl.set(url);
  }

  @Override
  public void afterTo(WebDriver.Navigation navigation, String url) {
    loadedUrl.set(url);
  }

  /**
   * Writes the {@code ui_action} point of a finished call, when it is a counted action.
   *
   * @param target  the driver, element or navigation that was called
   * @param method  the called method
   * @param outcome {@code ok} or {@code error}
   */
  private void finish(Object target, Method method, String outcome) {
    String action = action(target, method);
    long start = startedAt.get();
    if (action == null || start == 0) {
      return;
    }
    startedAt.set(0L);
    try {
      long durationMs = (System.nanoTime() - start) / 1_000_000;
      InfluxWriter writer = InfluxWriter.INSTANCE;
      String[] caller = caller(StackWalker.getInstance().walk(frames -> frames
          .map(f -> new String[] {f.getClassName(), f.getMethodName()})
          .toList()));
      writer.buffer("ui_action"
          + ",action=" + action
          + ",page=" + InfluxWriter.tag(caller[0])
          + ",method=" + InfluxWriter.tag(caller[1])
          + ",outcome=" + outcome
          + UiMetricsExtension.testTags()
          + writer.runTags()
          + " duration_ms=" + durationMs + "i"
          + " " + writer.uniqueTimestamp());
    } catch (RuntimeException ignored) {
      // metrics must never break a test
    }
  }

  /**
   * Reads the Navigation Timing of the document that has just loaded and writes a
   * {@code ui_page_load} point.
   *
   * @param driver the real driver (listener callbacks get the undecorated one, so this script is
   *               not reported as an action)
   * @param url    the URL that was opened
   */
  private void pageLoaded(WebDriver driver, String url) {
    try {
      if (!(driver instanceof JavascriptExecutor js)
          || !(js.executeScript(NAVIGATION_TIMING) instanceof List<?> t) || t.size() < 5) {
        return;
      }
      InfluxWriter writer = InfluxWriter.INSTANCE;
      double fcp = number(t.get(3));
      writer.buffer("ui_page_load"
          + ",url=" + InfluxWriter.tag(ApiLatencyFilter.endpoint(URI.create(url).getPath()))
          + UiMetricsExtension.testTags()
          + writer.runTags()
          + " ttfb_ms=" + Math.round(number(t.get(0))) + "i"
          + ",dom_ready_ms=" + Math.round(number(t.get(1))) + "i"
          + ",load_ms=" + Math.round(number(t.get(2))) + "i"
          + (fcp >= 0 ? ",fcp_ms=" + Math.round(fcp) + "i" : "")
          + ",transfer_kb=" + Math.round(number(t.get(4)) / 1024) + "i"
          + " " + writer.uniqueTimestamp());
    } catch (RuntimeException ignored) {
      // metrics must never break a test
    }
  }

  /**
   * The name of the counted action, or {@code null} for calls that are not counted.
   *
   * @param target the called object
   * @param method the called method
   * @return {@code get}, {@code navigate.to}, {@code click}, {@code sendKeys}, {@code clear},
   *         {@code submit} or {@code null}
   */
  private static String action(Object target, Method method) {
    String name = method.getName();
    if (target instanceof WebElement) {
      return ELEMENT_ACTIONS.contains(name) ? name : null;
    }
    if (target instanceof WebDriver.Navigation) {
      return "to".equals(name) ? "navigate.to" : null;
    }
    if (target instanceof WebDriver) {
      return "get".equals(name) ? "get" : null;
    }
    return null;
  }

  /**
   * Finds the Page Object method on a call stack: the first frame of a class in the package
   * {@code pages}, other than the {@code BasePage} helpers. Without one, the first frame of a
   * class in the package {@code ui} (the test itself) gives {@code page=test}.
   *
   * @param frames class and method name of each frame, innermost first
   * @return page (simple class name, or {@code test}) and method; {@code unknown} when neither
   *         is on the stack
   */
  static String[] caller(List<String[]> frames) {
    for (String[] frame : frames) {
      String cls = frame[0];
      if (cls.startsWith("pages.") && !cls.equals("pages.BasePage") && !cls.contains("$AjcClosure")) {
        String simple = cls.substring(cls.lastIndexOf('.') + 1);
        int inner = simple.indexOf('$');
        return new String[] {inner > 0 ? simple.substring(0, inner) : simple, cleanMethod(frame[1])};
      }
    }
    return Stream.of(frames.toArray(String[][]::new))
        .filter(f -> f[0].startsWith("ui.") && !f[0].startsWith("ui.support."))
        .findFirst()
        .map(f -> new String[] {"test", cleanMethod(f[1])})
        .orElse(new String[] {"unknown", "unknown"});
  }

  private static String cleanMethod(String name) {
    Matcher lambda = LAMBDA.matcher(name);
    String method = lambda.find() ? lambda.group(1) : name;
    return AJC_BODY.matcher(method).replaceFirst("");
  }

  private static double number(Object value) {
    return value instanceof Number n ? n.doubleValue() : -1;
  }
}
