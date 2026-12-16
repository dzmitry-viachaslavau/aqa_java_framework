package api.products;

import api.base.BaseAuthApiTest;
import api.client.BrandsClient;
import api.client.ProductsClient;
import api.model.requests.ProductRequest;
import api.model.responses.ProductPage;
import api.model.responses.ProductResponse;
import helpers.BrandRequestFactory;
import io.restassured.response.Response;
import org.junit.jupiter.api.AfterEach;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Base class for the {@code /products} API tests: the seeded catalogue product used as a
 * template, creation of test products and their cleanup.
 *
 * <p>Tokens come from {@link BaseAuthApiTest}. Seeded products are read-only for tests (other
 * tests read them). A test that needs a product creates its own with
 * {@link #createProduct(ProductRequest)} or registers one it created with
 * {@link #deleteAfterTest(String)}; {@link #deleteCreatedProducts()} removes them. A test whose
 * result depends on how many products share a brand creates its own brand with
 * {@link #createBrand()}: other tests keep adding products with the brand of the seeded template
 * product. JUnit makes a new instance of the class per test, so the lists are private to one test
 * and safe for parallel runs.
 */
public abstract class BaseProductsTest extends BaseAuthApiTest {

  private static final Logger LOG = LoggerFactory.getLogger(BaseProductsTest.class);

  /** Client of the {@code /products} endpoints. */
  protected final ProductsClient products = new ProductsClient(SPEC);

  /** Ids of the products this test created. */
  private final List<String> createdProductIds = new ArrayList<>();

  /** Ids of the brands this test created; deleted after its products, which refer to them. */
  private final List<String> createdBrandIds = new ArrayList<>();

  /**
   * Deletes the products the finished test created, then its brands (only an admin may do it; a
   * brand that a product still uses cannot be deleted, so the products go first). Cleanup problems
   * are logged, not thrown: they must not turn a passed test into a failed one. A product the test
   * itself already deleted (404) is fine.
   */
  @AfterEach
  void deleteCreatedProducts() {
    if (createdProductIds.isEmpty() && createdBrandIds.isEmpty()) {
      return;
    }
    try {
      String token = adminToken();
      for (String id : createdProductIds) {
        int status = products.delete(id, token).statusCode();
        if (status != 204 && status != 404) {
          LOG.warn("Cleanup: DELETE /products/{} returned {}", id, status);
        }
      }
      BrandsClient brands = new BrandsClient(SPEC);
      for (String id : createdBrandIds) {
        int status = brands.delete(id, token).statusCode();
        if (status != 204 && status != 404) {
          LOG.warn("Cleanup: DELETE /brands/{} returned {}", id, status);
        }
      }
    } catch (RuntimeException e) {
      LOG.warn("Cleanup: could not delete products {} or brands {}", createdProductIds,
          createdBrandIds, e);
    }
  }

  /**
   * First product of the catalogue; tests copy its category, brand and image into the products
   * they create.
   *
   * @return a seeded product, never {@code null}
   */
  protected ProductResponse catalogueProduct() {
    ProductPage page = products.getProducts(1).as(ProductPage.class);
    assertThat(page.data()).as("seeded catalogue is not empty").isNotEmpty();
    return page.data().get(0);
  }

  /**
   * Creates a product as the admin, as a precondition of a test, and schedules its deletion.
   *
   * @param request product data
   * @return the created product
   */
  protected ProductResponse createProduct(ProductRequest request) {
    Response response = products.create(request, adminToken());
    assertThat(response.statusCode()).as("precondition: create a product").isEqualTo(201);
    ProductResponse created = response.as(ProductResponse.class);
    deleteAfterTest(created.id());
    return created;
  }

  /**
   * Creates a brand as the admin, as a precondition of a test, and schedules its deletion after
   * the products of the test.
   *
   * @return id of the created brand
   */
  protected String createBrand() {
    Response response = new BrandsClient(SPEC).create(BrandRequestFactory.valid(), adminToken());
    assertThat(response.statusCode()).as("precondition: create a brand").isEqualTo(201);
    String id = response.jsonPath().getString("id");
    createdBrandIds.add(id);
    return id;
  }

  /**
   * Schedules a product that the test created itself for deletion after the test.
   *
   * @param id id of the product
   */
  protected void deleteAfterTest(String id) {
    createdProductIds.add(id);
  }
}
