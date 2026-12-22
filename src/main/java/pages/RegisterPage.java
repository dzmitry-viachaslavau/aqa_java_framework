package pages;

import io.qameta.allure.Step;
import org.openqa.selenium.By;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.Select;
import pages.model.BillingAddress;
import pages.model.RegistrationForm;

public class RegisterPage extends BasePage {

  private static final By REGISTER_FORM = By.cssSelector("[data-test='register-form']");
  private static final By FIRST_NAME = By.cssSelector("[data-test='first-name']");
  private static final By LAST_NAME = By.cssSelector("[data-test='last-name']");
  private static final By DATE_OF_BIRTH = By.cssSelector("[data-test='dob']");
  private static final By COUNTRY = By.cssSelector("[data-test='country']");
  private static final By POSTAL_CODE = By.cssSelector("[data-test='postal_code']");
  private static final By HOUSE_NUMBER = By.cssSelector("[data-test='house_number']");
  private static final By STREET = By.cssSelector("[data-test='street']");
  private static final By CITY = By.cssSelector("[data-test='city']");
  private static final By STATE = By.cssSelector("[data-test='state']");
  private static final By PHONE = By.cssSelector("[data-test='phone']");
  private static final By EMAIL = By.cssSelector("[data-test='email']");
  private static final By PASSWORD = By.cssSelector("[data-test='password']");
  private static final By REGISTER_BUTTON = By.cssSelector("[data-test='register-submit']");

  public RegisterPage() {

    wait.until(ExpectedConditions.visibilityOfElementLocated(REGISTER_FORM));
  }

  @Step("Register the customer {registrationForm}")
  public void register(RegistrationForm registrationForm) {
    BillingAddress address = registrationForm.address();

    fill(FIRST_NAME, registrationForm.firstName());
    fill(LAST_NAME, registrationForm.lastName());
    fill(DATE_OF_BIRTH, registrationForm.dateOfBirth());

    new Select(wait.until(ExpectedConditions.visibilityOfElementLocated(COUNTRY)))
        .selectByValue(address.countryCode());
    fill(POSTAL_CODE, address.postalCode());
    fill(HOUSE_NUMBER, address.houseNumber());
    waitForAddressAutoFill(address);

    fill(PHONE, registrationForm.phone());
    fill(EMAIL, registrationForm.email());
    fill(PASSWORD, registrationForm.password());

    wait.until(ExpectedConditions.elementToBeClickable(REGISTER_BUTTON)).click();
    wait.until(ExpectedConditions.urlContains("/auth/login"));
  }

  private void waitForAddressAutoFill(BillingAddress address) {
    wait.until(ExpectedConditions.and(
        ExpectedConditions.attributeToBe(STREET, "value", address.street()),
        ExpectedConditions.attributeToBe(CITY, "value", address.city()),
        ExpectedConditions.attributeToBe(STATE, "value", address.state())
    ));
  }
}
