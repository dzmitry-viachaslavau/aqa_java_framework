package api.products;

import api.model.requests.ProductRequest;
import api.model.responses.ProductPage;
import api.model.responses.ProductResponse;
import helpers.ProductRequestFactory;
import io.qameta.allure.Description;
import io.restassured.response.Response;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import tags.KnownBug;
import tags.Smoke;

import java.time.Duration;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.junit.jupiter.api.Assertions.assertAll;

/**
 * Tests of the read endpoints of {@code /products}: the catalogue list with paging, filters and
 * sorting, one product, related products and search, each also through the HTTP {@code QUERY}
 * method that takes the parameters in a JSON body. All of them are public (no token).
 *
 * <p>The seeded catalogue is only read. Tests that need exact data create their own product with a
 * unique name; {@link BaseProductsTest} deletes it afterwards.
 */
public class ProductsReadTest extends BaseProductsTest {

  private static final String JSON = "application/json";
  private static final int PAGE_SIZE = 9;
  /** Related products are capped at 10; with the 2 test products a category of 8 stays below it. */
  private static final int MAX_CATEGORY_SIZE_FOR_RELATED = 8;

  // ---------------------------------------------------------------- GET /products

  /**
   * The first catalogue page carries the paging metadata and full product items.
   */
  @Test
  @Smoke
  @DisplayName("GET /products returns 200 and the first page with paging metadata")
  @Description("""
      1. Request the first page: GET /products?page=1.
      2. Verify the response status is 200.
      3. Verify paging: current_page is 1, per_page is 9, from is 1, to is 9,
         last_page equals total divided by 9 rounded up.
      4. Verify 'data' holds 9 products, each with id, name, price, category, brand and image.
      """)
  void getProductsReturnsFirstPageTest() {
    Response response = products.getProducts(1);

    assertThat(response.statusCode()).isEqualTo(200);
    ProductPage page = response.as(ProductPage.class);
    assertAll(
        () -> assertThat(page.currentPage()).isEqualTo(1),
        () -> assertThat(page.perPage()).isEqualTo(PAGE_SIZE),
        () -> assertThat(page.from()).isEqualTo(1),
        () -> assertThat(page.to()).isEqualTo(PAGE_SIZE),
        () -> assertThat(page.lastPage())
            .isEqualTo((int) Math.ceil(page.total() / (double) PAGE_SIZE)),
        () -> assertThat(page.data()).hasSize(PAGE_SIZE).allSatisfy(product -> {
          assertThat(product.id()).isNotBlank();
          assertThat(product.name()).isNotBlank();
          assertThat(product.price()).isNotNull();
          assertThat(product.category()).isNotNull();
          assertThat(product.brand()).isNotNull();
          assertThat(product.productImage()).isNotNull();
        }));
  }

  /**
   * Two neighbouring pages continue each other without repeating a product.
   */
  @Test
  @DisplayName("GET /products returns different products on page 2 than on page 1")
  @Description("""
      1. Request page 1 and page 2 of the catalogue.
      2. Verify both responses have status 200.
      3. Verify page 2 reports current_page 2, from 10 and to 18.
      4. Verify no product id of page 2 appears on page 1.
      """)
  void secondPageContinuesFirstPageTest() {
    Response firstResponse = products.getProducts(1);
    Response secondResponse = products.getProducts(2);

    assertAll(
        () -> assertThat(firstResponse.statusCode()).isEqualTo(200),
        () -> assertThat(secondResponse.statusCode()).isEqualTo(200));
    ProductPage first = firstResponse.as(ProductPage.class);
    ProductPage second = secondResponse.as(ProductPage.class);
    assertAll(
        () -> assertThat(second.currentPage()).isEqualTo(2),
        () -> assertThat(second.from()).isEqualTo(PAGE_SIZE + 1),
        () -> assertThat(second.to()).isEqualTo(2 * PAGE_SIZE),
        () -> assertThat(ids(second)).doesNotContainAnyElementsOf(ids(first)));
  }

