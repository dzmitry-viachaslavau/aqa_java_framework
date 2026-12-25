package pages.model;

import java.math.BigDecimal;

/**
 * A column of the comparison table.
 *
 * @param name         product name
 * @param price        price without the currency sign
 * @param brand        brand name
 * @param category     category name
 * @param availability {@code In Stock} or {@code Out of Stock}
 */
public record ComparedProduct(
    String name, BigDecimal price, String brand, String category, String availability) {
}
