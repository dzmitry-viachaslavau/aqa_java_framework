package enums;

/**
 * Sort orders of the catalogue on the home page.
 *
 * <p>The {@link #value()} is the value of the option in the sort select; it does not depend on the
 * language.
 */
public enum ProductSorting {

  NAME_ASC("name,asc"),
  NAME_DESC("name,desc"),
  PRICE_ASC("price,asc"),
  PRICE_DESC("price,desc");

  private final String value;

  ProductSorting(String value) {
    this.value = value;
  }

  /**
   * @return the value of the select option
   */
  public String value() {
    return value;
  }
}