  /**
   * The last page holds only what is left after the full pages.
   */
  @Test
  @DisplayName("GET /products returns the remainder of the products on the last page")
  @Description("""
      1. Request page 1 and read last_page.
      2. Request the last page.
      3. Verify the response status is 200 and current_page equals last_page of that response.
      4. Verify the page holds total minus 9 times (last_page - 1) products, with total of that
         response.
      Other tests create and delete products in parallel, so the expected size is computed from
      the same response; if the last page moved between the two requests, both are repeated.
      """)
  void lastPageHoldsRemainderTest() {
    await().atMost(Duration.ofSeconds(15)).pollInterval(Duration.ofMillis(500))
        .untilAsserted(() -> {
          int lastPage = products.getProducts(1).as(ProductPage.class).lastPage();

          Response response = products.getProducts(lastPage);

          assertThat(response.statusCode()).isEqualTo(200);
          ProductPage last = response.as(ProductPage.class);
          assertThat(last.currentPage()).as("current page").isEqualTo(last.lastPage());
          assertThat(last.data()).as("products on the last page")
              .hasSize(last.total() - PAGE_SIZE * (last.lastPage() - 1));
        });
  }

  /**
   * A page after the last one is not an error: it is simply empty.
   */
  @Test
  @DisplayName("GET /products returns 200 and an empty page beyond the last page")
  @Description("""
      1. Request page 1 and read last_page.
      2. Request the page after the last one.
      3. Verify the response status is 200 and current_page is the requested number.
      4. Verify 'data' is empty and 'from' and 'to' are null.
      """)
  void pageBeyondLastIsEmptyTest() {
    int beyondLast = products.getProducts(1).as(ProductPage.class).lastPage() + 1;

    Response response = products.getProducts(beyondLast);

    assertThat(response.statusCode()).isEqualTo(200);
    ProductPage page = response.as(ProductPage.class);
    assertAll(
        () -> assertThat(page.currentPage()).isEqualTo(beyondLast),
        () -> assertThat(page.data()).isEmpty(),
        () -> assertThat(page.from()).isNull(),
        () -> assertThat(page.to()).isNull());
  }

  /**
   * A page number that is not a positive integer is replaced by page 1.
   *
   * @param page the invalid value of the {@code page} parameter
   */
  @ParameterizedTest(name = "page={0}")
  @ValueSource(strings = {"0", "-1", "abc"})
  @DisplayName("GET /products returns the first page for an invalid page number")
  @Description("""
      1. Request GET /products with an invalid page parameter (0, -1 or text).
      2. Verify the response status is 200.
      3. Verify current_page is 1 and 'data' holds 9 products.
      """)
  void invalidPageFallsBackToFirstPageTest(String page) {
    Response response = products.getProducts(Map.of("page", page));

    assertThat(response.statusCode()).isEqualTo(200);
    ProductPage result = response.as(ProductPage.class);
    assertAll(
        () -> assertThat(result.currentPage()).isEqualTo(1),
        () -> assertThat(result.data()).hasSize(PAGE_SIZE));
  }

  /**
   * The brand filter returns only products of that brand.
   */
  @Test
  @DisplayName("GET /products?by_brand returns only products of that brand")
  @Description("""
      1. Take the brand id of the first catalogue product.
      2. Request GET /products?by_brand=<brand id>.
      3. Verify the response status is 200 and 'data' is not empty.
      4. Verify every product on the page has that brand.
      """)
  void filterByBrandTest() {
    String brandId = catalogueProduct().brand().id();

    Response response = products.getProducts(Map.of("by_brand", brandId));

    assertThat(response.statusCode()).isEqualTo(200);
    assertThat(response.as(ProductPage.class).data())
        .isNotEmpty()
        .allSatisfy(product -> assertThat(product.brand().id()).isEqualTo(brandId));
  }

  /**
   * The category filter returns only products of that category.
   */
  @Test
  @DisplayName("GET /products?by_category returns only products of that category")
  @Description("""
      1. Take the category id of the first catalogue product.
      2. Request GET /products?by_category=<category id>.
      3. Verify the response status is 200 and 'data' is not empty.
      4. Verify every product on the page has that category.
      """)
  void filterByCategoryTest() {
    String categoryId = catalogueProduct().category().id();

    Response response = products.getProducts(Map.of("by_category", categoryId));

    assertThat(response.statusCode()).isEqualTo(200);
    assertThat(response.as(ProductPage.class).data())
        .isNotEmpty()
        .allSatisfy(product -> assertThat(product.category().id()).isEqualTo(categoryId));
  }

