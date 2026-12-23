package ui;

import enums.ProductSorting;
import io.qameta.allure.Description;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import pages.HomePage;
import pages.model.ProductCard;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * UI test of the sort select on the home page. It only reads the seeded catalogue.
 */
class ProductSortingTest extends BaseUITest {

  @ParameterizedTest(name = "{0}")
  @MethodSource("sortings")
  @DisplayName("[UI]. Toolshop. Catalogue: the products are shown in the selected order")
  @Description("""
      1. Open the home page.
      2. Select a sort order: name A-Z, name Z-A, price low to high or price high to low.
      3. Verify the product cards follow the selected order.
      """)
  void productsAreShownInSelectedOrderTest(ProductSorting sorting, Comparator<ProductCard> order) {
    List<ProductCard> cards = new HomePage()
        .open()
        .sortBy(sorting)
        .getProductCards();

    assertThat(cards)
        .as("product cards sorted by %s", sorting)
        .hasSizeGreaterThan(1)
        .isSortedAccordingTo(order);
  }

  static Stream<Arguments> sortings() {
    Comparator<ProductCard> byName =
        Comparator.comparing(ProductCard::name, String.CASE_INSENSITIVE_ORDER);
    Comparator<ProductCard> byPrice = Comparator.comparing(ProductCard::price);
    return Stream.of(
        Arguments.of(ProductSorting.NAME_ASC, byName),
        Arguments.of(ProductSorting.NAME_DESC, byName.reversed()),
        Arguments.of(ProductSorting.PRICE_ASC, byPrice),
        Arguments.of(ProductSorting.PRICE_DESC, byPrice.reversed()));
  }
}
