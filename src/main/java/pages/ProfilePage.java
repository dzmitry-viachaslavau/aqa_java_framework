package pages;

import io.qameta.allure.Param;
import io.qameta.allure.Step;
import io.qameta.allure.model.Parameter.Mode;
import org.openqa.selenium.By;
import org.openqa.selenium.support.ui.ExpectedConditions;
import pages.model.ProfileDetails;

/**
 * Page object for "Profile" ({@code /account/profile}) of a logged-in customer: the personal data
 * and the password.
 */
public class ProfilePage extends BasePage {

  private static final By FIRST_NAME = By.cssSelector("[data-test='first-name']");
  private static final By LAST_NAME = By.cssSelector("[data-test='last-name']");
  /** Read-only; filled in when the profile is loaded. */
  private static final By EMAIL = By.cssSelector("[data-test='email']");
  private static final By PHONE = By.cssSelector("[data-test='phone']");
  private static final By STREET = By.cssSelector("[data-test='street']");
  private static final By POSTAL_CODE = By.cssSelector("[data-test='postal_code']");
  private static final By CITY = By.cssSelector("[data-test='city']");
  private static final By STATE = By.cssSelector("[data-test='state']");
  private static final By COUNTRY = By.cssSelector("[data-test='country']");
  private static final By UPDATE_PROFILE = By.cssSelector("[data-test='update-profile-submit']");

  private static final By CURRENT_PASSWORD = By.cssSelector("[data-test='current-password']");
  private static final By NEW_PASSWORD = By.cssSelector("input[data-test='new-password']");
  private static final By CONFIRM_PASSWORD =
      By.cssSelector("input[data-test='new-password-confirm']");
  private static final By CHANGE_PASSWORD = By.cssSelector("[data-test='change-password-submit']");

  private static final By SUCCESS_MESSAGE = By.cssSelector("form .alert-success");

  /**
   * Waits until the profile is loaded into the form. Text typed earlier would be overwritten.
   */
  public ProfilePage() {
    waitForLoadedProfile();
  }

  private void waitForLoadedProfile() {
    wait.until(ExpectedConditions.attributeToBeNotEmpty(
        wait.until(ExpectedConditions.visibilityOfElementLocated(EMAIL)), "value"));
  }

  /**
   * Reloads the page in the browser, to see what is really saved.
   *
   * @return this page, to allow chaining
   */
  @Step("Reload the profile page")
  public ProfilePage reload() {
    driver.navigate().refresh();
    waitForLoadedProfile();
    return this;
  }

  /**
   * Types new personal data and saves it, without assuming the outcome.
   *
   * @param details new values of the fields
   * @return this page, to allow chaining
   */
  @Step("Update the profile to {details}")
  public ProfilePage updateProfile(ProfileDetails details) {
    fill(FIRST_NAME, details.firstName());
    fill(LAST_NAME, details.lastName());
    fill(PHONE, details.phone());
    fill(STREET, details.street());
    fill(POSTAL_CODE, details.postalCode());
    fill(CITY, details.city());
    fill(STATE, details.state());
    fill(COUNTRY, details.country());
    wait.until(ExpectedConditions.elementToBeClickable(UPDATE_PROFILE)).click();
    return this;
  }

  /**
   * Reads the personal data from the form right now; does not wait.
   *
   * @return values of the fields
   */
  @Step("Read the profile")
  public ProfileDetails getProfile() {
    return new ProfileDetails(value(FIRST_NAME), value(LAST_NAME), value(PHONE), value(STREET),
        value(POSTAL_CODE), value(CITY), value(STATE), value(COUNTRY));
  }

  private String value(By field) {
    return driver.findElement(field).getDomProperty("value");
  }

  /**
   * Fills in the password form and submits it, without assuming the outcome.
   *
   * @param currentPassword password the customer has now
   * @param newPassword     new password, typed into both fields
   * @return this page, to allow chaining
   */
  @Step("Change the password")
  public ProfilePage changePassword(
      @Param(mode = Mode.MASKED) String currentPassword,
      @Param(mode = Mode.MASKED) String newPassword) {
    // not fill(): its step would show the password in the report
    driver.findElement(CURRENT_PASSWORD).sendKeys(currentPassword);
    driver.findElement(NEW_PASSWORD).sendKeys(newPassword);
    driver.findElement(CONFIRM_PASSWORD).sendKeys(newPassword);
    wait.until(ExpectedConditions.elementToBeClickable(CHANGE_PASSWORD)).click();
    return this;
  }

  /**
   * Reads the message about a saved change, waiting until it is visible. It is shown for 5 seconds.
   *
   * @return message text
   */
  @Step("Read the success message")
  public String getSuccessMessage() {
    return wait.until(ExpectedConditions.visibilityOfElementLocated(SUCCESS_MESSAGE))
        .getText().trim();
  }

  /**
   * Waits for the logout that follows a password change: the page logs the customer out 5 seconds
   * after the success message.
   *
   * @return the login page
   */
  @Step("Wait for the logout after the password change")
  public LoginPage waitForLogout() {
    wait.until(ExpectedConditions.urlContains("/auth/login"));
    return new LoginPage();
  }
}
