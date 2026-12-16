package api.invoices;

import api.client.InvoicesClient;
import api.model.requests.InvoiceRequest;
import api.model.responses.InvoicePage;
import api.model.responses.InvoiceResponse;
import api.model.responses.PdfStatusResponse;
import helpers.InvoiceRequestFactory;
import io.qameta.allure.Description;
import io.restassured.response.Response;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.stream.Stream;
import tags.KnownBug;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.junit.jupiter.api.Assertions.assertAll;

/**
 * Tests of the read endpoints of {@code /invoices}: the list, one invoice, the search (also with
 * the HTTP {@code QUERY} method) and the PDF of an invoice. All of them need a token.
 *
 * <p>The tests create their own invoices for the shared buyers ({@link InvoiceFixtures}); an invoice
 * cannot be deleted, so each one stays on the stand. The PDF endpoints are checked on an invoice
 * of the seeded customer, which has its PDF since the seed; only one test waits for the PDF of a
 * new invoice. The tests look for their invoice by id or by a unique street, never by count.
 *
 * <p>Known stand defect: the PDF and its status can be read by any logged-in user, not only by the
 * buyer. The tests that expect the correct behaviour are {@link Disabled} with the bug named;
 * enable them when the stand is fixed.
 */
public class InvoicesReadTest extends BaseInvoicesTest {

  private static final String JSON = "application/json";
  private static final String NOT_FOUND = "Requested item not found";

  // ---------------------------------------------------------------- GET /invoices

  /**
   * A buyer sees the own invoices only.
   */
  @Test
  @DisplayName("GET /invoices returns only the invoices of the logged-in buyer")
  @Description("""
      1. Create one invoice for the buyer and one for a second user.
      2. Request GET /invoices with the token of the buyer.
      3. Verify the response status is 200.
      4. Verify the buyer's invoice is on the page and the other user's one is not.
      5. Verify every invoice of the page belongs to the buyer.
      """)
  void getInvoicesListsOnlyOwnInvoicesTest() {
    InvoiceResponse own = createBuyerInvoice();
    InvoiceResponse foreign = createInvoice(validRequest(cartWithProduct(1)),
        tokenOf(fixtures().other()));

    Response response = invoices.getInvoices(Map.of(), tokenOf(fixtures().buyer()));

    assertThat(response.statusCode()).as("get the buyer's invoices").isEqualTo(200);
    InvoicePage page = response.as(InvoicePage.class);
    assertAll(
        () -> assertThat(page.data()).as("invoice ids on the page").extracting(InvoiceResponse::id)
            .contains(own.id()).doesNotContain(foreign.id()),
        () -> assertThat(page.data()).as("invoices on the page").allSatisfy(invoice ->
            assertThat(invoice.userId()).as("buyer of the invoice")
                .isEqualTo(fixtures().buyer().id())));
  }

  /**
   * The page carries the paging data, and an invoice has the data of the list.
   */
  @Test
  @DisplayName("GET /invoices returns pages of 15 invoices with their lines and payment method")
  @Description("""
      1. Create an invoice for the buyer.
      2. Request GET /invoices with the token of the buyer.
      3. Verify the response status is 200, current_page is 1, per_page is 15 and last_page matches
         the total.
      4. Verify the new invoice is on the page with a number, a status, totals, the billing address,
         one line and the payment method (without the payment details).
      5. Request the page after the last one and verify it is empty.
      """)
  void getInvoicesReturnsPagesTest() {
    InvoiceResponse created = createBuyerInvoice();
    String token = tokenOf(fixtures().buyer());

    Response response = invoices.getInvoices(Map.of(), token);

    assertThat(response.statusCode()).as("get the invoices").isEqualTo(200);
    InvoicePage page = response.as(InvoicePage.class);
    assertAll(
        () -> assertThat(page.currentPage()).as("current page").isEqualTo(1),
        () -> assertThat(page.perPage()).as("invoices per page").isEqualTo(15),
        () -> assertThat(page.lastPage()).as("last page")
            .isEqualTo((int) Math.ceil(page.total() / 15.0)),
        () -> assertThat(page.data()).as("the created invoice on the page")
            .filteredOn(invoice -> invoice.id().equals(created.id()))
            .singleElement().satisfies(invoice -> {
              assertThat(invoice.invoiceNumber()).as("invoice number")
                  .isEqualTo(created.invoiceNumber());
              assertThat(invoice.status()).as("invoice status").isEqualTo("AWAITING_FULFILLMENT");
              assertThat(invoice.total()).as("invoice total").isEqualTo(40.0);
              assertThat(invoice.billingStreet()).as("billing street")
                  .isEqualTo(created.billingStreet());
              assertThat(invoice.invoicelines()).as("invoice lines").hasSize(1);
              assertThat(invoice.payment().paymentMethod()).as("payment method")
                  .isEqualTo("cash-on-delivery");
              assertThat(invoice.payment().paymentDetails()).as("payment details in the list")
                  .isNull();
            }));
    Response beyond = invoices.getInvoices(Map.of("page", page.lastPage() + 1), token);
    assertThat(beyond.statusCode()).as("get the page after the last one").isEqualTo(200);
    assertThat(beyond.as(InvoicePage.class).data()).as("invoices after the last page")
        .isEmpty();
  }

