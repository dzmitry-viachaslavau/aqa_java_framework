package pages;

import config.Config;
import enums.ProductSorting;
import io.qameta.allure.Step;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.Select;
import pages.model.ProductCard;

import java.math.BigDecimal;
import java.util.List;

public class HomePage extends BasePage {


  private static final By SEARCH_QUERY = By.cssSelector("[data-test='search-query']");

  private static final By SEARCH_SUBMIT = By.cssSelector("[data-test='search-submit']");

  private static final By SEARCH_COMPLETED = By.cssSelector("[data-test='search_completed']");

  private static final By SORT = By.cssSelector("[data-test='sort']");

  private static final By SORTING_COMPLETED = By.cssSelector("[data-test='sorting_completed']");

  private static final By FILTER_COMPLETED = By.cssSelector("[data-test='filter_completed']");

  private static final By PRODUCT_CARD = By.cssSelector("a.card");

  private static final By CARD_NAME = By.cssSelector("[data-test='product-name']");

  private static final By CARD_PRICE = By.cssSelector("[data-test='product-price']");

  private static By brandCheckbox(String brandId) {
    return By.cssSelector("[data-test='brand-" + brandId + "']");
  }

  private static By categoryCheckbox(String categoryId) {
    return By.cssSelector("[data-test='category-" + categoryId + "']");
  }

  private static By pageLink(int page) {
    return By.cssSelector("a.page-link[aria-label='Page-" + page + "']");
  }

  private static final By ACTIVE_PAGE = By.cssSelector(".page-item.active a.page-link");

  /**
   * Opens the home page and waits until the catalogue is loaded. Without this wait the answer with
   * the initial catalogue can arrive after a sort or a filter and overwrite its result.
   *
   * @return this page, to allow chaining
   */
  @Step("Open the home page")
  public HomePage open() {
    driver.get(Config.baseUrl());
    wait.until(ExpectedConditions.visibilityOfElementLocated(PRODUCT_CARD));
    return this;
  }

  /**
   * Selects a sort order and waits until the sorted products are shown.
   *
   * @param sorting sort order to select
   * @return this page, to allow chaining
   */
  @Step("Sort the catalogue by {sorting}")
  public HomePage sortBy(ProductSorting sorting) {
    new Select(wait.until(ExpectedConditions.elementToBeClickable(SORT)))
        .selectByValue(sorting.value());
    wait.until(ExpectedConditions.visibilityOfElementLocated(SORTING_COMPLETED));
    return this;
  }

  /**
   * Ticks or unticks a brand in the filter and waits until the products are filtered.
   *
   * @param brandId id of the brand
   * @return this page, to allow chaining
   */
  @Step("Toggle the brand '{brandId}' in the filter")
  public HomePage toggleBrand(String brandId) {
    wait.until(ExpectedConditions.elementToBeClickable(brandCheckbox(brandId))).click();
    wait.until(ExpectedConditions.visibilityOfElementLocated(FILTER_COMPLETED));
    return this;
  }

  /**
   * Ticks or unticks a category in the filter and waits until the products are filtered. A click on
   * a top-level category does the same to all its subcategories.
   *
   * <p>For a top-level category the page does not mark the start of the filtering, so the wait is
   * reliable only while no other filter was used on the page. A subcategory has no such limit.
   *
   * @param categoryId id of the category
   * @return this page, to allow chaining
   */
  @Step("Toggle the category '{categoryId}' in the filter")
  public HomePage toggleCategory(String categoryId) {
    wait.until(ExpectedConditions.elementToBeClickable(categoryCheckbox(categoryId))).click();
    wait.until(ExpectedConditions.visibilityOfElementLocated(FILTER_COMPLETED));
    return this;
  }

  /**
   * Checks right now whether a category is ticked in the filter; does not wait.
   *
   * @param categoryId id of the category
   * @return {@code true} if the checkbox is ticked
   */
  @Step("Check whether the category '{categoryId}' is ticked")
  public boolean isCategoryTicked(String categoryId) {
    return driver.findElement(categoryCheckbox(categoryId)).isSelected();
  }

  /**
   * Opens another page of the catalogue by its number and waits until its products are shown. The
   * page number is highlighted before the products arrive, so the wait is for the old cards to go.
   *
   * @param page number of the page, not the one that is open
   * @return this page, to allow chaining
   */
  @Step("Open page {page} of the catalogue")
  public HomePage openCataloguePage(int page) {
    WebElement oldCard = wait.until(ExpectedConditions.visibilityOfElementLocated(PRODUCT_CARD));
    wait.until(ExpectedConditions.elementToBeClickable(pageLink(page))).click();
    wait.until(ExpectedConditions.stalenessOf(oldCard));
    wait.until(ExpectedConditions.visibilityOfElementLocated(PRODUCT_CARD));
    return this;
  }

  /**
   * Reads the number of the catalogue page that is highlighted in the pagination.
   *
   * @return page number, starting from 1
   */
  @Step("Read the number of the open catalogue page")
  public int getActivePageNumber() {
    return Integer.parseInt(
        wait.until(ExpectedConditions.visibilityOfElementLocated(ACTIVE_PAGE)).getText().trim());
  }

  /**
   * Searches the catalogue for a text and submits the search. The product list is replaced by the
   * result; wait for the product you expect when you open it.
   *
   * @param query search text, e.g. the unique name of a product
   * @return this page, to allow chaining
   */
  @Step("Search the catalogue for '{query}'")
  public HomePage search(String query) {
    fill(SEARCH_QUERY, query);
    wait.until(ExpectedConditions.elementToBeClickable(SEARCH_SUBMIT)).click();
    return this;
  }

  private static By productCard(String title) {
    return By.xpath("//a[contains(@class, 'card')][.//h5[@data-test='product-name' "
        + "and normalize-space()='" + title + "']]");
  }

  @Step("Open product '{productTitle}'")
  public ProductPage openProduct(String productTitle) {
    wait.until(ExpectedConditions.elementToBeClickable(productCard(productTitle))).click();
    wait.until(ExpectedConditions.urlContains("/product"));
    return new ProductPage(productTitle);
  }

  @Step("Wait for the search results")
  public HomePage waitForSearchResults() {
    wait.until(ExpectedConditions.visibilityOfElementLocated(SEARCH_COMPLETED));
    return this;
  }

  @Step("Read the product cards")
  public List<ProductCard> getProductCards() {
    return driver.findElements(PRODUCT_CARD).stream()
        .map(HomePage::toProductCard)
        .toList();
  }

  private static ProductCard toProductCard(WebElement card) {
    String name = card.findElement(CARD_NAME).getText().trim();
    String price = card.findElement(CARD_PRICE).getText().replace("$", "").trim();
    return new ProductCard(name, new BigDecimal(price));
  }
}
