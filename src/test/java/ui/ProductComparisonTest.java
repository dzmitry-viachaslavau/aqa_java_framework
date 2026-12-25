package ui;

import api.model.responses.Brand;
import api.model.responses.ProductResponse;
import io.qameta.allure.Description;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import pages.ComparisonPage;
import pages.ProductPage;
import pages.model.ComparedProduct;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * UI test of the product comparison.
 */
class ProductComparisonTest extends BaseCatalogueUiTest {

  @Test
  @DisplayName("[UI]. Toolshop. Comparison: products are compared, removed and cleared")
  @Description("""
      1. Create two brands and a product of each through the API: one in stock, one out of stock
         (preconditions).
      2. Add both products to the comparison on their pages and open the comparison.
      3. Verify the name, price, brand, category and availability of both products.
      4. Remove the first product and verify only the second one is left.
      5. Click 'Clear All' and verify the message that nothing is selected.
      """)
  void comparisonShowsSelectedProductsTest() {
    Brand firstBrand = createBrand();
    Brand secondBrand = createBrand();
    ProductResponse inStock =
        createProduct(request -> request.withBrandId(firstBrand.id()).withPrice(12.5));
    ProductResponse outOfStock =
        createProduct(request -> request.withBrandId(secondBrand.id()).withPrice(99.99)
            .withStock(0));
    ComparedProduct first = new ComparedProduct(inStock.name(), new BigDecimal("12.50"),
        firstBrand.name(), inStock.category().name(), "In Stock");
    ComparedProduct second = new ComparedProduct(outOfStock.name(), new BigDecimal("99.99"),
        secondBrand.name(), outOfStock.category().name(), "Out of Stock");

    ProductPage.open(inStock.id(), inStock.name()).addToComparison();
    ComparisonPage comparisonPage = ProductPage.open(outOfStock.id(), outOfStock.name())
        .addToComparison()
        .openComparison();
    assertThat(comparisonPage.getProducts())
        .as("compared products")
        .containsExactly(first, second);

    comparisonPage.removeProduct(inStock.name());
    assertThat(comparisonPage.getProducts())
        .as("compared products after the removal")
        .containsExactly(second);

    comparisonPage.clearAll();
    assertThat(comparisonPage.getEmptyMessage())
        .as("message of the empty comparison")
        .isEqualTo("No products selected for comparison. Add products from the overview page.");
  }
}
