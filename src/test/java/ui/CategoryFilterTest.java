package ui;

import api.model.responses.Category;
import api.model.responses.ProductResponse;
import io.qameta.allure.Description;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import pages.HomePage;
import pages.model.ProductCard;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertAll;

/**
 * UI test of the category filter on the home page.
 */
class CategoryFilterTest extends BaseCatalogueUiTest {

  @Test
  @DisplayName("[UI]. Toolshop. Catalogue: a parent category filters by all its subcategories")
  @Description("""
      1. Create a category with two subcategories and a product in each of them through the API
         (preconditions).
      2. Open the home page and tick the parent category in the filter.
      3. Verify both subcategories are ticked and both products are shown.
      4. Untick the first subcategory.
      5. Verify only the product of the second subcategory is shown.
      """)
  void parentCategoryFiltersBySubcategoriesTest() {
    Category parent = createCategory();
    Category first = createSubcategory(parent.id());
    Category second = createSubcategory(parent.id());
    ProductResponse inFirst = createProduct(request -> request.withCategoryId(first.id()));
    ProductResponse inSecond = createProduct(request -> request.withCategoryId(second.id()));

    HomePage homePage = new HomePage()
        .open()
        .toggleCategory(parent.id());
    assertAll(
        () -> assertThat(homePage.isCategoryTicked(first.id()))
            .as("first subcategory is ticked")
            .isTrue(),
        () -> assertThat(homePage.isCategoryTicked(second.id()))
            .as("second subcategory is ticked")
            .isTrue(),
        () -> assertThat(homePage.getProductCards())
            .as("products of both subcategories")
            .extracting(ProductCard::name)
            .containsExactlyInAnyOrder(inFirst.name(), inSecond.name()));

    homePage.toggleCategory(first.id());
    assertThat(homePage.getProductCards())
        .as("products after the first subcategory is unticked")
        .extracting(ProductCard::name)
        .containsExactly(inSecond.name());
  }
}