  /**
   * An admin sees the invoices of every buyer and of guests.
   */
  @Test
  @DisplayName("GET /invoices returns the invoices of all buyers and of guests to an admin")
  @Description("""
      1. Create an invoice for the buyer, one for a second user and one as a guest.
      2. Request GET /invoices with the admin token.
      3. Verify the response status is 200.
      4. Verify all three invoices are on the first page (newest first), the guest one without a
         user.
      """)
  void adminSeesInvoicesOfAllBuyersTest() {
    InvoiceResponse buyers = createBuyerInvoice();
    InvoiceResponse others = createInvoice(validRequest(cartWithProduct(1)),
        tokenOf(fixtures().other()));
    InvoiceResponse guest = createGuestInvoice();

    Response response = invoices.getInvoices(Map.of(), adminToken());

    assertThat(response.statusCode()).as("get the invoices as an admin").isEqualTo(200);
    InvoicePage page = response.as(InvoicePage.class);
    assertAll(
        () -> assertThat(page.data()).as("invoice ids on the page").extracting(InvoiceResponse::id)
            .contains(buyers.id(), others.id(), guest.id()),
        () -> assertThat(page.data()).as("the guest invoice on the page")
            .filteredOn(invoice -> invoice.id().equals(guest.id()))
            .singleElement().satisfies(invoice -> assertThat(invoice.userId())
                .as("user of the guest invoice").isNull()));
  }

  /**
   * The list is not public.
   */
  @Test
  @DisplayName("GET /invoices returns 401 without a token")
  @Description("""
      1. Request GET /invoices without a token.
      2. Verify the response status is 401 and the message is "Unauthorized".
      """)
  void getInvoicesWithoutTokenReturns401Test() {
    Response response = invoices.getInvoices(Map.of(), null);

    assertThat(response.statusCode()).as("get the invoices without a token").isEqualTo(401);
    assertThat(response.jsonPath().getString("message")).as("error message")
        .isEqualTo("Unauthorized");
  }

  // ---------------------------------------------------------------- GET /invoices/{id}

