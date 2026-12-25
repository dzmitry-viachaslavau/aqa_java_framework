package ui;

import api.base.AuthTokens;
import api.client.UsersClient;
import api.model.responses.UserResponse;
import helpers.UserRequestFactory;
import io.qameta.allure.Description;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import pages.AccountPage;
import pages.LoginPage;
import pages.ProfilePage;
import pages.model.ProfileDetails;
import ui.support.TestCustomer;

import static api.base.BaseApiTest.SPEC;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertAll;

/**
 * UI tests of the profile page: the personal data and the password of a customer.
 */
class ProfileTest extends BaseCatalogueUiTest {

  @Test
  @DisplayName("[UI]. Toolshop. Profile: a customer changes their personal data")
  @Description("""
      1. Register a customer through the API (precondition).
      2. Log in and open 'My profile' from the user menu.
      3. Change the name, the phone and the address and save them.
      4. Verify the success message.
      5. Reload the page and verify the form shows the new data.
      6. Verify GET /users/me returns the new name, phone and city, and the same email.
      """)
  void customerCanChangePersonalDataTest() {
    TestCustomer customer = registerCustomer();
    ProfileDetails changed = new ProfileDetails("Changed", "Customer", "+48 123 456 789",
        "Nowa 7", "54-610", "Wroclaw", "Dolnoslaskie", "PL");

    ProfilePage profilePage = openProfile(customer)
        .updateProfile(changed);
    assertThat(profilePage.getSuccessMessage())
        .as("message after the profile is saved")
        .isEqualTo("Your profile is successfully updated!");

    assertThat(profilePage.reload().getProfile())
        .as("profile after the page is reloaded")
        .isEqualTo(changed);

    UserResponse saved = new UsersClient(SPEC)
        .me(AuthTokens.of(customer.email(), customer.password()))
        .as(UserResponse.class);
    assertAll(
        () -> assertThat(saved.firstName()).as("first name in the API")
            .isEqualTo(changed.firstName()),
        () -> assertThat(saved.lastName()).as("last name in the API")
            .isEqualTo(changed.lastName()),
        () -> assertThat(saved.phone()).as("phone in the API").isEqualTo(changed.phone()),
        () -> assertThat(saved.address().city()).as("city in the API").isEqualTo(changed.city()),
        () -> assertThat(saved.email()).as("email in the API").isEqualTo(customer.email()));
  }

  @Test
  @DisplayName("[UI]. Toolshop. Profile: after a password change only the new password works")
  @Description("""
      1. Register a customer through the API (precondition).
      2. Log in, open 'My profile' and change the password.
      3. Verify the success message and that the customer is logged out.
      4. Try to log in with the old password and verify the error.
      5. Log in with the new password and verify the 'My account' page is opened.
      """)
  void onlyNewPasswordWorksAfterChangeTest() {
    TestCustomer customer = registerCustomer();
    String newPassword = UserRequestFactory.randomPassword();

    ProfilePage profilePage = openProfile(customer)
        .changePassword(customer.password(), newPassword);
    assertThat(profilePage.getSuccessMessage())
        .as("message after the password is changed")
        .isEqualTo("Your password is successfully updated!");
    profilePage.waitForLogout();

    LoginPage loginPage = new LoginPage()
        .open()
        .submitCredentials(customer.email(), customer.password());
    assertThat(loginPage.getLoginError())
        .as("error for the old password")
        .isEqualTo("Invalid email or password");

    AccountPage accountPage = new LoginPage()
        .open()
        .loginAs(customer.email(), newPassword);
    assertThat(accountPage.getTitle())
        .as("account page heading after the login with the new password")
        .isEqualTo("My account");
  }

  private static ProfilePage openProfile(TestCustomer customer) {
    return new LoginPage()
        .open()
        .loginAs(customer.email(), customer.password())
        .header()
        .openProfile();
  }
}
