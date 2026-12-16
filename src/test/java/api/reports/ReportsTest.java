package api.reports;

import api.base.BaseAuthApiTest;
import api.client.ReportsClient;
import api.model.responses.CategoryEarnings;
import api.model.responses.CountryCustomers;
import api.model.responses.CountrySales;
import api.model.responses.MonthSales;
import api.model.responses.ProductPurchases;
import api.model.responses.WeekSales;
import api.model.responses.YearSales;
import io.qameta.allure.Description;
import io.restassured.response.Response;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.time.Year;
import java.util.Comparator;
import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import tags.KnownBug;

import static api.client.ReportsClient.AVERAGE_SALES_PER_MONTH;
import static api.client.ReportsClient.AVERAGE_SALES_PER_WEEK;
import static api.client.ReportsClient.CUSTOMERS_BY_COUNTRY;
import static api.client.ReportsClient.TOP10_BEST_SELLING_CATEGORIES;
import static api.client.ReportsClient.TOP10_PURCHASED_PRODUCTS;
import static api.client.ReportsClient.TOTAL_SALES_OF_YEARS;
import static api.client.ReportsClient.TOTAL_SALES_PER_COUNTRY;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.junit.jupiter.api.Assertions.assertAll;

/**
 * Tests of the {@code /reports} endpoints: seven read-only admin reports.
 *
 * <p>The numbers in the reports depend on the seed and on the invoices and users other tests
 * created, and the server caches a report for 5 minutes. So the tests check the shape and the
 * rules of each report (sorting, row counts, year and month ranges), not exact sums. Reports are
 * limited to 60 requests per minute per user; this class sends about 20 as the admin, so do not
 * run it more than twice a minute. The limit itself is tested in {@link ReportsRateLimitTest}.
 */
public class ReportsTest extends BaseAuthApiTest {

  private static final int MONTHS = 12;
  private static final int WEEKS = 52;
  /** A year long before the shop opened: no invoice can belong to it. */
  private static final int YEAR_WITHOUT_SALES = 1999;

  private final ReportsClient reports = new ReportsClient(SPEC);

  /** The caller of a report and what the API answers to it. */
  enum Caller {
    NO_TOKEN(401, "Unauthorized"),
    INVALID_TOKEN(401, "Unauthorized"),
    CUSTOMER(403, "Forbidden");

    private final int status;
    private final String message;

    Caller(int status, String message) {
      this.status = status;
      this.message = message;
    }
  }

  // ---------------------------------------------------------------- auth, all reports

  /**
   * Every report is closed to anonymous callers and to customers.
   *
   * @param caseName what is requested and by whom, shown in the test name
   * @param path     path of the report
   * @param caller   who calls
   */
  @ParameterizedTest(name = "{0}")
  @MethodSource("unauthorizedCalls")
  @DisplayName("GET /reports/* returns 401 without a valid token and 403 for a customer")
  @Description("""
      1. Request a report without a token, with an invalid token, or with the customer token
         (the case under test).
      2. Verify the response status is 401 (no or invalid token) or 403 (customer).
      3. Verify the message is "Unauthorized" or "Forbidden" accordingly.
      """)
  void reportRefusesCallerTest(String caseName, String path, Caller caller) {
    String token = switch (caller) {
      case NO_TOKEN -> null;
      case INVALID_TOKEN -> "not-a-jwt";
      case CUSTOMER -> customerToken();
    };

    Response response = reports.get(path, token);

    assertThat(response.statusCode()).isEqualTo(caller.status);
    assertThat(response.jsonPath().getString("message")).isEqualTo(caller.message);
  }

  static Stream<Arguments> unauthorizedCalls() {
    return Stream.of(
            TOTAL_SALES_PER_COUNTRY, TOP10_PURCHASED_PRODUCTS, TOP10_BEST_SELLING_CATEGORIES,
            TOTAL_SALES_OF_YEARS, AVERAGE_SALES_PER_MONTH, AVERAGE_SALES_PER_WEEK,
            CUSTOMERS_BY_COUNTRY)
        .flatMap(path -> Stream.of(Caller.values())
            .map(caller -> Arguments.of(path + " " + caller, path, caller)));
  }

  // ---------------------------------------------------------------- total-sales-per-country

