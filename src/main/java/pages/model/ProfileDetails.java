package pages.model;

/**
 * Fields of the profile form that a customer can change.
 *
 * @param firstName  first name
 * @param lastName   last name
 * @param phone      phone number
 * @param street     street
 * @param postalCode postal code
 * @param city       city
 * @param state      state
 * @param country    country code
 */
public record ProfileDetails(
    String firstName,
    String lastName,
    String phone,
    String street,
    String postalCode,
    String city,
    String state,
    String country) {
}
