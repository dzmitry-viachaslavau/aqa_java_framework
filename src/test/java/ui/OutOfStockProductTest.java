package ui;

import api.model.responses.ProductResponse;
import io.qameta.allure.Description;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import pages.ProductPage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertAll;

/**
 * UI test of the page of a product that is not in stock.
 */
class OutOfStockProductTest extends BaseCatalogueUiTest {

  @Test
  @DisplayName("[UI]. Toolshop. Product: a product out of stock cannot be added to the cart")
  @Description("""
      1. Create a product with zero stock through the API (precondition).
      2. Open the page of the product.
      3. Verify the 'Out of stock' message is shown.
      4. Verify the 'Add to cart' button and the quantity field are disabled.
      """)
  void outOfStockProductCannotBeAddedToCartTest() {
    ProductResponse product = createProduct(request -> request.withStock(0));

    ProductPage productPage = ProductPage.open(product.id(), product.name());

    assertAll(
        () -> assertThat(productPage.getOutOfStockMessage())
            .as("stock message")
            .isEqualTo("Out of stock"),
        () -> assertThat(productPage.isAddToCartEnabled())
            .as("'Add to cart' button is enabled")
            .isFalse(),
        () -> assertThat(productPage.isQuantityEnabled())
            .as("quantity field is enabled")
            .isFalse());
  }
}