  /**
   * A filter that matches nothing gives an empty page, not an error.
   */
  @Test
  @DisplayName("GET /products?by_brand returns an empty page for an unknown brand")
  @Description("""
      1. Request GET /products?by_brand=<id that does not exist>.
      2. Verify the response status is 200.
      3. Verify 'data' is empty and total is 0.
      """)
  void filterByUnknownBrandIsEmptyTest() {
    Response response = products.getProducts(Map.of("by_brand", "no-such-brand"));

    assertThat(response.statusCode()).isEqualTo(200);
    ProductPage page = response.as(ProductPage.class);
    assertAll(
        () -> assertThat(page.data()).isEmpty(),
        () -> assertThat(page.total()).isZero());
  }

  /**
   * The rental filter returns rentals; the plain list never shows them.
   */
  @Test
  @DisplayName("GET /products?is_rental=true returns only rental products")
  @Description("""
      1. Request GET /products?is_rental=true.
      2. Verify the response status is 200 and 'data' is not empty.
      3. Verify every product is a rental.
      4. Request the plain list GET /products?page=1 and verify no product on it is a rental.
      """)
  void filterByRentalTest() {
    Response response = products.getProducts(Map.of("is_rental", true));

    assertThat(response.statusCode()).isEqualTo(200);
    assertAll(
        () -> assertThat(response.as(ProductPage.class).data())
            .isNotEmpty()
            .allSatisfy(product -> assertThat(product.rental()).isTrue()),
        () -> assertThat(products.getProducts(1).as(ProductPage.class).data())
            .allSatisfy(product -> assertThat(product.rental()).isFalse()));
  }

  /**
   * The eco filter returns only eco friendly products.
   */
  @Test
  @DisplayName("GET /products?eco_friendly=true returns only eco friendly products")
  @Description("""
      1. Request GET /products?eco_friendly=true.
      2. Verify the response status is 200 and 'data' is not empty.
      3. Verify every product is eco friendly.
      """)
  void filterByEcoFriendlyTest() {
    Response response = products.getProducts(Map.of("eco_friendly", true));

    assertThat(response.statusCode()).isEqualTo(200);
    assertThat(response.as(ProductPage.class).data())
        .isNotEmpty()
        .allSatisfy(product -> assertThat(product.ecoFriendly()).isTrue());
  }

  /**
   * The price range filter keeps only products inside the range, bounds included.
   */
  @Test
  @DisplayName("GET /products?between=price,10,20 returns only products priced 10 to 20")
  @Description("""
      1. Request GET /products?between=price,10,20.
      2. Verify the response status is 200 and 'data' is not empty.
      3. Verify every price is between 10 and 20 inclusive.
      """)
  void filterByPriceRangeTest() {
    Response response = products.getProducts(Map.of("between", "price,10,20"));

    assertThat(response.statusCode()).isEqualTo(200);
    assertThat(response.as(ProductPage.class).data())
        .isNotEmpty()
        .allSatisfy(product -> assertThat(product.price()).isBetween(10.0, 20.0));
  }

  /**
   * The sort parameter orders the page by price or name.
   *
   * @param caseName   what is sorted, shown in the test name
   * @param sort       value of the {@code sort} parameter: field and direction
   * @param comparator the order the products must follow
   */
  @ParameterizedTest(name = "{0}")
  @MethodSource("sortings")
  @DisplayName("GET /products?sort returns products in the requested order")
  @Description("""
      1. Request GET /products?sort=<field>,<direction> (the case under test).
      2. Verify the response status is 200 and 'data' is not empty.
      3. Verify the products on the page follow the requested order.
      """)
  void sortOrdersProductsTest(String caseName, String sort, Comparator<ProductResponse> comparator) {
    Response response = products.getProducts(Map.of("sort", sort));

    assertThat(response.statusCode()).isEqualTo(200);
    assertThat(response.as(ProductPage.class).data())
        .isNotEmpty()
        .isSortedAccordingTo(comparator);
  }

  static Stream<Arguments> sortings() {
    Comparator<ProductResponse> byPrice = Comparator.comparing(ProductResponse::price);
    Comparator<ProductResponse> byName =
        Comparator.comparing(ProductResponse::name, String.CASE_INSENSITIVE_ORDER);
    return Stream.of(
        Arguments.of("price ascending", "price,asc", byPrice),
        Arguments.of("price descending", "price,desc", byPrice.reversed()),
        Arguments.of("name ascending", "name,asc", byName),
        Arguments.of("name descending", "name,desc", byName.reversed()));
  }

  // ---------------------------------------------------------------- QUERY /products