  /**
   * The buyer reads the invoice with its lines and the payment with its details.
   */
  @Test
  @DisplayName("GET /invoices/{id} returns 200 and the invoice with lines and payment to its buyer")
  @Description("""
      1. Create an invoice of two regular items (price 20 each) for the buyer.
      2. Request GET /invoices/{id} with the token of the buyer.
      3. Verify the response status is 200.
      4. Verify id, number, buyer, status AWAITING_FULFILLMENT, subtotal and total 40 and the billing
         address equal what was sent.
      5. Verify the single line: the product, quantity 2 and unit price 20.
      6. Verify the payment is cash-on-delivery with empty details.
      """)
  void getInvoiceReturnsInvoiceToBuyerTest() {
    InvoiceRequest request = validRequest(cartWithProduct(2));
    InvoiceResponse created = createInvoice(request, tokenOf(fixtures().buyer()));

    Response response = invoices.getInvoice(created.id(), tokenOf(fixtures().buyer()));

    assertThat(response.statusCode()).as("get the invoice").isEqualTo(200);
    InvoiceResponse invoice = response.as(InvoiceResponse.class);
    assertAll(
        () -> assertThat(invoice.id()).as("invoice id").isEqualTo(created.id()),
        () -> assertThat(invoice.invoiceNumber())
            .as("invoice number")
            .isEqualTo(created.invoiceNumber()),
        () -> assertThat(invoice.userId())
            .as("buyer of the invoice")
            .isEqualTo(fixtures().buyer().id()),
        () -> assertThat(invoice.status()).as("invoice status").isEqualTo("AWAITING_FULFILLMENT"),
        () -> assertThat(invoice.subtotal()).as("invoice subtotal").isEqualTo(40.0),
        () -> assertThat(invoice.total()).as("invoice total").isEqualTo(40.0),
        () -> assertThat(invoice.billingStreet())
            .as("billing street")
            .isEqualTo(request.billingStreet()),
        () -> assertThat(invoice.billingCity())
            .as("billing city")
            .isEqualTo(request.billingCity()),
        () -> assertThat(invoice.billingState())
            .as("billing state")
            .isEqualTo(request.billingState()),
        () -> assertThat(invoice.billingCountry()).as("billing country")
            .isEqualTo(request.billingCountry()),
        () -> assertThat(invoice.billingPostalCode()).as("billing postal code")
            .isEqualTo(request.billingPostalCode()),
        () -> assertThat(invoice.invoicelines())
            .as("invoice lines")
            .singleElement()
            .satisfies(line -> {
              assertThat(line.productId())
                  .as("product of the line")
                  .isEqualTo(fixtures().product().id());
              assertThat(line.quantity()).as("quantity of the line").isEqualTo(2);
              assertThat(line.unitPrice()).as("unit price of the line")
                  .isEqualTo(InvoiceFixtures.PRODUCT_PRICE);
            }),
        () -> assertThat(invoice.payment().paymentMethod()).as("payment method")
            .isEqualTo("cash-on-delivery"),
        () -> assertThat(invoice.payment().paymentDetails())
            .as("payment details")
            .isEqualTo(List.of()));
  }

  /**
   * An admin reads the invoice of any buyer, a guest's one included.
   */
  @Test
  @DisplayName("GET /invoices/{id} returns 200 and the invoice of any buyer to an admin")
  @Description("""
      1. Create an invoice for the buyer and one as a guest.
      2. Request both with GET /invoices/{id} and the admin token.
      3. Verify both responses have status 200.
      4. Verify the buyer's invoice belongs to the buyer and the guest's has no user.
      """)
  void adminReadsInvoiceOfAnyBuyerTest() {
    InvoiceResponse buyers = createBuyerInvoice();
    InvoiceResponse guest = createGuestInvoice();
    String adminToken = adminToken();

    Response buyersResponse = invoices.getInvoice(buyers.id(), adminToken);
    Response guestResponse = invoices.getInvoice(guest.id(), adminToken);

    assertThat(buyersResponse.statusCode()).as("get the buyer's invoice as an admin")
        .isEqualTo(200);
    assertThat(buyersResponse.as(InvoiceResponse.class).userId())
        .as("user of the buyer's invoice").isEqualTo(fixtures().buyer().id());
    assertThat(guestResponse.statusCode()).as("get the guest invoice as an admin")
        .isEqualTo(200);
    assertThat(guestResponse.as(InvoiceResponse.class).userId())
        .as("user of the guest invoice").isNull();
  }

  /**
   * An invoice belongs to its buyer; another user does not even learn that it exists.
   */
  @Test
  @DisplayName("GET /invoices/{id} returns 404 for an invoice of another user")
  @Description("""
      1. Create an invoice for the buyer.
      2. Request GET /invoices/{id} with the token of a second user.
      3. Verify the response status is 404 and the message is "Requested item not found".
      """)
  void getInvoiceOfAnotherUserReturns404Test() {
    InvoiceResponse created = createBuyerInvoice();

    Response response = invoices.getInvoice(created.id(), tokenOf(fixtures().other()));

    assertThat(response.statusCode()).as("get the invoice of another user").isEqualTo(404);
    assertThat(response.jsonPath().getString("message")).as("error message")
        .isEqualTo(NOT_FOUND);
  }

  /**
   * An id that no invoice has is answered with 404 and a message.
   */
  @Test
  @DisplayName("GET /invoices/{id} returns 404 for an unknown id")
  @Description("""
      1. Request GET /invoices/<id that does not exist> with the admin token.
      2. Verify the response status is 404 and the message is "Requested item not found".
      """)
  void getUnknownInvoiceReturns404Test() {
    Response response = invoices.getInvoice("no-such-invoice", adminToken());

    assertThat(response.statusCode()).as("get an unknown invoice").isEqualTo(404);
    assertThat(response.jsonPath().getString("message")).as("error message")
        .isEqualTo(NOT_FOUND);
  }