  /**
   * One row per billing country with a non-negative sales sum.
   *
   * <p>The report sums only COMPLETED invoices. The seed has none: rows appear only after another
   * test has completed an invoice, and the report is cached for 5 minutes. So an empty report is
   * valid here, and the rules are checked on every row there is.
   */
  @Test
  @DisplayName("GET /reports/total-sales-per-country returns 200 and one row per country")
  @Description("""
      1. Request GET /reports/total-sales-per-country with the admin token.
      2. Verify the response status is 200 and the content type is JSON.
      3. Verify every row (the list may be empty: only COMPLETED invoices count) has a non-blank
         billing_country and a total_sales that is not negative.
      4. Verify no country appears twice.
      """)
  void totalSalesPerCountryTest() {
    Response response = reports.totalSalesPerCountry(adminToken());

    assertThat(response.statusCode()).isEqualTo(200);
    assertThat(response.contentType()).contains("application/json");
    List<CountrySales> rows = List.of(response.as(CountrySales[].class));
    assertAll(
        () -> assertThat(rows).allSatisfy(row -> {
          assertThat(row.billingCountry()).isNotBlank();
          assertThat(row.totalSales()).isNotNegative();
        }),
        () -> assertThat(rows).extracting(CountrySales::billingCountry).doesNotHaveDuplicates());
  }

  // ---------------------------------------------------------------- top10-purchased-products

  /**
   * At most ten products, the most purchased first.
   */
  @Test
  @DisplayName("GET /reports/top10-purchased-products returns at most 10 products, best first")
  @Description("""
      1. Request GET /reports/top10-purchased-products with the admin token.
      2. Verify the response status is 200 and there are 1 to 10 rows.
      3. Verify every row has a non-blank name and a count above 0.
      4. Verify the rows are sorted by count, highest first, and no product appears twice.
      """)
  void top10PurchasedProductsTest() {
    Response response = reports.top10PurchasedProducts(adminToken());

    assertThat(response.statusCode()).isEqualTo(200);
    List<ProductPurchases> rows = List.of(response.as(ProductPurchases[].class));
    assertAll(
        () -> assertThat(rows).isNotEmpty().hasSizeLessThanOrEqualTo(10).allSatisfy(row -> {
          assertThat(row.name()).isNotBlank();
          assertThat(row.count()).isPositive();
        }),
        () -> assertThat(rows).isSortedAccordingTo(
            Comparator.comparing(ProductPurchases::count).reversed()),
        () -> assertThat(rows).extracting(ProductPurchases::name).doesNotHaveDuplicates());
  }

  // ---------------------------------------------------------------- top10-best-selling-categories

  /**
   * At most ten categories, the best earning first.
   */
  @Test
  @DisplayName("GET /reports/top10-best-selling-categories returns at most 10 categories, best first")
  @Description("""
      1. Request GET /reports/top10-best-selling-categories with the admin token.
      2. Verify the response status is 200 and there are 1 to 10 rows.
      3. Verify every row has a non-blank category_name and a total_earned that is not negative.
      4. Verify the rows are sorted by total_earned, highest first, and no category appears twice.
      """)
  void top10BestSellingCategoriesTest() {
    Response response = reports.top10BestSellingCategories(adminToken());

    assertThat(response.statusCode()).isEqualTo(200);
    List<CategoryEarnings> rows = List.of(response.as(CategoryEarnings[].class));
    assertAll(
        () -> assertThat(rows).isNotEmpty().hasSizeLessThanOrEqualTo(10).allSatisfy(row -> {
          assertThat(row.categoryName()).isNotBlank();
          assertThat(row.totalEarned()).isNotNegative();
        }),
        () -> assertThat(rows).isSortedAccordingTo(
            Comparator.comparing(CategoryEarnings::totalEarned).reversed()),
        () -> assertThat(rows).extracting(CategoryEarnings::categoryName).doesNotHaveDuplicates());
  }

  // ---------------------------------------------------------------- total-sales-of-years

  /**
   * Without a parameter the report covers the last year and the current one.
   */
  @Test
  @DisplayName("GET /reports/total-sales-of-years returns the last year and the current one")
  @Description("""
      1. Request GET /reports/total-sales-of-years with the admin token, no parameters.
      2. Verify the response status is 200.
      3. Verify there are 2 rows: the previous year and the current year, in this order.
      4. Verify no total is negative.
      """)
  void totalSalesOfYearsDefaultTest() {
    int currentYear = Year.now().getValue();

    Response response = reports.totalSalesOfYears(adminToken());

    assertThat(response.statusCode()).isEqualTo(200);
    List<YearSales> rows = List.of(response.as(YearSales[].class));
    assertAll(
        () -> assertThat(rows)
            .extracting(YearSales::year)
            .containsExactly(currentYear - 1, currentYear),
        () -> assertThat(rows).allSatisfy(row -> assertThat(row.total()).isNotNegative()));
  }