  /**
   * {@code QUERY} with a page in the body returns what {@code GET} with the same parameter does.
   */
  @Test
  @DisplayName("QUERY /products returns the same page as GET /products")
  @Description("""
      1. Request page 2 with GET /products?page=2.
      2. Request the same with QUERY /products and the JSON body {"page": 2}.
      3. Verify the QUERY response status is 200 and current_page is 2.
      4. Verify the QUERY page holds the same products, in the same order, as the GET page.
      5. Verify the QUERY response header Accept-Query is application/json.
      """)
  void queryProductsMatchesGetTest() {
    ProductPage expected = products.getProducts(2).as(ProductPage.class);

    Response response = products.queryProducts(Map.of("page", 2));

    assertThat(response.statusCode()).isEqualTo(200);
    ProductPage actual = response.as(ProductPage.class);
    assertAll(
        () -> assertThat(actual.currentPage()).isEqualTo(2),
        () -> assertThat(ids(actual)).containsExactlyElementsOf(ids(expected)),
        () -> assertThat(response.header("Accept-Query")).isEqualTo(JSON));
  }

  /**
   * Filters travel in the {@code QUERY} body just as they do in the {@code GET} query string.
   */
  @Test
  @DisplayName("QUERY /products applies a filter from the body")
  @Description("""
      1. Create a brand and two products of that brand (a brand of its own: other tests keep
         adding products with the brands of the seed, so their counts change during a run).
      2. Request QUERY /products with the JSON body {"by_brand": "<brand id>"}.
      3. Verify the response status is 200.
      4. Verify the page holds exactly the two products and the total is 2, the same as GET with
         by_brand.
      """)
  void queryProductsAppliesFilterTest() {
    ProductResponse template = catalogueProduct();
    String brandId = createBrand();
    ProductResponse first =
        createProduct(ProductRequestFactory.valid(template).withBrandId(brandId));
    ProductResponse second =
        createProduct(ProductRequestFactory.valid(template).withBrandId(brandId));
    ProductPage expected = products.getProducts(Map.of("by_brand", brandId)).as(ProductPage.class);

    Response response = products.queryProducts(Map.of("by_brand", brandId));

    assertThat(response.statusCode()).isEqualTo(200);
    ProductPage actual = response.as(ProductPage.class);
    assertAll(
        () -> assertThat(ids(actual)).as("products of the brand")
            .containsExactlyInAnyOrder(first.id(), second.id()),
        () -> assertThat(actual.data())
            .allSatisfy(product -> assertThat(product.brand().id()).isEqualTo(brandId)),
        () -> assertThat(actual.total()).as("total").isEqualTo(2),
        () -> assertThat(actual.total()).as("total of GET with by_brand")
            .isEqualTo(expected.total()));
  }

  /**
   * An empty query document means "no parameters": the first page.
   */
  @Test
  @DisplayName("QUERY /products with an empty JSON body returns the first page")
  @Description("""
      1. Request QUERY /products with the JSON body {}.
      2. Verify the response status is 200.
      3. Verify current_page is 1 and 'data' holds 9 products.
      """)
  void queryProductsWithEmptyBodyReturnsFirstPageTest() {
    Response response = products.queryProducts(Map.of());

    assertThat(response.statusCode()).isEqualTo(200);
    ProductPage page = response.as(ProductPage.class);
    assertAll(
        () -> assertThat(page.currentPage()).isEqualTo(1),
        () -> assertThat(page.data()).hasSize(PAGE_SIZE));
  }

  /**
   * {@code QUERY} bodies must be JSON; the API refuses any other content type.
   */
  @Test
  @DisplayName("QUERY /products returns 415 for a body that is not JSON")
  @Description("""
      1. Request QUERY /products with Content-Type text/plain.
      2. Verify the response status is 415.
      3. Verify the error message says the content type must be application/json.
      """)
  void queryProductsRejectsNonJsonBodyTest() {
    Response response = products.queryProducts("page=2", "text/plain");

    assertThat(response.statusCode()).isEqualTo(415);
    assertThat(response.jsonPath().getString("message")).contains(JSON);
  }

  // ---------------------------------------------------------------- GET /products/{id}

