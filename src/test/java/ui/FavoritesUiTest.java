package ui;

import api.base.AuthTokens;
import api.client.FavoritesClient;
import api.model.responses.ProductResponse;
import io.qameta.allure.Description;
import io.restassured.response.Response;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import pages.FavoritesPage;
import pages.LoginPage;
import pages.ProductPage;
import ui.support.TestCustomer;

import static api.base.BaseApiTest.SPEC;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * UI tests of the favorites, for a customer and for a visitor who is not logged in.
 */
class FavoritesUiTest extends BaseCatalogueUiTest {

  @Test
  @DisplayName("[UI]. Toolshop. Favorites: a customer adds a product and removes it")
  @Description("""
      1. Register a customer and create a product through the API (preconditions).
      2. Log in, open the page of the product and add it to the favorites.
      3. Verify the success message.
      4. Open 'My favorites' and verify the product is the only one in the list.
      5. Remove the product and verify the list is empty.
      6. Verify GET /favorites returns an empty array for the customer.
      """)
  void customerCanAddAndRemoveFavoriteTest() {
    TestCustomer customer = registerCustomer();
    ProductResponse product = createProduct();

    new LoginPage()
        .open()
        .loginAs(customer.email(), customer.password());
    ProductPage productPage = ProductPage.open(product.id(), product.name())
        .addToFavorites();
    assertThat(productPage.getSuccessMessage())
        .as("message after adding to the favorites")
        .isEqualTo("Product added to your favorites list.");

    FavoritesPage favoritesPage = productPage
        .header()
        .openFavorites()
        .waitForProduct(product.name());
    assertThat(favoritesPage.getProductNames())
        .as("products in 'My favorites'")
        .containsExactly(product.name());

    favoritesPage.remove(product.name());
    assertThat(favoritesPage.getProductNames())
        .as("products in 'My favorites' after the removal")
        .isEmpty();

    Response response = new FavoritesClient(SPEC)
        .getFavorites(AuthTokens.of(customer.email(), customer.password()));
    assertThat(response.statusCode()).as("status of GET /favorites").isEqualTo(200);
    assertThat(response.jsonPath().getList("$")).as("favorites in the API").isEmpty();
  }

  @Test
  @DisplayName("[UI]. Toolshop. Favorites: a visitor who is not logged in gets an error")
  @Description("""
      1. Create a product through the API (precondition).
      2. Open the page of the product without logging in.
      3. Click 'Add to favourites'.
      4. Verify the error message.
      """)
  void anonymousCannotAddFavoriteTest() {
    ProductResponse product = createProduct();

    ProductPage productPage = ProductPage.open(product.id(), product.name())
        .addToFavorites();

    assertThat(productPage.getErrorMessage())
        .as("error for a visitor who is not logged in")
        .isEqualTo("Unauthorized, can not add product to your favorite list.");
  }
}
