package pages;

import io.qameta.allure.Step;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import pages.model.ComparedProduct;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.IntStream;

/**
 * Page object for the product comparison ({@code /comparison}): a table with a column per product.
 */
public class ComparisonPage extends BasePage {

  private static final By TABLE = By.cssSelector("[data-test='comparison-table']");
  private static final By PRODUCT_NAME =
      By.cssSelector("[data-test='comparison-table'] [data-test='product-name']");
  private static final By PRICE = By.cssSelector("[data-test='compare-price']");
  private static final By BRAND = By.cssSelector("[data-test='compare-brand']");
  private static final By CATEGORY = By.cssSelector("[data-test='compare-category']");
  private static final By STOCK = By.cssSelector("[data-test='compare-stock']");
  private static final By CLEAR_ALL =
      By.cssSelector(".comparison-wrapper [data-test='clear-comparison']");
  private static final By EMPTY_MESSAGE = By.cssSelector("[data-test='comparison-empty'] p");

  private static By removeButton(String title) {
    return By.xpath("//th[.//a[@data-test='product-name' and normalize-space()='" + title + "']]"
        + "//button[@data-test='remove-product']");
  }

  /**
   * Waits until the table with the products is loaded.
   */
  public ComparisonPage() {
    wait.until(ExpectedConditions.visibilityOfElementLocated(TABLE));
  }

  /**
   * Reads the table right now; does not wait.
   *
   * @return products in the order of the columns
   */
  @Step("Read the compared products")
  public List<ComparedProduct> getProducts() {
    List<String> names = texts(PRODUCT_NAME);
    List<String> prices = texts(PRICE);
    List<String> brands = texts(BRAND);
    List<String> categories = texts(CATEGORY);
    List<String> stock = texts(STOCK);
    return IntStream.range(0, names.size())
        .mapToObj(i -> new ComparedProduct(names.get(i),
            new BigDecimal(prices.get(i).replace("$", "")),
            brands.get(i), categories.get(i), stock.get(i)))
        .toList();
  }

  private List<String> texts(By locator) {
    return driver.findElements(locator).stream()
        .map(element -> element.getText().trim())
        .toList();
  }

  /**
   * Removes a product from the comparison and waits until its column is gone.
   *
   * @param title product name
   * @return this page, to allow chaining
   */
  @Step("Remove '{title}' from the comparison")
  public ComparisonPage removeProduct(String title) {
    WebElement button =
        wait.until(ExpectedConditions.elementToBeClickable(removeButton(title)));
    button.click();
    wait.until(ExpectedConditions.stalenessOf(button));
    return this;
  }

  /**
   * Clicks "Clear All", which removes every product from the comparison.
   *
   * @return this page, to allow chaining
   */
  @Step("Clear the comparison")
  public ComparisonPage clearAll() {
    wait.until(ExpectedConditions.elementToBeClickable(CLEAR_ALL)).click();
    return this;
  }

  /**
   * Reads the text shown instead of the table when nothing is compared, waiting until it is
   * visible.
   *
   * @return message text
   */
  @Step("Read the message of the empty comparison")
  public String getEmptyMessage() {
    return wait.until(ExpectedConditions.visibilityOfElementLocated(EMPTY_MESSAGE))
        .getText().trim();
  }
}