  /**
   * One product comes back with everything that was stored, plus an empty list of specifications.
   */
  @Test
  @DisplayName("GET /products/{id} returns 200 and the product")
  @Description("""
      1. Create a product with a unique name through the API.
      2. Request it: GET /products/{id}.
      3. Verify the response status is 200.
      4. Verify id, name, description, price, flags, category, brand and image equal the request.
      5. Verify 'specs' is an empty list (a new product has none).
      """)
  void getProductReturnsProductTest() {
    ProductRequest request = ProductRequestFactory.valid(catalogueProduct());
    ProductResponse created = createProduct(request);

    Response response = products.getProduct(created.id());

    assertThat(response.statusCode()).isEqualTo(200);
    ProductResponse product = response.as(ProductResponse.class);
    assertAll(
        () -> assertThat(product.id()).isEqualTo(created.id()),
        () -> assertThat(product.name()).isEqualTo(request.name()),
        () -> assertThat(product.description()).isEqualTo(request.description()),
        () -> assertThat(product.price()).isEqualTo(request.price()),
        () -> assertThat(product.locationOffer()).isEqualTo(request.locationOffer()),
        () -> assertThat(product.rental()).isEqualTo(request.rental()),
        () -> assertThat(product.category().id()).isEqualTo(request.categoryId()),
        () -> assertThat(product.brand().id()).isEqualTo(request.brandId()),
        () -> assertThat(product.productImage().id()).isEqualTo(request.productImageId()),
        () -> assertThat(product.specs()).isEmpty());
  }

  /**
   * An id that no product has is answered with 404 and a message.
   */
  @Test
  @DisplayName("GET /products/{id} returns 404 for an unknown id")
  @Description("""
      1. Request GET /products/<id that does not exist>.
      2. Verify the response status is 404.
      3. Verify the message is "Requested item not found".
      """)
  void getUnknownProductReturns404Test() {
    Response response = products.getProduct("no-such-product");

    assertThat(response.statusCode()).isEqualTo(404);
    assertThat(response.jsonPath().getString("message")).isEqualTo("Requested item not found");
  }

  // ---------------------------------------------------------------- GET /products/{id}/related

  /**
   * Related products are the other products of the same category, never the product itself.
   */
  @Test
  @DisplayName("GET /products/{id}/related returns other products of the same category")
  @Description("""
      1. Find a catalogue category with few products (related products are capped at 10).
      2. Create two products with unique names in that category.
      3. Request GET /products/{id}/related for the first one.
      4. Verify the response status is 200 and the list has at most 10 products.
      5. Verify every product in it has the category of the first product.
      6. Verify the second product is in the list and the first one is not.
      """)
  void relatedProductsShareCategoryTest() {
    ProductResponse catalogueProduct = productFromSmallCategory();
    ProductResponse product = createProduct(ProductRequestFactory.valid(catalogueProduct));
    ProductResponse sibling = createProduct(ProductRequestFactory.valid(catalogueProduct));

    Response response = products.getRelatedProducts(product.id());

    assertThat(response.statusCode()).isEqualTo(200);
    List<ProductResponse> related = List.of(response.as(ProductResponse[].class));
    assertAll(
        () -> assertThat(related)
            .hasSizeLessThanOrEqualTo(10)
            .allSatisfy(item ->
                assertThat(item.category().id()).isEqualTo(product.category().id())),
        () -> assertThat(related).extracting(ProductResponse::id)
            .contains(sibling.id())
            .doesNotContain(product.id()));
  }

  /**
   * Related products of an unknown id should be a 404 like the other endpoints; the stand
   * answers 500 with an exception dump.
   */
  @Test
  @KnownBug("BUG: GET /products/{unknown id}/related returns 500 instead of 404")
  @DisplayName("GET /products/{id}/related returns 404 for an unknown id")
  @Description("""
      1. Request GET /products/<id that does not exist>/related.
      2. Verify the response status is 404.
      3. Verify the message is "Requested item not found".
      """)
  void relatedOfUnknownProductReturns404Test() {
    Response response = products.getRelatedProducts("no-such-product");

    assertThat(response.statusCode()).isEqualTo(404);
    assertThat(response.jsonPath().getString("message")).isEqualTo("Requested item not found");
  }

  // ---------------------------------------------------------------- GET /products/search

