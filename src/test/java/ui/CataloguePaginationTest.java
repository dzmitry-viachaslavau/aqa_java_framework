package ui;

import api.model.responses.Brand;
import io.qameta.allure.Description;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import pages.HomePage;
import pages.model.ProductCard;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * UI test of the pages of the catalogue. The products of a brand of its own keep the test
 * independent of the products other tests create at the same time.
 */
class CataloguePaginationTest extends BaseCatalogueUiTest {

  /** Products on a full page of the catalogue. */
  private static final int PAGE_SIZE = 9;

  @Test
  @DisplayName("[UI]. Toolshop. Catalogue: filtered products are split into pages")
  @Description("""
      1. Create a brand with 10 products through the API, one more than fits a page (precondition).
      2. Open the home page and filter by the brand.
      3. Verify page 1 is open and shows 9 products.
      4. Open page 2 and verify it shows 1 product, so the filter is kept.
      5. Verify the two pages together show each of the 10 products once.
      6. Go back to page 1 and verify it shows the same products as before.
      """)
  void filteredProductsAreSplitIntoPagesTest() {
    Brand brand = createBrand();
    List<String> created = IntStream.rangeClosed(0, PAGE_SIZE)
        .mapToObj(i -> createProduct(request -> request.withBrandId(brand.id())).name())
        .toList();

    HomePage homePage = new HomePage()
        .open()
        .toggleBrand(brand.id());
    List<String> firstPage = names(homePage);
    assertThat(homePage.getActivePageNumber()).as("open page after the filter").isEqualTo(1);
    assertThat(firstPage).as("products on page 1").hasSize(PAGE_SIZE);

    homePage.openCataloguePage(2);
    List<String> secondPage = names(homePage);
    assertThat(homePage.getActivePageNumber()).as("open page after the click").isEqualTo(2);
    assertThat(secondPage).as("products on page 2").hasSize(1);

    List<String> bothPages = new ArrayList<>(firstPage);
    bothPages.addAll(secondPage);
    assertThat(bothPages)
        .as("products on both pages")
        .containsExactlyInAnyOrderElementsOf(created);

    homePage.openCataloguePage(1);
    assertThat(names(homePage))
        .as("products on page 1 after going back")
        .containsExactlyInAnyOrderElementsOf(firstPage);
  }

  private static List<String> names(HomePage homePage) {
    return homePage.getProductCards().stream().map(ProductCard::name).toList();
  }
}
