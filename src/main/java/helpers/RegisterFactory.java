package helpers;

import io.qameta.allure.Step;
import pages.model.BillingAddress;
import pages.model.RegistrationForm;

import static helpers.UserRequestFactory.*;

public class RegisterFactory {

  public RegisterFactory() {
  }

  private static final BillingAddress UI_ADDRESS =
      new BillingAddress(
          "PL",
          "54-610",
          "29",
          "Studzienna",
          "Mokrzyska",
          "lubuskie");

@Step("Build a valid registration form")
  public static RegistrationForm validRegistrationForm() {
  return new RegistrationForm(
      randomFirstName(),
      randomLastName(),
      randomDob(),
      UI_ADDRESS,
      "0987654321",
      randomEmail(),
      randomPassword());
}
}