  /**
   * Search finds a product by a word of its name.
   */
  @Test
  @DisplayName("GET /products/search returns 200 and the matching product")
  @Description("""
      1. Create a product whose name contains a unique word.
      2. Request GET /products/search?q=<unique word>.
      3. Verify the response status is 200.
      4. Verify exactly one product is found and it is the created one, with the same name.
      """)
  void searchFindsProductByNameTest() {
    ProductResponse created = createProduct(ProductRequestFactory.valid(catalogueProduct()));
    String word = firstWord(created.name());

    Response response = products.search(Map.of("q", word));

    assertThat(response.statusCode()).isEqualTo(200);
    ProductPage page = response.as(ProductPage.class);
    assertAll(
        () -> assertThat(page.total()).isEqualTo(1),
        () -> assertThat(page.data()).singleElement().satisfies(found -> {
          assertThat(found.id()).isEqualTo(created.id());
          assertThat(found.name()).isEqualTo(created.name());
        }));
  }

  /**
   * Upper case in the query does not change the result.
   */
  @Test
  @DisplayName("GET /products/search ignores the case of the query")
  @Description("""
      1. Create a product whose name contains a unique word.
      2. Search for the word in upper case.
      3. Verify the response status is 200.
      4. Verify the created product is found.
      """)
  void searchIgnoresCaseTest() {
    ProductResponse created = createProduct(ProductRequestFactory.valid(catalogueProduct()));

    Response response = products.search(Map.of("q", firstWord(created.name()).toUpperCase()));

    assertThat(response.statusCode()).isEqualTo(200);
    assertThat(ids(response.as(ProductPage.class))).containsExactly(created.id());
  }

  /**
   * With several words every one of them must be in the name.
   */
  @Test
  @DisplayName("GET /products/search requires every word of the query")
  @Description("""
      1. Create a product named "<unique word> Hammer".
      2. Search for "<unique word> Hammer" and verify the product is found.
      3. Search for "<unique word> Spanner" and verify nothing is found.
      """)
  void searchRequiresAllWordsTest() {
    ProductResponse created = createProduct(ProductRequestFactory.valid(catalogueProduct()));
    String word = firstWord(created.name());

    Response both = products.search(Map.of("q", word + " Hammer"));
    Response onlyOne = products.search(Map.of("q", word + " Spanner"));

    assertThat(both.statusCode()).isEqualTo(200);
    assertThat(ids(both.as(ProductPage.class))).containsExactly(created.id());
    assertThat(onlyOne.statusCode()).isEqualTo(200);
    assertThat(onlyOne.as(ProductPage.class).data()).isEmpty();
  }

  /**
   * A query shorter than 4 characters is matched as a substring of the name.
   */
  @Test
  @DisplayName("GET /products/search matches a short query as part of the name")
  @Description("""
      1. Request GET /products/search?q=ham (3 characters).
      2. Verify the response status is 200 and 'data' is not empty.
      3. Verify every found name contains "ham", ignoring case.
      """)
  void searchWithShortQueryMatchesSubstringTest() {
    Response response = products.search(Map.of("q", "ham"));

    assertThat(response.statusCode()).isEqualTo(200);
    assertThat(response.as(ProductPage.class).data())
        .isNotEmpty()
        .allSatisfy(product -> assertThat(product.name().toLowerCase()).contains("ham"));
  }

  /**
   * Queries that match nothing, or contain nothing searchable, give an empty page, never an error.
   *
   * @param caseName what is special about the query, shown in the test name
   * @param params   query parameters of the request
   */
  @ParameterizedTest(name = "{0}")
  @MethodSource("queriesWithoutResults")
  @DisplayName("GET /products/search returns 200 and an empty page when nothing matches")
  @Description("""
      1. Request GET /products/search with a query that matches nothing (the case under test).
      2. Verify the response status is 200.
      3. Verify 'data' is empty and total is 0.
      """)
  void searchWithoutResultsReturnsEmptyPageTest(String caseName, Map<String, String> params) {
    Response response = products.search(params);

    assertThat(response.statusCode()).isEqualTo(200);
    ProductPage page = response.as(ProductPage.class);
    assertAll(
        () -> assertThat(page.data()).isEmpty(),
        () -> assertThat(page.total()).isZero());
  }

  static Stream<Arguments> queriesWithoutResults() {
    return Stream.of(
        Arguments.of("no product has this word", Map.of("q", "zzzzzzzz")),
        Arguments.of("q is empty", Map.of("q", "")),
        Arguments.of("q is missing", Map.of()),
        Arguments.of("q has only special characters", Map.of("q", "@#$%")),
        Arguments.of("q looks like SQL injection", Map.of("q", "' OR 1=1 --")));
  }

