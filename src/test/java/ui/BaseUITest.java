package ui;

import config.DriverFactory;
import metrics.UiMetricsExtension;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.extension.ExtendWith;
import tags.Regression;
import ui.support.AllureFailureExtension;

/**
 * Base class for UI tests: starts a browser before each test and closes it afterwards.
 *
 * <p>Page objects used in a test must be created inside the test method, after {@link #setUp()}.
 *
 * <p>The {@code ui} tag is inherited by every subclass, so CI selects all UI tests with
 * {@code -Dgroups=ui}.
 */
@Tag("ui")
@Regression
@ExtendWith({AllureFailureExtension.class, UiMetricsExtension.class})
public abstract class BaseUITest {

  /**
   * Starts a browser for the current thread before every test. When metrics are sent to InfluxDB,
   * the browser gets the listener of the "UI tests" dashboard and its start time is reported.
   */
  @BeforeEach
  void setUp() {
    long start = System.nanoTime();
    DriverFactory.create(UiMetricsExtension.listeners());
    UiMetricsExtension.browserStarted((System.nanoTime() - start) / 1_000_000);
  }

  /**
   * Closes the browser after every test, also when the test failed.
   */
  @AfterEach
  void tearDown() {
    DriverFactory.quit();
  }

}
