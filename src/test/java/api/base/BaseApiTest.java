package api.base;

import api.users.RegisterUserTest;
import config.Config;
import helpers.UserRequestFactory;
import io.qameta.allure.restassured.AllureRestAssured;
import io.restassured.builder.RequestSpecBuilder;
import io.restassured.filter.log.LogDetail;
import io.restassured.filter.log.RequestLoggingFilter;
import io.restassured.filter.log.ResponseLoggingFilter;
import io.restassured.http.ContentType;
import io.restassured.specification.RequestSpecification;
import metrics.ApiLatencyFilter;
import org.junit.jupiter.api.Tag;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import tags.Regression;

/**
 * Base class for API tests: holds the request specification shared by all of them.
 *
 * <p>The specification sets the API base URL, JSON content negotiation, filters that print every
 * request and response to the console, and the Allure filters that attach them to the report
 * (as HTML and as {@code .txt}). The last filter, {@link ApiLatencyFilter}, sends the response
 * time of every request to InfluxDB for the "API latency" dashboard.
 * It has no mutable state (no token, no user), so tests can safely run in parallel; anything
 * per-test, such as an auth token, is added in the test or in the client call.
 *
 * <p>The {@code api} tag is inherited by every subclass, so CI selects all API tests with
 * {@code -Dgroups=api}.
 */
@Tag("api")
@Regression
public abstract class BaseApiTest {

  public static final Logger LOG = LoggerFactory.getLogger(RegisterUserTest.class);

  /** Shared request specification; apply it with {@code given().spec(SPEC)}. */
  public static final RequestSpecification SPEC = new RequestSpecBuilder()
      .setBaseUri(Config.apiUrl())
      .setContentType(ContentType.JSON)
      .setAccept(ContentType.JSON)
      .addFilter(new RequestLoggingFilter(LogDetail.ALL))
      .addFilter(new ResponseLoggingFilter(LogDetail.ALL))
      .addFilter(new AllureRestAssured())
      .addFilter(new AllureResponseTxtFilter())
      .addFilter(new ApiLatencyFilter())
      .build();
}
