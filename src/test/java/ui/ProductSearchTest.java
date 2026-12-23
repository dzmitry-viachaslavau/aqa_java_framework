package ui;

import api.model.responses.ProductResponse;
import io.qameta.allure.Description;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import pages.HomePage;
import pages.LoginPage;
import pages.model.ProductCard;
import ui.support.ApiOrders;
import ui.support.TestCustomer;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertAll;

public class ProductSearchTest extends BaseUITest {
  private String createdProductId;
  private String createdCustomerId;

  @Test
  @DisplayName("[UI]. Toolshop. Search: a customer finds a product by its name")
  @Description("""
      1. Register a customer and create a product through the API (preconditions).
      2. Log in as the customer and go to the home page.
      3. Search for the product by its full name.
      4. Verify exactly one product is found, with the name and the price it was created with.
      """)
  void searchProductTest() {
    TestCustomer customer = ApiOrders.registerCustomer();
    ProductResponse product = ApiOrders.createProduct();
    createdProductId = product.id();
    String productTitle = product.name();
    double price = product.price();
    BigDecimal expectedPrice = BigDecimal.valueOf(product.price());

    HomePage homePage = new LoginPage()
        .open()
        .loginAs(customer.email(), customer.password())
        .goToHomePage()
        .search(product.name())
        .waitForSearchResults();

    List<ProductCard> cards = homePage.getProductCards();
    assertThat(cards).as("products found by '%s'", productTitle).hasSize(1);

    ProductCard card = cards.get(0);
    assertAll(
        () -> assertThat(card.name())
            .as("product name on the card")
            .isEqualTo(productTitle),
        () -> assertThat(card.price()),
        () -> assertThat(card.price())
            .as("price of '%s' on the card", productTitle)
            .isEqualByComparingTo(expectedPrice));
  }
}
