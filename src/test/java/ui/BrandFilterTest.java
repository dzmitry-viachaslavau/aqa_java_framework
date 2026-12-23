package ui;

import api.model.responses.Brand;
import api.model.responses.ProductResponse;
import io.qameta.allure.Description;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import pages.HomePage;
import pages.model.ProductCard;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * UI test of the brand filter on the home page.
 */
class BrandFilterTest extends BaseCatalogueUiTest {

  @Test
  @DisplayName("[UI]. Toolshop. Catalogue: the brand filter shows only the products of the brand")
  @Description("""
      1. Create a brand and a product of this brand through the API (preconditions).
      2. Open the home page and tick the brand in the filter.
      3. Verify the created product is the only one shown.
      4. Untick the brand.
      5. Verify products of other brands are shown again.
      """)
  void brandFilterShowsOnlyProductsOfBrandTest() {
    Brand brand = createBrand();
    ProductResponse product = createProduct(request -> request.withBrandId(brand.id()));

    HomePage homePage = new HomePage()
        .open()
        .toggleBrand(brand.id());
    assertThat(homePage.getProductCards())
        .as("products of the brand '%s'", brand.name())
        .extracting(ProductCard::name)
        .containsExactly(product.name());

    homePage.toggleBrand(brand.id());
    assertThat(homePage.getProductCards())
        .as("products after the filter is removed")
        .extracting(ProductCard::name)
        .anyMatch(name -> !name.equals(product.name()));
  }
}
