package ui;

import api.client.RegisterUserClient;
import api.model.requests.UserRequest;
import api.model.responses.ProductResponse;
import com.redis.S;
import enums.PaymentMethod;
import helpers.UserRequestFactory;
import io.qameta.allure.Description;
import io.restassured.response.Response;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import ui.support.ApiOrders;
import ui.support.TestCustomer;

import static api.base.BaseApiTest.SPEC;
import static org.assertj.core.api.Assertions.assertThat;

public class ProductSearchTest extends BaseUITest {
  private String createdProductId;
  private String createdCustomerId;

  @DisplayName("")
  @Description
  @Test
  void searchProductTest() {

    TestCustomer customer = ApiOrders.registerCustomer();
    ProductResponse product = ApiOrders.createProduct();
    createdProductId = product.id();
  }
}
