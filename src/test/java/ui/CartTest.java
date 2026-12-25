package ui;

import api.client.CartsClient;
import api.model.responses.ProductResponse;
import io.qameta.allure.Description;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import pages.ProductPage;
import pages.checkout.CartPage;

import java.math.BigDecimal;

import static api.base.BaseApiTest.SPEC;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertAll;

/**
 * UI tests of changing the cart. No login is needed for it, so the tests run as an anonymous
 * visitor; the purchase itself is covered by {@link PurchaseProductTest}.
 */
class CartTest extends BaseCatalogueUiTest {

  /** Id of the cart of the current test, for the cleanup. */
  private String cartId;

  /**
   * Deletes the cart. It runs before the cleanup of the base class, which could not delete a
   * product that is still in a cart.
   */
  @AfterEach
  void deleteCart() {
    if (cartId != null) {
      delete("/carts/" + cartId, () -> new CartsClient(SPEC).delete(cartId));
    }
  }

  @Test
  @DisplayName("[UI]. Toolshop. Cart: changing the quantity updates the prices and the counter")
  @Description("""
      1. Create a product through the API (precondition).
      2. Add 1 unit of the product to the cart and open the cart.
      3. Change the quantity to 3.
      4. Verify the quantity, the line price, the total and the counter in the header.
      """)
  void changedQuantityUpdatesPricesAndCounterTest() {
    int newQuantity = 3;
    ProductResponse product = createProduct();
    BigDecimal expectedTotal = price(product).multiply(BigDecimal.valueOf(newQuantity));

    CartPage cartPage = openCartWith(product);
    cartPage.changeQuantity(product.name(), newQuantity);

    assertAll(
        () -> assertThat(cartPage.getQuantity(product.name()))
            .as("quantity in the cart")
            .isEqualTo(newQuantity),
        () -> assertThat(cartPage.getLinePrice(product.name()))
            .as("line price")
            .isEqualByComparingTo(expectedTotal),
        () -> assertThat(cartPage.getTotal())
            .as("total of the cart")
            .isEqualByComparingTo(expectedTotal),
        () -> assertThat(cartPage.header().getCartCount())
            .as("counter in the header")
            .isEqualTo(newQuantity));
  }

  @Test
  @DisplayName("[UI]. Toolshop. Cart: products can be removed until the cart is empty")
  @Description("""
      1. Create two products through the API (preconditions).
      2. Add 1 unit of each product to the cart and open the cart.
      3. Remove the first product.
      4. Verify only the second product is left and the total equals its price.
      5. Remove the second product.
      6. Verify the message that the cart is empty.
      """)
  void removedProductsDisappearFromCartTest() {
    ProductResponse removedFirst = createProduct();
    ProductResponse removedSecond = createProduct();

    CartPage cartPage = openCartWith(removedFirst, removedSecond);
    assertThat(cartPage.getProductTitles())
        .as("products in the cart before the removal")
        .containsExactlyInAnyOrder(removedFirst.name(), removedSecond.name());

    cartPage.removeProduct(removedFirst.name());
    assertAll(
        () -> assertThat(cartPage.getProductTitles())
            .as("products left in the cart")
            .containsExactly(removedSecond.name()),
        () -> assertThat(cartPage.getTotal())
            .as("total of the cart")
            .isEqualByComparingTo(price(removedSecond)));

    cartPage.removeProduct(removedSecond.name());
    assertThat(cartPage.getEmptyCartMessage())
        .as("message of the empty cart")
        .isEqualTo("The cart is empty. Nothing to display.");
  }

  @Test
  @DisplayName("[UI]. Toolshop. Cart: a rental with a regular product gives a 15% discount")
  @Description("""
      1. Create a regular product for $20 and a rental for $40 through the API (preconditions).
      2. Add both to the cart and open the cart.
      3. Verify the subtotal $60, the discount $9 and the total $51.
      4. Remove the rental.
      5. Verify there is no discount any more and the total is $20.
      """)
  void rentalWithRegularProductGivesDiscountTest() {
    ProductResponse regular = createProduct(request -> request.withPrice(20.0));
    ProductResponse rental =
        createProduct(request -> request.withPrice(40.0).withRental(true));

    CartPage cartPage = openCartWith(regular, rental);
    assertAll(
        () -> assertThat(cartPage.getSubtotal())
            .as("subtotal of the cart")
            .isEqualByComparingTo("60"),
        () -> assertThat(cartPage.getDiscount())
            .as("discount of the cart")
            .isEqualByComparingTo("9"),
        () -> assertThat(cartPage.getTotal())
            .as("total of the cart")
            .isEqualByComparingTo("51"));

    cartPage.removeProduct(rental.name());
    assertAll(
        () -> assertThat(cartPage.hasDiscount())
            .as("discount is shown without the rental")
            .isFalse(),
        () -> assertThat(cartPage.getTotal())
            .as("total without the rental")
            .isEqualByComparingTo("20"));
  }

  /**
   * Adds 1 unit of each product to the cart and opens the cart.
   */
  private CartPage openCartWith(ProductResponse... products) {
    ProductPage productPage = null;
    for (ProductResponse product : products) {
      productPage = ProductPage.open(product.id(), product.name());
      productPage.addToCart(1);
    }
    CartPage cartPage = productPage.openCart();
    cartId = cartPage.getCartId();
    return cartPage;
  }

  private static BigDecimal price(ProductResponse product) {
    return BigDecimal.valueOf(product.price());
  }
}
