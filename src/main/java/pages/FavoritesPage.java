package pages;

import io.qameta.allure.Step;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;

import java.util.List;

/**
 * Page object for "My favorites" ({@code /account/favorites}) of a logged-in customer.
 *
 * <p>Until the list is loaded, the page shows the same text as for an empty list. So wait for a
 * product with {@link #waitForProduct(String)} before reading the list.
 */
public class FavoritesPage extends BasePage {

  private static final By PRODUCT_NAME = By.cssSelector("[data-test='product-name']");

  private static By favoriteCard(String title) {
    return By.xpath("//div[starts-with(@data-test, 'favorite-')]"
        + "[.//h5[@data-test='product-name' and normalize-space()='" + title + "']]");
  }

  private static final By DELETE = By.cssSelector("[data-test='delete']");

  /**
   * Waits until a product is shown in the list.
   *
   * @param title product name
   * @return this page, to allow chaining
   */
  @Step("Wait for '{title}' in the favorites")
  public FavoritesPage waitForProduct(String title) {
    wait.until(ExpectedConditions.visibilityOfElementLocated(favoriteCard(title)));
    return this;
  }

  /**
   * Reads the names of all products in the list right now; does not wait.
   *
   * @return product names in the order of the page, empty if there are no favorites
   */
  @Step("Read the names of the favorite products")
  public List<String> getProductNames() {
    return driver.findElements(PRODUCT_NAME).stream()
        .map(name -> name.getText().trim())
        .toList();
  }

  /**
   * Removes a product from the favorites and waits until its card is gone.
   *
   * @param title product name
   * @return this page, to allow chaining
   */
  @Step("Remove '{title}' from the favorites")
  public FavoritesPage remove(String title) {
    WebElement card =
        wait.until(ExpectedConditions.visibilityOfElementLocated(favoriteCard(title)));
    card.findElement(DELETE).click();
    wait.until(ExpectedConditions.stalenessOf(card));
    return this;
  }
}
