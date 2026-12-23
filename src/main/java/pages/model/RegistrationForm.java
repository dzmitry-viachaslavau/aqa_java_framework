package pages.model;

public record RegistrationForm(
    String firstName,
    String lastName,
    String dateOfBirth,
    BillingAddress address,
    String phone,
    String email,
    String password) {

  @Override
  public String toString() {
    return "RegistrationForm[email=" + email + "]";
  }
}