  /**
   * One invoice is not public either.
   */
  @Test
  @DisplayName("GET /invoices/{id} returns 401 without a token")
  @Description("""
      1. Create an invoice for the buyer.
      2. Request GET /invoices/{id} without a token.
      3. Verify the response status is 401 and the message is "Unauthorized".
      """)
  void getInvoiceWithoutTokenReturns401Test() {
    InvoiceResponse created = createBuyerInvoice();

    Response response = invoices.getInvoice(created.id(), null);

    assertThat(response.statusCode()).as("get the invoice without a token").isEqualTo(401);
    assertThat(response.jsonPath().getString("message")).as("error message")
        .isEqualTo("Unauthorized");
  }

  // ---------------------------------------------------------------- search

  /**
   * The search finds an invoice by a word of its street and by its number.
   */
  @Test
  @DisplayName("GET /invoices/search returns the invoice that matches the street or the number")
  @Description("""
      1. Create an invoice for the buyer, its street holds a unique word.
      2. Request GET /invoices/search?q=<unique word> with the token of the buyer.
      3. Verify the response status is 200 and exactly the new invoice is found.
      4. Request the search with the invoice number and verify the same invoice is found.
      """)
  void searchFindsInvoiceByStreetAndNumberTest() {
    InvoiceResponse created = createBuyerInvoice();
    String token = tokenOf(fixtures().buyer());

    Response byStreet = invoices.search(Map.of("q", uniqueWordOf(created)), token);
    Response byNumber = invoices.search(Map.of("q", created.invoiceNumber()), token);

    assertAll(
        () -> assertThat(byStreet.statusCode()).as("search by street").isEqualTo(200),
        () -> assertThat(idsOf(byStreet))
            .as("invoice ids found by street")
            .containsExactly(created.id()),
        () -> assertThat(byNumber.statusCode()).as("search by number").isEqualTo(200),
        () -> assertThat(idsOf(byNumber))
            .as("invoice ids found by number")
            .containsExactly(created.id()));
  }

  /**
   * The search never leaks the invoices of other users, but an admin sees all.
   */
  @Test
  @DisplayName("GET /invoices/search finds an invoice for its buyer and an admin but not for another user")
  @Description("""
      1. Create an invoice for the buyer, its street holds a unique word.
      2. Search for the word with the token of a second user and verify nothing is found.
      3. Search for the word with the admin token and verify the invoice is found.
      """)
  void searchHidesInvoicesOfOtherUsersTest() {
    InvoiceResponse created = createBuyerInvoice();
    String word = uniqueWordOf(created);

    Response other = invoices.search(Map.of("q", word), tokenOf(fixtures().other()));
    Response admin = invoices.search(Map.of("q", word), adminToken());

    assertAll(
        () -> assertThat(other.statusCode()).as("search as another user").isEqualTo(200),
        () -> assertThat(idsOf(other)).as("invoice ids found by another user").isEmpty(),
        () -> assertThat(admin.statusCode()).as("search as an admin").isEqualTo(200),
        () -> assertThat(idsOf(admin))
            .as("invoice ids found by an admin")
            .containsExactly(created.id()));
  }

  /**
   * A text that no invoice contains gives an empty page, not an error.
   */
  @Test
  @DisplayName("GET /invoices/search returns an empty page when nothing matches")
  @Description("""
      1. Request GET /invoices/search?q=zzzzzzzzzz with the token of the buyer.
      2. Verify the response status is 200, the page is empty and total is 0.
      """)
  void searchWithoutMatchReturnsEmptyPageTest() {
    Response response = invoices.search(Map.of("q", "zzzzzzzzzz"), tokenOf(fixtures().buyer()));

    assertThat(response.statusCode()).as("search with no match").isEqualTo(200);
    InvoicePage page = response.as(InvoicePage.class);
    assertAll(
        () -> assertThat(page.data()).as("invoices found").isEmpty(),
        () -> assertThat(page.total()).as("total of invoices found").isZero());
  }

