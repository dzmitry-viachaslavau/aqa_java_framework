package pages.checkout;

import io.qameta.allure.Step;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.Keys;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import pages.BasePage;

import java.math.BigDecimal;
import java.util.List;

/**
 * First step of the checkout: the cart ({@code /checkout}) with the products, their quantities and
 * prices.
 *
 * <p>The checkout is a wizard whose steps share one URL; every step is a page object of its own and
 * the method that leaves a step returns the next one: {@link CartPage}, {@link CheckoutSignInPage},
 * {@link BillingAddressPage}, {@link PaymentPage}, {@link OrderConfirmationPage}.
 */
public class CartPage extends BasePage {

  /**
   * Line of a product in the cart. The title cell ends with a non-breaking space, which
   * {@code normalize-space()} does not remove, so it is replaced with a plain space first.
   */
  private static final String ROW_BY_TITLE =
      "//tr[.//span[@data-test='product-title' "
          + "and normalize-space(translate(., ' ', ' '))='%s']]";

  private static final By PROCEED_TO_SIGN_IN = By.cssSelector("[data-test='proceed-1']");

  private static final By TOTAL = By.cssSelector("[data-test='cart-total']");

  private static final By SUBTOTAL = By.cssSelector("[data-test='cart-subtotal']");

  private static final By DISCOUNT = By.cssSelector("[data-test='cart-discount']");

  private static final By PRODUCT_TITLE = By.cssSelector("[data-test='product-title']");

  private static final By EMPTY_CART_MESSAGE = By.cssSelector("app-cart p");

  private static By row(String title) {
    return By.xpath(String.format(ROW_BY_TITLE, title));
  }

  private static By deleteButton(String title) {
    return By.xpath(String.format(ROW_BY_TITLE, title) + "//a[contains(@class, 'btn-danger')]");
  }

  private static By quantityInput(String title) {
    return By.xpath(String.format(ROW_BY_TITLE, title) + "//input[@data-test='product-quantity']");
  }

  private static By unitPrice(String title) {
    return By.xpath(String.format(ROW_BY_TITLE, title) + "//span[@data-test='product-price']");
  }

  private static By linePrice(String title) {
    return By.xpath(String.format(ROW_BY_TITLE, title) + "//span[@data-test='line-price']");
  }

  /**
   * Waits until the cart step is shown.
   */
  public CartPage() {
    wait.until(ExpectedConditions.visibilityOfElementLocated(PROCEED_TO_SIGN_IN));
  }

  /**
   * Reads the quantity of a product in the cart.
   *
   * @param title product name, as shown in the cart
   * @return quantity
   */
  @Step("Read the quantity of '{title}' in the cart")
  public int getQuantity(String title) {
    return Integer.parseInt(
        wait.until(ExpectedConditions.visibilityOfElementLocated(quantityInput(title)))
            .getAttribute("value"));
  }

  /**
   * Reads the unit price of a product in the cart.
   *
   * @param title product name, as shown in the cart
   * @return unit price without the currency sign
   */
  @Step("Read the unit price of '{title}' in the cart")
  public BigDecimal getUnitPrice(String title) {
    return new BigDecimal(
        wait.until(ExpectedConditions.visibilityOfElementLocated(unitPrice(title)))
            .getText().replace("$", "").trim());
  }

  /**
   * Reads the price of a product line in the cart (unit price times quantity).
   *
   * @param title product name, as shown in the cart
   * @return line price without the currency sign
   */
  @Step("Read the line price of '{title}' in the cart")
  public BigDecimal getLinePrice(String title) {
    return new BigDecimal(
        wait.until(ExpectedConditions.visibilityOfElementLocated(linePrice(title)))
            .getText().replace("$", "").trim());
  }

  /**
   * Leaves the cart for the sign-in step.
   *
   * @return the sign-in step, shown for a logged-in user
   */
  @Step("Proceed from the cart to sign-in")
  public CheckoutSignInPage proceedToSignIn() {
    wait.until(ExpectedConditions.elementToBeClickable(PROCEED_TO_SIGN_IN)).click();
    return new CheckoutSignInPage();
  }

