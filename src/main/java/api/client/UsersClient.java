package api.client;

import api.model.requests.ForgotPassword;
import api.model.requests.LoginRequest;
import io.qameta.allure.Param;
import io.qameta.allure.Step;
import io.qameta.allure.model.Parameter.Mode;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;

import static io.restassured.RestAssured.given;

/**
 * HTTP client for the Toolshop {@code /users} endpoints. Returns raw responses; assertions
 * belong to the tests.
 */
public class UsersClient {

  private final RequestSpecification spec;

  /**
   * @param spec shared request specification (base URI, JSON headers, filters)
   */
  public UsersClient(RequestSpecification spec) {
    this.spec = spec;
  }

  /**
   * Logs a user in.
   *
   * @param loginRequest credentials, serialized to the JSON body
   * @return the raw response of {@code POST /users/login}: 200 with the access token, or 401 for
   *         wrong credentials
   */
  @Step("Log in")
  public Response login(@Param(mode = Mode.HIDDEN) LoginRequest loginRequest) {
    return given()
        .spec(spec)
        .body(loginRequest)
        .when()
        .post("/users/login");
  }

  /**
   * Deletes a user. Only an admin may do it: the user itself gets 403.
   *
   * @param id         id of the user to delete
   * @param adminToken access token of an admin account
   * @return the raw response of {@code DELETE /users/{id}}: 204 on success, 403 for a non-admin
   */
  @Step("Delete the user '{id}'")
  public Response delete(String id, @Param(mode = Mode.MASKED) String adminToken) {
    return given()
        .spec(spec)
        .auth().oauth2(adminToken)
        .when()
        .delete("/users/{id}", id);
  }

  @Step("Get the user '{id}'")
  public Response get(String id, @Param(mode = Mode.MASKED) String adminToken) {
    return given()
        .spec(spec)
        .auth().oauth2(adminToken)
        .with()
        .get("/users/{id}", id);
  }

  @Step("Get the users of page {pageNumber}")
  public Response getAllUsers(int pageNumber, @Param(mode = Mode.MASKED) String adminToken) {
    return given()
        .spec(spec)
        .auth().oauth2(adminToken)
        .when()
        .get("/users?page={pageNUmber}", pageNumber);
  }

  @Step("Request a password reset")
  public Response forgotPassword(ForgotPassword forgotPassword) {
    return given()
        .spec(spec)
        .body(forgotPassword)
        .when()
        .post("users/forgot-password");
  }

  @Step("Get the current user")
  public Response me(@Param(mode = Mode.MASKED) String token) {
    return given()
        .spec(spec)
        .auth().oauth2(token)
        .when()
        .get("/users/me");
  }
}