  /**
   * {@code QUERY} search with the text in the body finds what {@code GET} search finds.
   */
  @Test
  @DisplayName("QUERY /invoices/search returns the same result as GET /invoices/search")
  @Description("""
      1. Create an invoice for the buyer, its street holds a unique word.
      2. Request QUERY /invoices/search with the JSON body {"q": "<unique word>"} and the buyer's
         token.
      3. Verify the response status is 200 and exactly the new invoice is found.
      4. Verify the response header Accept-Query is application/json.
      """)
  void querySearchMatchesGetTest() {
    InvoiceResponse created = createBuyerInvoice();

    Response response = invoices.querySearch(Map.of("q", uniqueWordOf(created)),
        tokenOf(fixtures().buyer()));

    assertThat(response.statusCode()).as("QUERY search").isEqualTo(200);
    assertAll(
        () -> assertThat(idsOf(response)).as("invoice ids found").containsExactly(created.id()),
        () -> assertThat(response.header("Accept-Query"))
            .as("Accept-Query header")
            .isEqualTo(JSON));
  }

  /**
   * {@code QUERY} bodies must be JSON; the API refuses any other content type.
   */
  @Test
  @DisplayName("QUERY /invoices/search returns 415 for a body that is not JSON")
  @Description("""
      1. Request QUERY /invoices/search with Content-Type text/plain and the buyer's token.
      2. Verify the response status is 415.
      3. Verify the error message says the content type must be application/json.
      """)
  void querySearchRejectsNonJsonBodyTest() {
    Response response = invoices.querySearch("q=x", "text/plain", tokenOf(fixtures().buyer()));

    assertThat(response.statusCode()).as("QUERY search with a non-JSON body").isEqualTo(415);
    assertThat(response.jsonPath().getString("message")).as("error message").contains(JSON);
  }

  /**
   * Both search endpoints need a token.
   *
   * @param caseName which endpoint is requested, shown in the test name
   * @param search   sends the request without a token
   */
  @ParameterizedTest(name = "{0}")
  @MethodSource("searchesWithoutToken")
  @DisplayName("Invoice search returns 401 without a token")
  @Description("""
      1. Send the search request of the case under test without a token.
      2. Verify the response status is 401 and the message is "Unauthorized".
      """)
  void searchWithoutTokenReturns401Test(String caseName, Function<InvoicesClient, Response> search) {
    Response response = search.apply(invoices);

    assertThat(response.statusCode()).as("%s without a token", caseName).isEqualTo(401);
    assertThat(response.jsonPath().getString("message")).as("error message")
        .isEqualTo("Unauthorized");
  }

  static Stream<Arguments> searchesWithoutToken() {
    return Stream.of(
        Arguments.of("GET /invoices/search",
            (Function<InvoicesClient, Response>)
                client -> client.search(Map.of("q", "x"), null)),
        Arguments.of("QUERY /invoices/search",
            (Function<InvoicesClient, Response>)
                client -> client.querySearch(Map.of("q", "x"), null)));
  }

  // ---------------------------------------------------------------- PDF

  /**
   * An invoice of the seed has its PDF ready: the status says COMPLETED.
   */
  @Test
  @DisplayName("GET /invoices/{number}/download-pdf-status returns 200 COMPLETED for a finished PDF")
  @Description("""
      1. Take the number of an invoice of the seeded customer.
      2. Wait until the stand has generated its PDF (the cron of the stand makes the PDFs of the
         seed after the start, so the first tests of a run may come before it).
      3. Request GET /invoices/{number}/download-pdf-status with the customer's token.
      4. Verify the response status is 200 and the status is COMPLETED.
      """)
  void pdfStatusOfSeededInvoiceIsCompletedTest() {
    String number = seededInvoiceNumber();
    String token = customerToken();
    awaitPdfCompleted(number, token);

    Response response = invoices.pdfStatus(number, token);

    assertThat(response.statusCode()).as("get the PDF status").isEqualTo(200);
    assertThat(response.as(PdfStatusResponse.class).status()).as("PDF status")
        .isEqualTo("COMPLETED");
  }