  /**
   * Reads the total of the whole cart.
   *
   * @return total without the currency sign
   */
  @Step("Read the total of the cart")
  public BigDecimal getTotal() {
    return new BigDecimal(
        wait.until(ExpectedConditions.visibilityOfElementLocated(TOTAL))
            .getText().replace("$", "").replace(",", "").trim());
  }

  /**
   * Reads the price of the cart before the cart discount; shown only when there is a discount.
   *
   * @return subtotal without the currency sign
   */
  @Step("Read the subtotal of the cart")
  public BigDecimal getSubtotal() {
    return amount(SUBTOTAL);
  }

  /**
   * Reads the amount of the cart discount, waiting until it is visible.
   *
   * @return discount as a positive number, without the minus and the currency sign
   */
  @Step("Read the discount of the cart")
  public BigDecimal getDiscount() {
    return amount(DISCOUNT);
  }

  /**
   * Checks right now whether the cart shows a discount; does not wait.
   *
   * @return {@code true} if the discount line is present
   */
  @Step("Check whether the cart shows a discount")
  public boolean hasDiscount() {
    return !driver.findElements(DISCOUNT).isEmpty();
  }

  private BigDecimal amount(By locator) {
    return new BigDecimal(
        wait.until(ExpectedConditions.visibilityOfElementLocated(locator))
            .getText().replaceAll("[^0-9.]", ""));
  }

  /**
   * Reads the names of all products in the cart right now; does not wait.
   *
   * @return product names in the order of the cart
   */
  @Step("Read the names of the products in the cart")
  public List<String> getProductTitles() {
    return driver.findElements(PRODUCT_TITLE).stream()
        .map(title -> title.getText().replace('\u00a0', ' ').trim())
        .toList();
  }

  /**
   * Types a new quantity of a product and waits until the cart is loaded again with it.
   *
   * <p>The field is not cleared with {@code clear()}: that alone fires a change event, and the
   * page saves the quantity 1 before the new one is typed. The page redraws the lines after it has
   * read the cart back, so the old line going stale means the new totals are shown.
   *
   * @param title    product name, as shown in the cart
   * @param quantity new quantity
   * @return this page, to allow chaining
   */
  @Step("Change the quantity of '{title}' to {quantity}")
  public CartPage changeQuantity(String title, int quantity) {
    WebElement input =
        wait.until(ExpectedConditions.elementToBeClickable(quantityInput(title)));
    int length = input.getDomProperty("value").length();
    // both keys: the caret may stand before or after the old number
    input.sendKeys(
        Keys.BACK_SPACE.toString().repeat(length) + Keys.DELETE.toString().repeat(length)
            + quantity + Keys.TAB);
    wait.until(ExpectedConditions.stalenessOf(input));
    return this;
  }

  /**
   * Removes a product from the cart and waits until the cart is loaded again without it.
   *
   * @param title product name, as shown in the cart
   * @return this page, to allow chaining
   */
  @Step("Remove '{title}' from the cart")
  public CartPage removeProduct(String title) {
    WebElement row = wait.until(ExpectedConditions.visibilityOfElementLocated(row(title)));
    wait.until(ExpectedConditions.elementToBeClickable(deleteButton(title))).click();
    wait.until(ExpectedConditions.stalenessOf(row));
    return this;
  }

  /**
   * Reads the text shown instead of the table when the cart is empty, waiting until it is visible.
   *
   * @return message text
   */
  @Step("Read the message of the empty cart")
  public String getEmptyCartMessage() {
    return wait.until(ExpectedConditions.visibilityOfElementLocated(EMPTY_CART_MESSAGE))
        .getText().trim();
  }

  /**
   * Returns the id of the cart, which the page keeps in the session storage, for the cleanup
   * through the API.
   *
   * @return cart id
   */
  @Step("Read the id of the cart")
  public String getCartId() {
    return (String) ((JavascriptExecutor) driver)
        .executeScript("return sessionStorage.getItem('cart_id');");
  }
}
