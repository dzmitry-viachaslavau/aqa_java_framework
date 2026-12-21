package pages;

import config.DriverFactory;
import io.qameta.allure.Step;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import pages.components.Header;

import java.time.Duration;

/**
 * Base class for page objects.
 *
 * <p>Takes the current thread's driver from {@link DriverFactory} at construction time, so a page
 * object must be created after the driver is started (after {@code @BeforeEach}). Provides an
 * explicit wait; implicit waits are not used.
 */
public class BasePage {

  /**
   * Maximum time to wait for a condition before failing.
   */
  private static final Duration TIMEOUT = Duration.ofSeconds(10);

  /**
   * Driver of the current thread.
   */
  protected final WebDriver driver = DriverFactory.get();
  /**
   * Explicit wait bound to {@link #driver} with the default timeout.
   */
  protected final WebDriverWait wait = new WebDriverWait(driver, TIMEOUT);


  /**
   * Returns the URL currently open in the browser.
   *
   * @return current URL
   */
  @Step("Read current URL")
  public String getCurrentUrl() {
    return driver.getCurrentUrl();
  }

  /**
   * Waits until the field is visible, clears it and types the text, until the field holds exactly
   * that text.
   *
   * <p>A form may rewrite a field right after it was typed: an autofill or a lookup that answers
   * late (the billing address fills in the street from the postal code). The text then ends up
   * doubled or replaced. So the value is read back after typing and the field is typed again until
   * it matches; a field that already holds the text is left alone. A field that never keeps the
   * text fails the wait with a timeout.
   *
   * <p>Not for {@code input[type=file]}: clearing a file input can fail, send the path directly.
   *
   * @param locator the input or textarea to fill
   * @param text    value to type
   */
  @Step("Fill in the field with '{text}'")
  protected void fill(By locator, String text) {
    WebElement field =
        wait.until(ExpectedConditions.visibilityOfElementLocated(locator));
    wait.until(d -> {
      if (text.equals(field.getDomProperty("value"))) {
        return true;
      }
      field.clear();
      field.sendKeys(text);
      return text.equals(field.getDomProperty("value"));
    });
  }

  /**
   * Returns the header component shared by all pages.
   *
   * @return the page header
   */
  @Step("Take the page header")
  public Header header() {
    return new Header();
  }
}