  /**
   * The PDF comes as an attachment named after the invoice number.
   */
  @Test
  @DisplayName("GET /invoices/{number}/download-pdf returns 200 and the PDF file")
  @Description("""
      1. Take the number of an invoice of the seeded customer.
      2. Wait until the stand has generated its PDF (status COMPLETED).
      3. Request GET /invoices/{number}/download-pdf with the customer's token.
      4. Verify the response status is 200 and the content type is application/pdf.
      5. Verify the Content-Disposition is an attachment named <number>.pdf.
      6. Verify the body is not empty and starts with "%PDF-".
      """)
  void downloadPdfReturnsPdfFileTest() {
    String number = seededInvoiceNumber();
    String token = customerToken();
    awaitPdfCompleted(number, token);

    Response response = invoices.downloadPdf(number, token);

    assertThat(response.statusCode()).as("download the PDF").isEqualTo(200);
    assertAll(
        () -> assertThat(response.contentType()).as("content type").startsWith("application/pdf"),
        () -> assertThat(response.header("Content-Disposition")).as("Content-Disposition header")
            .contains("attachment").contains(number + ".pdf"),
        () -> assertThat(response.asByteArray()).as("PDF body").isNotEmpty(),
        () -> assertThat(new String(response.asByteArray(), 0, 5, StandardCharsets.US_ASCII))
            .as("start of the PDF body")
            .isEqualTo("%PDF-"));
  }

  /**
   * A number without a PDF: the status says NOT_INITIATED (400), the download is a 404.
   */
  @Test
  @DisplayName("Invoice PDF endpoints answer 400 and 404 for a number that has no PDF")
  @Description("""
      1. Request GET /invoices/<number that does not exist>/download-pdf-status with the buyer's
         token.
      2. Verify the response status is 400 and the status is NOT_INITIATED.
      3. Request GET /invoices/<same number>/download-pdf.
      4. Verify the response status is 404 and the message is "Document not created. Try again
         later.".
      """)
  void pdfOfUnknownNumberIsNotAvailableTest() {
    String token = tokenOf(fixtures().buyer());

    Response status = invoices.pdfStatus("INV-NO-SUCH-NUMBER", token);
    Response download = invoices.downloadPdf("INV-NO-SUCH-NUMBER", token);

    assertThat(status.statusCode()).as("get the PDF status of an unknown number")
        .isEqualTo(400);
    assertThat(status.as(PdfStatusResponse.class).status()).as("PDF status")
        .isEqualTo("NOT_INITIATED");
    assertThat(download.statusCode()).as("download the PDF of an unknown number")
        .isEqualTo(404);
    assertThat(download.jsonPath().getString("message")).as("error message")
        .isEqualTo("Document not created. Try again later.");
  }

  /**
   * The PDF endpoints take the invoice number; the id of an invoice does not work.
   */
  @Test
  @DisplayName("GET /invoices/{id}/download-pdf returns 404 when the invoice id is given instead of the number")
  @Description("""
      1. Create an invoice for the buyer.
      2. Request GET /invoices/{id}/download-pdf with the invoice ID and the buyer's token.
      3. Verify the response status is 404.
      """)
  void downloadPdfByIdReturns404Test() {
    InvoiceResponse created = createBuyerInvoice();

    Response response = invoices.downloadPdf(created.id(), tokenOf(fixtures().buyer()));

    assertThat(response.statusCode()).as("download the PDF by the invoice id").isEqualTo(404);
  }

  /**
   * Both PDF endpoints need a token.
   *
   * @param caseName which endpoint is requested, shown in the test name
   * @param request  sends the request without a token for an invoice number
   */
  @ParameterizedTest(name = "{0}")
  @MethodSource("pdfRequestsWithoutToken")
  @DisplayName("Invoice PDF endpoints return 401 without a token")
  @Description("""
      1. Request the PDF or its status of the seeded customer's invoice without a token (the case
         under test).
      2. Verify the response status is 401 and the message is "Unauthorized".
      """)
  void pdfWithoutTokenReturns401Test(
      String caseName, BiFunction<InvoicesClient, String, Response> request) {
    Response response = request.apply(invoices, seededInvoiceNumber());

    assertThat(response.statusCode()).as("%s without a token", caseName).isEqualTo(401);
    assertThat(response.jsonPath().getString("message")).as("error message")
        .isEqualTo("Unauthorized");
  }

  static Stream<Arguments> pdfRequestsWithoutToken() {
    return Stream.of(
        Arguments.of("download-pdf",
            (BiFunction<InvoicesClient, String, Response>)
                (client, number) -> client.downloadPdf(number, null)),
        Arguments.of("download-pdf-status",
            (BiFunction<InvoicesClient, String, Response>)
                (client, number) -> client.pdfStatus(number, null)));
  }

