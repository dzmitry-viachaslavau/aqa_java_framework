package ui;

import api.base.AuthTokens;
import api.client.BrandsClient;
import api.client.CategoriesClient;
import api.client.ProductsClient;
import api.client.UsersClient;
import api.model.requests.ProductRequest;
import api.model.responses.Brand;
import api.model.responses.Category;
import api.model.responses.ProductResponse;
import io.restassured.response.Response;
import org.junit.jupiter.api.AfterEach;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ui.support.ApiOrders;
import ui.support.TestCustomer;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;

import static api.base.BaseApiTest.SPEC;

/**
 * Base class for UI tests that create their own products, brands, categories and customers through
 * the API.
 * Everything created with its methods is deleted after the test.
 */
abstract class BaseCatalogueUiTest extends BaseUITest {

  private static final Logger LOG = LoggerFactory.getLogger(BaseCatalogueUiTest.class);

  private final List<String> createdCustomerIds = new ArrayList<>();
  private final List<String> createdProductIds = new ArrayList<>();
  private final List<String> createdBrandIds = new ArrayList<>();
  private final List<String> createdCategoryIds = new ArrayList<>();

  /**
   * Deletes what the test created. The order matters: a customer is deleted with their favorites,
   * and a product cannot be deleted while a favorite refers to it, nor a brand or a category while
   * a product does. Subcategories go before their parent. A failed cleanup is logged and never
   * fails a passed test.
   */
  @AfterEach
  void deleteCreatedData() {
    createdCustomerIds.forEach(id -> delete("/users/" + id,
        () -> new UsersClient(SPEC).delete(id, AuthTokens.admin())));
    createdProductIds.forEach(id -> delete("/products/" + id,
        () -> new ProductsClient(SPEC).delete(id, AuthTokens.admin())));
    createdBrandIds.forEach(id -> delete("/brands/" + id,
        () -> new BrandsClient(SPEC).delete(id, AuthTokens.admin())));
    // created last is deleted first: a parent is always created before its subcategories
    createdCategoryIds.reversed().forEach(id -> delete("/categories/" + id,
        () -> new CategoriesClient(SPEC).delete(id, AuthTokens.admin())));
  }

  /**
   * Sends a DELETE of the cleanup and logs a problem instead of throwing it.
   *
   * @param path    what is deleted, for the log
   * @param request sends the request
   */
  protected void delete(String path, Supplier<Response> request) {
    try {
      int status = request.get().statusCode();
      if (status != 204) {
        LOG.warn("Cleanup: DELETE {} returned {}", path, status);
      }
    } catch (RuntimeException | AssertionError e) {
      LOG.warn("Cleanup: DELETE {} failed", path, e);
    }
  }

  /**
   * @return a new customer, deleted after the test
   */
  protected TestCustomer registerCustomer() {
    TestCustomer customer = ApiOrders.registerCustomer();
    createdCustomerIds.add(customer.id());
    return customer;
  }

  /**
   * @return a new product in stock, deleted after the test
   */
  protected ProductResponse createProduct() {
    return createProduct(request -> request);
  }

  /**
   * @param changes what to change in the request of a product in stock
   * @return a new product, deleted after the test
   */
  protected ProductResponse createProduct(UnaryOperator<ProductRequest> changes) {
    ProductResponse product = ApiOrders.createProduct(changes);
    createdProductIds.add(product.id());
    return product;
  }

  /**
   * @return a new brand, deleted after the test
   */
  protected Brand createBrand() {
    Brand brand = ApiOrders.createBrand();
    createdBrandIds.add(brand.id());
    return brand;
  }

  /**
   * @return a new top-level category, deleted after the test
   */
  protected Category createCategory() {
    return createSubcategory(null);
  }

  /**
   * @param parentId id of the parent category
   * @return a new category under the parent, deleted after the test
   */
  protected Category createSubcategory(String parentId) {
    Category category = ApiOrders.createCategory(parentId);
    createdCategoryIds.add(category.id());
    return category;
  }
}