  /**
   * The {@code years} parameter says how many years before the current one are included; years
   * without sales are filled in with 0, so the years follow each other without gaps.
   *
   * @param years number of years before the current one
   */
  @ParameterizedTest(name = "years={0}")
  @ValueSource(ints = {0, 2, 5})
  @DisplayName("GET /reports/total-sales-of-years?years=N returns N+1 consecutive years up to now")
  @Description("""
      1. Request GET /reports/total-sales-of-years?years=N with the admin token (N is 0, 2 or 5).
      2. Verify the response status is 200.
      3. Verify there are N+1 rows.
      4. Verify the years ascend by 1 from (current year - N) to the current year.
      5. Verify no total is negative.
      """)
  void totalSalesOfYearsCoversRequestedYearsTest(int years) {
    int currentYear = Year.now().getValue();

    Response response = reports.totalSalesOfYears(years, adminToken());

    assertThat(response.statusCode()).isEqualTo(200);
    List<YearSales> rows = List.of(response.as(YearSales[].class));
    assertAll(
        () -> assertThat(rows).extracting(YearSales::year)
            .containsExactlyElementsOf(
                IntStream.rangeClosed(currentYear - years, currentYear).boxed().toList()),
        () -> assertThat(rows).allSatisfy(row -> assertThat(row.total()).isNotNegative()));
  }

  /**
   * A period that ends before it starts is empty.
   */
  @Test
  @DisplayName("GET /reports/total-sales-of-years?years=-1 returns an empty list")
  @Description("""
      1. Request GET /reports/total-sales-of-years?years=-1 with the admin token.
      2. Verify the response status is 200 and the list is empty.
      """)
  void totalSalesOfYearsWithNegativeYearsIsEmptyTest() {
    Response response = reports.totalSalesOfYears(-1, adminToken());

    assertThat(response.statusCode()).isEqualTo(200);
    assertThat(response.as(YearSales[].class)).isEmpty();
  }

  /**
   * Text instead of a number is a client error; the stand fails with a TypeError and answers 500.
   */
  @Test
  @KnownBug("BUG: GET /reports/total-sales-of-years?years=abc returns 500 (TypeError), expected 4xx")
  @DisplayName("GET /reports/total-sales-of-years?years=abc returns 422")
  @Description("""
      1. Request GET /reports/total-sales-of-years?years=abc with the admin token.
      2. Verify the response status is 422 (a client error, not a server error).
      """)
  void totalSalesOfYearsWithTextReturnsClientErrorTest() {
    Response response = reports.totalSalesOfYears("abc", adminToken());

    assertThat(response.statusCode()).isEqualTo(422);
  }

  // ---------------------------------------------------------------- average-sales-per-month

  /**
   * The monthly report always lists all twelve months of the current year.
   */
  @Test
  @DisplayName("GET /reports/average-sales-per-month returns the 12 months of the current year")
  @Description("""
      1. Request GET /reports/average-sales-per-month with the admin token, no parameters.
      2. Verify the response status is 200.
      3. Verify there are 12 rows with month 1 to 12 in order.
      4. Verify no average or amount is negative, and a month with no invoices has average 0.
      """)
  void averageSalesPerMonthDefaultTest() {
    Response response = reports.averageSalesPerMonth(adminToken());

    assertThat(response.statusCode()).isEqualTo(200);
    List<MonthSales> rows = List.of(response.as(MonthSales[].class));
    assertAll(
        () -> assertThat(rows).extracting(MonthSales::month).containsExactlyElementsOf(
            IntStream.rangeClosed(1, MONTHS).boxed().toList()),
        () -> assertThat(rows).allSatisfy(row -> {
          assertThat(row.amount()).isNotNegative();
          assertThat(row.average()).isNotNegative();
          if (row.amount() == 0) {
            assertThat(row.average()).isZero();
          }
        }));
  }

  /**
   * A year without invoices gives twelve empty months, not an error.
   */
  @Test
  @DisplayName("GET /reports/average-sales-per-month?year=1999 returns 12 empty months")
  @Description("""
      1. Request GET /reports/average-sales-per-month?year=1999 with the admin token.
      2. Verify the response status is 200 and there are 12 rows.
      3. Verify every row has average 0 and amount 0.
      """)
  void averageSalesPerMonthWithoutSalesTest() {
    Response response = reports.averageSalesPerMonth(YEAR_WITHOUT_SALES, adminToken());

    assertThat(response.statusCode()).isEqualTo(200);
    assertThat(response.as(MonthSales[].class)).hasSize(MONTHS).allSatisfy(row -> {
      assertThat(row.average()).isZero();
      assertThat(row.amount()).isZero();
    });
  }

