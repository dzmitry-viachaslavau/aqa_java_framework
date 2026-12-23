package ui;

import api.client.RegisterUserClient;
import api.model.requests.UserRequest;
import api.model.responses.ProductResponse;
import enums.PaymentMethod;
import helpers.UserRequestFactory;
import io.restassured.response.Response;
import ui.support.ApiOrders;
import ui.support.TestCustomer;

import static api.base.BaseApiTest.SPEC;
import static org.assertj.core.api.Assertions.assertThat;

public class ProductSearchTest extends BaseUITest {
  private String createdProductId;

  void searchProductTest() {
    PaymentMethod paymentMethod = PaymentMethod.CASH_ON_DELIVERY;

    TestCustomer customer = ApiOrders.registerCustomer();
    ProductResponse product = ApiOrders.createProduct();
    createdProductId = product.id();
  }
}
