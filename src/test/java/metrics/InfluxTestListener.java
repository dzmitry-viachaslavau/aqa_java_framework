package metrics;

import org.junit.platform.engine.TestExecutionResult;
import org.junit.platform.engine.TestTag;
import org.junit.platform.engine.support.descriptor.MethodSource;
import org.junit.platform.launcher.TestExecutionListener;
import org.junit.platform.launcher.TestIdentifier;
import org.junit.platform.launcher.TestPlan;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * JUnit Platform listener that reports every JUnit test to InfluxDB through
 * {@link InfluxWriter}: suite, class, name, status, attempt and duration.
 *
 * <p>Registered through {@code META-INF/services/org.junit.platform.launcher.TestExecutionListener},
 * so it works for every test without {@code @ExtendWith} and for any way of starting them (Maven,
 * IDE). It does nothing unless {@code INFLUX_URL} is set.
 *
 * <p>Surefire runs failed tests again in the same JVM ({@code rerunFailingTestsCount}); each rerun
 * goes through this listener once more and is written as the next attempt, which is how the
 * dashboards see flaky tests. The buffer is sent when a test plan has finished, which Surefire
 * reports after the main run and after every rerun.
 *
 * <p>The Karate runner test ({@code @Tag("karate")}) is skipped: {@link InfluxKarateHook} reports
 * its scenarios one by one instead of one JUnit test for all of them.
 */
public class InfluxTestListener implements TestExecutionListener {

  private final Map<String, Long> startedAt = new ConcurrentHashMap<>();

  @Override
  public void executionStarted(TestIdentifier id) {
    if (id.isTest()) {
      startedAt.put(id.getUniqueId(), System.currentTimeMillis());
    }
  }

  @Override
  public void executionFinished(TestIdentifier id, TestExecutionResult result) {
    if (!id.isTest()) {
      return;
    }
    Long start = startedAt.remove(id.getUniqueId());
    long duration = start == null ? 0 : System.currentTimeMillis() - start;
    String status = switch (result.getStatus()) {
      case SUCCESSFUL -> "passed";
      case FAILED -> "failed";
      case ABORTED -> "aborted";
    };
    report(id, status, duration);
  }

  @Override
  public void executionSkipped(TestIdentifier id, String reason) {
    if (id.isTest()) {
      report(id, "skipped", 0);
    }
  }

  @Override
  public void testPlanExecutionFinished(TestPlan testPlan) {
    InfluxWriter.INSTANCE.flush();
  }

  /**
   * Writes one result, unless it is the Karate runner.
   *
   * @param id         the finished test
   * @param status     result status for the {@code status} tag
   * @param durationMs how long the test ran
   */
  private void report(TestIdentifier id, String status, long durationMs) {
    Set<String> tags = id.getTags().stream().map(TestTag::getName).collect(Collectors.toSet());
    if (tags.contains("karate")) {
      return;
    }
    String suite = tags.contains("ui") ? "ui" : tags.contains("api") ? "api" : "other";
    String className = id.getSource()
        .filter(MethodSource.class::isInstance)
        .map(source -> ((MethodSource) source).getClassName())
        .orElse("unknown");
    String methodName = id.getSource()
        .filter(MethodSource.class::isInstance)
        .map(source -> ((MethodSource) source).getMethodName())
        .orElse(id.getDisplayName());
    // a parameterized invocation is shown only as "[1] admin": prefix it with the method
    boolean parameterized = id.getUniqueId().contains("[test-template-invocation:");
    String testName = parameterized ? methodName + " " + id.getDisplayName() : id.getDisplayName();
    InfluxWriter.INSTANCE.record(
        id.getUniqueId(), suite, className, testName, status, durationMs);
  }
}
