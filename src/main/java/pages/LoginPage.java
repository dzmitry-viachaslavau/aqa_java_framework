package pages;

import config.Config;
import io.qameta.allure.Param;
import io.qameta.allure.Step;
import io.qameta.allure.model.Parameter.Mode;
import org.openqa.selenium.By;
import org.openqa.selenium.support.ui.ExpectedConditions;

/**
 * Page object for the Toolshop login page ({@code /auth/login}).
 *
 * <p>Locators use {@code data-test} attributes, which are the most stable hooks on this UI.
 */
public class LoginPage extends BasePage {
  /**
   * Email input.
   */
  private static final By EMAIL = By.cssSelector("[data-test='email']");
  /**
   * Password input.
   */
  private static final By PASSWORD = By.cssSelector("[data-test='password']");
  /**
   * Submit button of the login form.
   */
  private static final By SUBMIT = By.cssSelector("[data-test='login-submit']");
  /**
   * Server-side error shown when the credentials are rejected.
   */
  private static final By LOGIN_ERROR = By.cssSelector("[data-test='login-error']");
  /**
   * Validation message under the email field.
   */
  private static final By EMAIL_ERROR = By.cssSelector("[data-test='email-error']");
  /**
   * Validation message under the password field.
   */
  private static final By PASSWORD_ERROR = By.cssSelector("[data-test='password-error']");
  /**
   * "Sign in" link in the header; shown only for a logged-out user.
   */
  private static final By SIGN_IN_LINK = By.cssSelector("[data-test='nav-sign-in']");

  private static final By REGISTER_LINK = By.cssSelector("[data-test='register-link']");

  /**
   * Opens the login page and waits until the email field is visible.
   *
   * @return this page, to allow chaining
   */
  @Step("Open the login page")
  public LoginPage open() {
    driver.get(Config.baseUrl() + "/auth/login");

    wait.until(ExpectedConditions.visibilityOfElementLocated(EMAIL));
    return this;
  }

  /**
   * Fills in the credentials and clicks "Login", without assuming the outcome.
   *
   * <p>Use it for negative scenarios where the user stays on this page. Empty values are allowed:
   * the form is still submitted and shows its validation messages.
   *
   * @param email    value for the email field
   * @param password value for the password field
   * @return this page, to allow chaining
   */
  @Step("Submit the login form with email '{email}'")
  public LoginPage submitCredentials(
      String email, @Param(mode = Mode.MASKED) String password) {
    driver.findElement(EMAIL).sendKeys(email);
    driver.findElement(PASSWORD).sendKeys(password);
    wait.until(ExpectedConditions.elementToBeClickable(SUBMIT)).click();
    return this;
  }

  /**
   * Fills in the credentials and submits the form, expecting a successful login.
   *
   * <p>Waits for the redirect to {@code /account}, so the session is established by the time the
   * returned {@link AccountPage} is used.
   *
   * @param email    account email
   * @param password account password
   * @return the account page shown after a successful login
   */
  @Step("Log in as '{email}'")
  public AccountPage loginAs(String email, @Param(mode = Mode.MASKED) String password) {
    submitCredentials(email, password);
    wait.until(ExpectedConditions.urlContains("/account"));
    return new AccountPage();
  }

  /**
   * Returns the error shown when the server rejects the credentials, waiting until it is visible.
   *
   * @return error text, e.g. {@code Invalid email or password}
   */
  @Step("Read the login error message")
  public String getLoginError() {
    return wait.until(ExpectedConditions.visibilityOfElementLocated(LOGIN_ERROR)).getText();
  }

  /**
   * Returns the validation message under the email field, waiting until it is visible.
   *
   * @return message text, e.g. {@code Email is required}
   */
  @Step("Read the email validation message")
  public String getEmailError() {
    return wait.until(ExpectedConditions.visibilityOfElementLocated(EMAIL_ERROR)).getText();
  }

  /**
   * Returns the validation message under the password field, waiting until it is visible.
   *
   * @return message text, e.g. {@code Password is required}
   */
  @Step("Read the password validation message")
  public String getPasswordError() {
    return wait.until(ExpectedConditions.visibilityOfElementLocated(PASSWORD_ERROR)).getText();
  }

  /**
   * Checks right now whether the email validation message is on the page; does not wait.
   *
   * <p>Call it only after another expected message appeared, so the form has finished rendering.
   *
   * @return {@code true} if the message is present
   */
  @Step("Check whether the email validation message is present")
  public boolean hasEmailError() {
    return !driver.findElements(EMAIL_ERROR).isEmpty();
  }

  /**
   * Checks right now whether the password validation message is on the page; does not wait.
   *
   * <p>Call it only after another expected message appeared, so the form has finished rendering.
   *
   * @return {@code true} if the message is present
   */
  @Step("Check whether the password validation message is present")
  public boolean hasPasswordError() {
    return !driver.findElements(PASSWORD_ERROR).isEmpty();
  }

  /**
   * Checks that the header shows the "Sign in" link, which means no user is logged in.
   *
   * @return {@code true} once the link is visible
   */
  @Step("Check that the 'Sign in' link is displayed")
  public boolean isSignInLinkDisplayed() {
    return wait.until(ExpectedConditions.visibilityOfElementLocated(SIGN_IN_LINK)).isDisplayed();
  }

  @Step("")
  public RegisterPage proceedToRegister() {
    wait.until(ExpectedConditions.visibilityOfElementLocated(REGISTER_LINK)).click();
    return new RegisterPage();
  }
}