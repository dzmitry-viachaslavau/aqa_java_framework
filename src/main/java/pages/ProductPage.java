package pages;

import config.Config;
import config.DriverFactory;
import io.qameta.allure.Step;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import pages.checkout.CartPage;

import java.util.List;

public class ProductPage extends BasePage {

  private static final By PRODUCT_NAME = By.cssSelector("h1[data-test='product-name']");
  private static final By ADD_TO_CART = By.cssSelector("[data-test='add-to-cart']");
  private static final By INCREASE_QUANTITY = By.cssSelector("[data-test='increase-quantity']");
  private static final By CART_QUANTITY = By.cssSelector("[data-test='cart-quantity']");
  private static final By TOAST_MESSAGE = By.cssSelector("#toast-container .toast-success .toast-message");
  private static final By ERROR_MESSAGE =
      By.cssSelector("#toast-container .toast-error .toast-message");
  private static final By QUANTITY = By.cssSelector("[data-test='quantity']");
  private static final By OUT_OF_STOCK = By.cssSelector("[data-test='out-of-stock']");
  private static final By ADD_TO_FAVORITES = By.cssSelector("[data-test='add-to-favorites']");
  private static final By ADD_TO_COMPARE = By.cssSelector("[data-test='add-to-compare']");
  private static final By COMPARE_LINK = By.cssSelector("[data-test='compare-link']");
  private static final By CART = By.cssSelector("[data-test='nav-cart']");
  private static final By PRICE = By.cssSelector("[data-test='unit-price']");


  /**
   * Waits until the product page shows the expected product name, which confirms that the right
   * product is open and its data has been rendered.
   *
   * @param expectedTitle product name expected in the page heading
   */
  public ProductPage(String expectedTitle) {
    wait.until(ExpectedConditions.textToBe(PRODUCT_NAME, expectedTitle));
  }

  /**
   * Opens the page of a product by its URL, for tests that are not about finding the product.
   *
   * @param productId     id of the product
   * @param expectedTitle product name expected in the page heading
   * @return the product page
   */
  @Step("Open the page of the product '{expectedTitle}'")
  public static ProductPage open(String productId, String expectedTitle) {
    DriverFactory.get().get(Config.baseUrl() + "/product/" + productId);
    return new ProductPage(expectedTitle);
  }

  /**
   * Reads the number on the cart icon in the header. The icon is absent while the cart is empty,
   * so a missing badge counts as zero.
   *
   * @return number of items in the cart, {@code 0} if the badge is not shown
   */
  private int getCartCount() {
    List<WebElement> badge = driver.findElements(CART_QUANTITY);
    return badge.isEmpty() ? 0 :
        Integer.parseInt(badge.get(0).getText().trim());
  }

  /**
   * Adds the given number of units of this product to the cart and checks the result: the success
   * toast appears and disappears, and the cart counter grows by exactly {@code productAmount}.
   *
   * @param productAmount number of units to add, must be greater than zero
   * @throws IllegalArgumentException if {@code productAmount} is zero or negative
   */
  @Step("Add {productAmount} item(s) to the cart")
  public void addToCart(int productAmount) {
    if (productAmount <= 0) {
      throw new IllegalArgumentException("Amount of products should be more than 0");
    }

    int before = getCartCount();
    int expected = before + productAmount;

    for (int i = 0; i < productAmount - 1; i++) {
      wait.until(ExpectedConditions.elementToBeClickable(INCREASE_QUANTITY)).click();
    }
    wait.until(ExpectedConditions.elementToBeClickable(ADD_TO_CART)).click();
    wait.until(ExpectedConditions.visibilityOfElementLocated(TOAST_MESSAGE));
    wait.until(ExpectedConditions.invisibilityOfElementLocated(TOAST_MESSAGE));
    wait.until(driver -> getCartCount() == expected);
  }

  @Step("Open cart")
  public CartPage openCart() {
    wait.until(ExpectedConditions.elementToBeClickable(CART)).click();
    return new CartPage();
  }

  @Step("Get product price")
  public double getProductPrice() {
    return Double.parseDouble(wait.until(ExpectedConditions.visibilityOfElementLocated(PRICE)).getText());
  }

  /**
   * Reads the message that the product is not available, waiting until it is visible.
   *
   * @return message text, e.g. {@code Out of stock}
   */
  @Step("Read the out-of-stock message")
  public String getOutOfStockMessage() {
    return wait.until(ExpectedConditions.visibilityOfElementLocated(OUT_OF_STOCK)).getText().trim();
  }

  @Step("Check whether the 'Add to cart' button is enabled")
  public boolean isAddToCartEnabled() {
    return wait.until(ExpectedConditions.visibilityOfElementLocated(ADD_TO_CART)).isEnabled();
  }

  @Step("Check whether the quantity field is enabled")
  public boolean isQuantityEnabled() {
    return wait.until(ExpectedConditions.visibilityOfElementLocated(QUANTITY)).isEnabled();
  }

  /**
   * Clicks "Add to favourites", without assuming the outcome: the page answers with a success or
   * an error message.
   *
   * @return this page, to allow chaining
   */
  @Step("Click 'Add to favourites'")
  public ProductPage addToFavorites() {
    wait.until(ExpectedConditions.elementToBeClickable(ADD_TO_FAVORITES)).click();
    return this;
  }

  /**
   * Clicks "Compare", which adds this product to the comparison. The selection is kept for the
   * browser tab, so it survives opening another product.
   *
   * @return this page, to allow chaining
   */
  @Step("Add the product to the comparison")
  public ProductPage addToComparison() {
    wait.until(ExpectedConditions.elementToBeClickable(ADD_TO_COMPARE)).click();
    return this;
  }

  /**
   * Clicks "Compare Now" in the bar at the bottom. The product page shows the bar only when at
   * least two products are selected.
   *
   * @return the comparison page
   */
  @Step("Open the comparison")
  public ComparisonPage openComparison() {
    wait.until(ExpectedConditions.elementToBeClickable(COMPARE_LINK)).click();
    return new ComparisonPage();
  }

  /**
   * Reads the success message and waits until it disappears, because it covers the header.
   *
   * @return message text
   */
  @Step("Read the success message")
  public String getSuccessMessage() {
    String message =
        wait.until(ExpectedConditions.visibilityOfElementLocated(TOAST_MESSAGE)).getText().trim();
    wait.until(ExpectedConditions.invisibilityOfElementLocated(TOAST_MESSAGE));
    return message;
  }

  @Step("Read the error message")
  public String getErrorMessage() {
    return wait.until(ExpectedConditions.visibilityOfElementLocated(ERROR_MESSAGE))
        .getText().trim();
  }
}
