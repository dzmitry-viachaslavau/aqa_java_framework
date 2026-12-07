package ui.support;

import config.Config;
import config.DriverFactory;
import io.qameta.allure.Allure;
import org.awaitility.Awaitility;
import org.awaitility.core.ConditionTimeoutException;
import org.junit.jupiter.api.extension.AfterEachCallback;
import org.junit.jupiter.api.extension.AfterTestExecutionCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.remote.RemoteWebDriver;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Stream;

/**
 * JUnit 5 extension that attaches debugging material to the Allure report of a failed UI test.
 *
 * <p>When the test method throws, {@link #afterTestExecution(ExtensionContext)} takes a
 * screenshot and the page source while the browser is still open (this callback runs before
 * {@code @AfterEach}, where {@link DriverFactory#quit()} closes it). For a remote browser it also
 * remembers the session id, and {@link #afterEach(ExtensionContext)}, which runs after
 * {@code @AfterEach}, attaches the video that the Selenium video container recorded for that
 * session.
 *
 * <p>The video is looked up only when {@link Config#videoDir()} is set; with a local Chrome there
 * is no session video and only the screenshot is attached. A problem with an attachment is logged
 * and never hides the real failure of the test.
 *
 * <p>Registered on {@code BaseUITest} with {@code @ExtendWith}, so every UI test inherits it.
 * Callbacks run in the thread of the test, so {@link DriverFactory#get()} returns that test's
 * browser also in parallel runs.
 */
public class AllureFailureExtension implements AfterTestExecutionCallback, AfterEachCallback {

  private static final Logger LOG = LoggerFactory.getLogger(AllureFailureExtension.class);
  /** Keeps this extension's values apart from other extensions in the JUnit store. */
  private static final ExtensionContext.Namespace NAMESPACE =
      ExtensionContext.Namespace.create(AllureFailureExtension.class);
  /** Store key of the remote session id of a failed test. */
  private static final String SESSION_ID = "sessionId";

  /**
   * Attaches a screenshot and the page source when the test method failed, and stores the session
   * id of a remote browser for {@link #afterEach(ExtensionContext)}.
   *
   * @param context context of the test that has just run
   */
  @Override
  public void afterTestExecution(ExtensionContext context) {
    if (context.getExecutionException().isEmpty()) {
      return;
    }
    try {
      WebDriver driver = DriverFactory.get();
      byte[] png = ((TakesScreenshot) driver).getScreenshotAs(OutputType.BYTES);
      Allure.addAttachment("Screenshot on failure", "image/png",
          new ByteArrayInputStream(png), ".png");
      Allure.addAttachment("Page source", "text/html", driver.getPageSource(), ".html");
      if (DriverFactory.unwrap(driver) instanceof RemoteWebDriver remote) {
        context.getStore(NAMESPACE).put(SESSION_ID, remote.getSessionId().toString());
      }
    } catch (RuntimeException e) {
      // an attachment problem must not hide the real failure of the test
      LOG.warn("Cannot attach the screenshot of the failed test", e);
    }
  }

  /**
   * Attaches the session video of a failed test, once the session is closed and the recorder has
   * finished the file. Does nothing when the test passed, the browser was local or
   * {@link Config#videoDir()} is not set.
   *
   * @param context context of the test that has just run
   */
  @Override
  public void afterEach(ExtensionContext context) {
    String sessionId = context.getStore(NAMESPACE).remove(SESSION_ID, String.class);
    String videoDir = Config.videoDir();
    if (sessionId == null || videoDir == null) {
      return;
    }
    try {
      Path video = waitForVideo(Path.of(videoDir), sessionId);
      try (InputStream in = Files.newInputStream(video)) {
        Allure.addAttachment("Video", "video/mp4", in, ".mp4");
      }
    } catch (ConditionTimeoutException | IOException | UncheckedIOException e) {
      LOG.warn("Cannot attach the video of session {}", sessionId, e);
    }
  }

  /**
   * Waits until the video of the session exists and its size stops growing, which means the
   * recorder has finished writing it.
   *
   * @param dir       folder the video container writes to
   * @param sessionId WebDriver session id, part of the file name
   * @return path of the finished video
   * @throws ConditionTimeoutException if no finished video appears within 30 seconds
   */
  private static Path waitForVideo(Path dir, String sessionId) {
    AtomicLong lastSize = new AtomicLong(-1);
    return Awaitility.await("video of session " + sessionId)
        .atMost(Duration.ofSeconds(30))
        .pollInterval(Duration.ofSeconds(1))
        .until(() -> findVideo(dir, sessionId),
            found -> found.filter(file -> sizeIsStable(file, lastSize)).isPresent())
        .orElseThrow();
  }

  /**
   * Finds the {@code .mp4} file whose name contains the session id.
   *
   * @param dir       folder to search, including subfolders
   * @param sessionId WebDriver session id
   * @return the video, or empty if it does not exist yet (or the folder does not exist)
   * @throws IOException if the folder cannot be read
   */
  private static Optional<Path> findVideo(Path dir, String sessionId) throws IOException {
    if (!Files.isDirectory(dir)) {
      return Optional.empty();
    }
    try (Stream<Path> files = Files.walk(dir)) {
      return files
          .filter(file -> file.getFileName().toString().contains(sessionId))
          .filter(file -> file.getFileName().toString().endsWith(".mp4"))
          .findFirst();
    }
  }

  /**
   * Compares the current file size with the size seen on the previous poll.
   *
   * @param file     video file
   * @param lastSize size from the previous poll; updated with the current size
   * @return {@code true} if the file is not empty and did not grow since the previous poll
   * @throws UncheckedIOException if the size cannot be read
   */
  private static boolean sizeIsStable(Path file, AtomicLong lastSize) {
    try {
      long size = Files.size(file);
      return size > 0 && size == lastSize.getAndSet(size);
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }
}