  /**
   * The PDF of a new invoice is made in the background (a scheduled job runs every minute); the
   * status goes from NOT_INITIATED to COMPLETED within about a minute.
   */
  @Test
  @DisplayName("A new invoice gets its PDF: status COMPLETED, then the file can be downloaded")
  @Description("""
      1. Create an invoice for the buyer.
      2. Poll GET /invoices/{number}/download-pdf-status with the buyer's token every 5 seconds, for
         up to 150 seconds, until the status is COMPLETED.
      3. Request GET /invoices/{number}/download-pdf with the buyer's token.
      4. Verify the response status is 200, the content type is application/pdf and the body starts
         with "%PDF-".
      """)
  void newInvoiceGetsItsPdfTest() {
    InvoiceResponse created = createBuyerInvoice();
    String token = tokenOf(fixtures().buyer());

    awaitPdfCompleted(created.invoiceNumber(), token);

    Response response = invoices.downloadPdf(created.invoiceNumber(), token);
    assertThat(response.statusCode()).as("download the PDF of the new invoice").isEqualTo(200);
    assertAll(
        () -> assertThat(response.contentType()).as("content type").startsWith("application/pdf"),
        () -> assertThat(new String(response.asByteArray(), 0, 5, StandardCharsets.US_ASCII))
            .as("start of the PDF body")
            .isEqualTo("%PDF-"));
  }

  /**
   * The PDF of an invoice belongs to its buyer; another user must not get it. The stand serves it.
   */
  @Test
  @KnownBug("BUG: the PDF and its status of an invoice can be read by any logged-in user (expected 403 or 404)")
  @DisplayName("Invoice PDF endpoints refuse a user who is not the buyer")
  @Description("""
      1. Take the number of an invoice of the seeded customer.
      2. Request its PDF and its status with the token of the fixtures' buyer, who is not the
         customer.
      3. Verify both responses are client errors (4xx).
      """)
  void pdfOfAnotherUserIsRefusedTest() {
    String number = seededInvoiceNumber();
    String strangerToken = tokenOf(fixtures().buyer());

    Response download = invoices.downloadPdf(number, strangerToken);
    Response status = invoices.pdfStatus(number, strangerToken);

    assertAll(
        () -> assertThat(download.statusCode()).as("download the PDF of another user's invoice")
            .isBetween(400, 499),
        () -> assertThat(status.statusCode()).as("get the PDF status of another user's invoice")
            .isBetween(400, 499));
  }

  // ---------------------------------------------------------------- helpers

  /** A guest invoice, made without a token. */
  private InvoiceResponse createGuestInvoice() {
    Response response = invoices.createGuest(
        InvoiceRequestFactory.validGuest(cartWithProduct(1), fixtures().address()));
    assertThat(response.statusCode()).as("precondition: create a guest invoice").isEqualTo(201);
    return response.as(InvoiceResponse.class);
  }

  /** Number of an invoice of the seeded customer: read, never changed. */
  private String seededInvoiceNumber() {
    Response response = invoices.getInvoices(Map.of(), customerToken());
    assertThat(response.statusCode()).as("the seeded customer's invoices").isEqualTo(200);
    List<InvoiceResponse> data = response.as(InvoicePage.class).data();
    assertThat(data).as("the seeded customer has invoices").isNotEmpty();
    return data.get(data.size() - 1).invoiceNumber();
  }

  /** The unique word in the street of an invoice: the middle word of "AQA &lt;word&gt; street". */
  private static String uniqueWordOf(InvoiceResponse invoice) {
    return invoice.billingStreet().split(" ")[1];
  }

  private static List<String> idsOf(Response response) {
    return response.as(InvoicePage.class).data().stream().map(InvoiceResponse::id).toList();
  }

  /**
   * Waits until the PDF of an invoice is generated: the cron of the stand makes PDFs in the
   * background, for the invoices of the seed as well as for new ones.
   *
   * @param number invoice number
   * @param token  token of a user who may see the invoice
   */
  private void awaitPdfCompleted(String number, String token) {
    await().atMost(Duration.ofSeconds(150)).pollInterval(Duration.ofSeconds(5))
        .untilAsserted(() -> assertThat(
            invoices.pdfStatus(number, token).jsonPath().getString("status"))
            .as("PDF status of invoice %s", number)
            .isEqualTo("COMPLETED"));
  }
}