  /**
   * Searching a page after the last one gives an empty page, like the catalogue does.
   */
  @Test
  @DisplayName("GET /products/search returns an empty page beyond the last page")
  @Description("""
      1. Create a product whose name contains a unique word (one search result).
      2. Request GET /products/search?q=<unique word>&page=2.
      3. Verify the response status is 200 and current_page is 2.
      4. Verify 'data' is empty while total is still 1.
      """)
  void searchPageBeyondLastIsEmptyTest() {
    ProductResponse created = createProduct(ProductRequestFactory.valid(catalogueProduct()));

    Response response = products.search(Map.of("q", firstWord(created.name()), "page", 2));

    assertThat(response.statusCode()).isEqualTo(200);
    ProductPage page = response.as(ProductPage.class);
    assertAll(
        () -> assertThat(page.currentPage()).isEqualTo(2),
        () -> assertThat(page.data()).isEmpty(),
        () -> assertThat(page.total()).isEqualTo(1));
  }

  // ---------------------------------------------------------------- QUERY /products/search

  /**
   * {@code QUERY} search with the text in the body finds what {@code GET} search finds.
   */
  @Test
  @DisplayName("QUERY /products/search returns the same result as GET /products/search")
  @Description("""
      1. Create a product whose name contains a unique word.
      2. Request QUERY /products/search with the JSON body {"q": "<unique word>"}.
      3. Verify the response status is 200.
      4. Verify exactly the created product is found.
      """)
  void querySearchMatchesGetTest() {
    ProductResponse created = createProduct(ProductRequestFactory.valid(catalogueProduct()));

    Response response = products.querySearch(Map.of("q", firstWord(created.name())));

    assertThat(response.statusCode()).isEqualTo(200);
    assertThat(ids(response.as(ProductPage.class))).containsExactly(created.id());
  }

  /**
   * Without a query text there is nothing to search for.
   */
  @Test
  @DisplayName("QUERY /products/search with an empty JSON body returns an empty page")
  @Description("""
      1. Request QUERY /products/search with the JSON body {}.
      2. Verify the response status is 200.
      3. Verify 'data' is empty and total is 0.
      """)
  void querySearchWithEmptyBodyReturnsEmptyPageTest() {
    Response response = products.querySearch(Map.of());

    assertThat(response.statusCode()).isEqualTo(200);
    ProductPage page = response.as(ProductPage.class);
    assertAll(
        () -> assertThat(page.data()).isEmpty(),
        () -> assertThat(page.total()).isZero());
  }

  /**
   * {@code QUERY} search bodies must be JSON too.
   */
  @Test
  @DisplayName("QUERY /products/search returns 415 for a body that is not JSON")
  @Description("""
      1. Request QUERY /products/search with Content-Type text/plain.
      2. Verify the response status is 415.
      3. Verify the error message says the content type must be application/json.
      """)
  void querySearchRejectsNonJsonBodyTest() {
    Response response = products.querySearch("q=pliers", "text/plain");

    assertThat(response.statusCode()).isEqualTo(415);
    assertThat(response.jsonPath().getString("message")).contains(JSON);
  }

  // ---------------------------------------------------------------- helpers

  /**
   * A catalogue product whose category is small enough that the related products of a new product
   * in it (all the others, at most 10 are returned) include the other test product. Searching
   * for the category keeps the test independent of leftover products in a big category.
   */
  private ProductResponse productFromSmallCategory() {
    int lastPage = products.getProducts(1).as(ProductPage.class).lastPage();
    Map<String, ProductResponse> firstProductOfCategory = new LinkedHashMap<>();
    for (int page = 1; page <= lastPage; page++) {
      for (ProductResponse product : products.getProducts(page).as(ProductPage.class).data()) {
        firstProductOfCategory.putIfAbsent(product.category().id(), product);
      }
    }
    for (Map.Entry<String, ProductResponse> entry : firstProductOfCategory.entrySet()) {
      int size = products.getProducts(Map.of("by_category", entry.getKey()))
          .as(ProductPage.class).total();
      if (size <= MAX_CATEGORY_SIZE_FOR_RELATED) {
        return entry.getValue();
      }
    }
    throw new AssertionError("No catalogue category has " + MAX_CATEGORY_SIZE_FOR_RELATED
        + " products or fewer");
  }

  private static List<String> ids(ProductPage page) {
    return page.data().stream().map(ProductResponse::id).toList();
  }

  /** The unique word the factory puts first in a product name. */
  private static String firstWord(String name) {
    return name.split(" ")[0];
  }
}
