package pages.checkout;

import io.qameta.allure.Step;
import org.openqa.selenium.By;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.Select;
import pages.BasePage;
import pages.model.BillingAddress;

/**
 * Third step of the checkout: the billing address form.
 */
public class BillingAddressPage extends BasePage {

  private static final By COUNTRY = By.cssSelector("[data-test='country']");
  private static final By POSTAL_CODE = By.cssSelector("[data-test='postal_code']");
  private static final By HOUSE_NUMBER = By.cssSelector("[data-test='house_number']");
  private static final By STREET = By.cssSelector("[data-test='street']");
  private static final By CITY = By.cssSelector("[data-test='city']");
  private static final By STATE = By.cssSelector("[data-test='state']");

  private static final By PROCEED_TO_PAYMENT = By.cssSelector("[data-test='proceed-3']");

  /**
   * Waits until the form is shown.
   */
  public BillingAddressPage() {
    wait.until(ExpectedConditions.visibilityOfElementLocated(COUNTRY));
  }

  /**
   * Fills in the whole address with the given values.
   *
   * <p>The form fills in the street, the city and the state itself once the country, the postal
   * code and the house number are entered. The method waits for that and only then types the
   * street, the city and the state, so the values that end up in the order are the given ones and
   * not the looked-up ones. (The stand refuses a city or state that does not belong to the postal
   * code, so the given values must agree with the lookup.)
   *
   * @param address address to enter
   * @return this page, to allow chaining
   */
  @Step("Fill in the billing address")
  public BillingAddressPage fillBillingAddress(BillingAddress address) {
    selectCountry(address.countryCode());
    fillPostalCode(address.postalCode());
    fillHouseNumber(address.houseNumber());
    waitForAddressAutofill(address);
    fillStreet(address.street());
    fillCity(address.city());
    fillState(address.state());
    return this;
  }

  /**
   * Leaves the billing address step for the payment.
   *
   * @return the payment step
   */
  @Step("Proceed from the billing address to payment")
  public PaymentPage proceedToPayment() {
    wait.until(ExpectedConditions.elementToBeClickable(PROCEED_TO_PAYMENT)).click();
    return new PaymentPage();
  }

  @Step("Select the country '{code}'")
  private void selectCountry(String code) {
    new Select(wait.until(ExpectedConditions.visibilityOfElementLocated(COUNTRY)))
        .selectByValue(code);
  }

  @Step("Fill in the postal code '{postalCode}'")
  private void fillPostalCode(String postalCode) {
    fill(POSTAL_CODE, postalCode);
  }

  @Step("Fill in the house number '{houseNumber}'")
  private void fillHouseNumber(String houseNumber) {
    fill(HOUSE_NUMBER, houseNumber);
  }

  @Step("Fill in the street '{street}'")
  private void fillStreet(String street) {
    fill(STREET, street);
  }

  @Step("Fill in the city '{city}'")
  private void fillCity(String city) {
    fill(CITY, city);
  }

  @Step("Fill in the state '{state}'")
  private void fillState(String state) {
    fill(STATE, state);
  }

  /**
   * Waits until the form has looked up the given postal code: the city and the state hold the
   * values of that lookup. "Not empty" is not enough: the form opens prefilled with the address of
   * the customer's profile, and the lookup of the new postal code may answer after the fields have
   * been typed and overwrite them; the stand then refuses the order (422).
   *
   * @param address address being entered; its city and state agree with the lookup
   */
  private void waitForAddressAutofill(BillingAddress address) {
    wait.until(ExpectedConditions.and(
        ExpectedConditions.attributeToBe(CITY, "value", address.city()),
        ExpectedConditions.attributeToBe(STATE, "value", address.state())));
  }
}