  /**
   * The monthly averages and invoice counts of a year add up to the yearly total of the same
   * year. The previous year is used because its data no longer changes: test invoices are dated
   * today.
   */
  @Test
  @DisplayName("GET /reports/average-sales-per-month agrees with the yearly total of the same year")
  @Description("""
      1. Request GET /reports/total-sales-of-years and read the total of the previous year.
      2. Request GET /reports/average-sales-per-month?year=<previous year>.
      3. Verify both responses have status 200.
      4. Verify the sum over the months of (amount * average) equals that total within 0.05.
      """)
  void monthlyAveragesAddUpToYearlyTotalTest() {
    String token = adminToken();
    int lastYear = Year.now().getValue() - 1;

    Response yearly = reports.totalSalesOfYears(token);
    Response monthly = reports.averageSalesPerMonth(lastYear, token);

    assertAll(
        () -> assertThat(yearly.statusCode()).isEqualTo(200),
        () -> assertThat(monthly.statusCode()).isEqualTo(200));
    BigDecimal yearTotal = Stream.of(yearly.as(YearSales[].class))
        .filter(row -> row.year() == lastYear)
        .map(YearSales::total)
        .findFirst()
        .orElseThrow();
    BigDecimal monthsTotal = Stream.of(monthly.as(MonthSales[].class))
        .map(row -> row.average().multiply(BigDecimal.valueOf(row.amount())))
        .reduce(BigDecimal.ZERO, BigDecimal::add);
    assertThat(monthsTotal.doubleValue()).isCloseTo(yearTotal.doubleValue(), within(0.05));
  }

  // ---------------------------------------------------------------- average-sales-per-week

  /**
   * The weekly report always lists 52 weeks of the current year.
   */
  @Test
  @DisplayName("GET /reports/average-sales-per-week returns the 52 weeks of the current year")
  @Description("""
      1. Request GET /reports/average-sales-per-week with the admin token, no parameters.
      2. Verify the response status is 200.
      3. Verify there are 52 rows with week 1 to 52 in order.
      4. Verify no average or amount is negative, and a week with no invoices has average 0.
      """)
  void averageSalesPerWeekDefaultTest() {
    Response response = reports.averageSalesPerWeek(adminToken());

    assertThat(response.statusCode()).isEqualTo(200);
    List<WeekSales> rows = List.of(response.as(WeekSales[].class));
    assertAll(
        () -> assertThat(rows).extracting(WeekSales::week).containsExactlyElementsOf(
            IntStream.rangeClosed(1, WEEKS).boxed().toList()),
        () -> assertThat(rows).allSatisfy(row -> {
          assertThat(row.amount()).isNotNegative();
          assertThat(row.average()).isNotNegative();
          if (row.amount() == 0) {
            assertThat(row.average()).isZero();
          }
        }));
  }

  /**
   * A year without invoices gives 52 empty weeks, not an error.
   */
  @Test
  @DisplayName("GET /reports/average-sales-per-week?year=1999 returns 52 empty weeks")
  @Description("""
      1. Request GET /reports/average-sales-per-week?year=1999 with the admin token.
      2. Verify the response status is 200 and there are 52 rows.
      3. Verify every row has average 0 and amount 0.
      """)
  void averageSalesPerWeekWithoutSalesTest() {
    Response response = reports.averageSalesPerWeek(YEAR_WITHOUT_SALES, adminToken());

    assertThat(response.statusCode()).isEqualTo(200);
    assertThat(response.as(WeekSales[].class)).hasSize(WEEKS).allSatisfy(row -> {
      assertThat(row.average()).isZero();
      assertThat(row.amount()).isZero();
    });
  }

  // ---------------------------------------------------------------- customers-by-country

  /**
   * One row per country with the number of customers living there.
   */
  @Test
  @DisplayName("GET /reports/customers-by-country returns 200 and one row per country")
  @Description("""
      1. Request GET /reports/customers-by-country with the admin token.
      2. Verify the response status is 200.
      3. Verify every row has a non-blank country and an amount above 0.
      4. Verify no country appears twice.
      """)
  void customersByCountryTest() {
    Response response = reports.customersByCountry(adminToken());

    assertThat(response.statusCode()).isEqualTo(200);
    List<CountryCustomers> rows = List.of(response.as(CountryCustomers[].class));
    assertAll(
        () -> assertThat(rows).isNotEmpty().allSatisfy(row -> {
          assertThat(row.country()).isNotBlank();
          assertThat(row.amount()).isPositive();
        }),
        () -> assertThat(rows).extracting(CountryCustomers::country).doesNotHaveDuplicates());
  }
}
