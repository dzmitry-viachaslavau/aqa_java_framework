package ui.support;

import api.base.AuthTokens;
import api.client.UsersClient;
import api.model.responses.UserResponse;
import helpers.RegisterFactory;
import io.qameta.allure.Description;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import pages.AccountPage;
import pages.LoginPage;
import pages.model.RegistrationForm;
import ui.BaseUITest;

import static api.base.BaseApiTest.SPEC;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertAll;

class RegisterTest extends BaseUITest {

  private static final Logger LOG = LoggerFactory.getLogger(RegisterTest.class);

  private final UsersClient users = new UsersClient(SPEC);

  private RegistrationForm user;

  @AfterEach
  void deleteRegisteredUser() {
    if (user == null) {
      return;
    }
    try {
      String token = AuthTokens.of(user.email(), user.password());
      String id = users.me(token).as(UserResponse.class).id();
      int status = users.delete(id, AuthTokens.admin()).statusCode();
      if (status != 204) {
        LOG.warn("Cleanup: DELETE /users/{} returned {}", id, status);
      }
    } catch (RuntimeException | AssertionError e) {
      LOG.warn("Cleanup: could not delete the user {}", user.email(), e);
    }
  }

  @Test
  @DisplayName("[UI]. Toolshop. Registration: a new customer registers, logs in and logs out")
  @Description("""
      1. Open the Login page and go to the registration form.
      2. Fill in the form with a new customer and submit it.
      3. Verify the customer is redirected to the Login page.
      4. Log in with the email and password of the new customer.
      5. Verify the 'My account' page is opened and the header shows the customer's name.
      6. Log out via the user menu.
      7. Verify the Login page is opened and the header shows 'Sign in' again.
      """)
  void newCustomerCanRegisterLoginAndLogoutTest() {
    user = RegisterFactory.validRegistrationForm();

    new LoginPage()
        .open()
        .proceedToRegister()
        .register(user);

    LoginPage loginPage = new LoginPage();
    assertThat(loginPage.getCurrentUrl())
        .as("URL after registration")
        .endsWith("/auth/login");

    AccountPage accountPage = loginPage.loginAs(user.email(), user.password());
    assertAll(
        () -> assertThat(accountPage.getTitle())
            .as("account page heading after the first login")
            .isEqualTo("My account"),
        () -> assertThat(accountPage.header().getUserName())
            .as("user name in the header")
            .isEqualTo(user.firstName() + " " + user.lastName()));

    LoginPage pageAfterLogout = accountPage.logout();
    assertAll(
        () -> assertThat(pageAfterLogout.getCurrentUrl())
            .as("URL after logout")
            .endsWith("/auth/login"),
        () -> assertThat(pageAfterLogout.isSignInLinkDisplayed())
            .as("'Sign in' link in the header after logout")
            .isTrue());
  }
}