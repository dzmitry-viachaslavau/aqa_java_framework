package pages.components;

import io.qameta.allure.Step;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import pages.BasePage;
import pages.ContactPage;
import pages.FavoritesPage;
import pages.InvoicesPage;
import pages.MessagesPage;
import pages.ProfilePage;

import java.util.List;

/**
 * Page object for the navigation header shown on every Toolshop page.
 *
 * <p>Get it through {@link BasePage#header()}.
 */
public class Header extends BasePage {

  /** User menu toggle; shown only for a logged-in user. */
  private static final By MENU = By.cssSelector("[data-test='nav-menu']");
  /** "My invoices" item of the user menu. */
  private static final By MY_INVOICES = By.cssSelector("[data-test='nav-my-invoices']");
  /** "My favorites" item of the user menu. */
  private static final By MY_FAVORITES = By.cssSelector("[data-test='nav-my-favorites']");
  /** "My profile" item of the user menu. */
  private static final By MY_PROFILE = By.cssSelector("[data-test='nav-my-profile']");
  /** "My messages" item of the user menu. */
  private static final By MY_MESSAGES = By.cssSelector("[data-test='nav-my-messages']");
  /** Number on the cart icon; the icon is absent while the cart is empty. */
  private static final By CART_QUANTITY = By.cssSelector("[data-test='cart-quantity']");
  /** "Contact" link of the top bar; it is not inside the user menu. */
  private static final By CONTACT = By.cssSelector("[data-test='nav-contact']");

  /**
   * Opens the user menu, clicks "My invoices" and waits for the invoices page.
   *
   * @return the invoices page
   */
  @Step("Open the invoices page from the user menu")
  public InvoicesPage openInvoices() {
    selectMenuItem(MY_INVOICES);
    wait.until(ExpectedConditions.urlContains("/account/invoices"));
    return new InvoicesPage();
  }

  /**
   * Expands the user menu if it is collapsed and clicks the given item.
   *
   * @param item locator of the menu item to click
   */
  @Step("Select the menu item {item}")
  private void selectMenuItem(By item) {
    WebElement menu = wait.until(ExpectedConditions.elementToBeClickable(MENU));
    if (!"true".equals(menu.getAttribute("aria-expanded"))) {
      menu.click();
    }
    wait.until(ExpectedConditions.elementToBeClickable(item)).click();
  }

  /**
   * Clicks "Contact" in the top bar and waits for the contact page.
   *
   * @return the contact page
   */
  @Step("Open the contact page from the header")
  public ContactPage openContact() {
    wait.until(ExpectedConditions.elementToBeClickable(CONTACT)).click();
    wait.until(ExpectedConditions.urlContains("/contact"));
    return new ContactPage();
  }

  @Step("Read the user name in the header")
  public String getUserName() {
    return wait.until(ExpectedConditions.visibilityOfElementLocated(MENU)).getText();
  }

  /**
   * Opens the user menu, clicks "My favorites" and waits for the favorites page.
   *
   * @return the favorites page
   */
  @Step("Open the favorites page from the user menu")
  public FavoritesPage openFavorites() {
    selectMenuItem(MY_FAVORITES);
    wait.until(ExpectedConditions.urlContains("/account/favorites"));
    return new FavoritesPage();
  }

  /**
   * Opens the user menu, clicks "My profile" and waits for the profile page.
   *
   * @return the profile page
   */
  @Step("Open the profile page from the user menu")
  public ProfilePage openProfile() {
    selectMenuItem(MY_PROFILE);
    wait.until(ExpectedConditions.urlContains("/account/profile"));
    return new ProfilePage();
  }

  /**
   * Opens the user menu, clicks "My messages" and waits for the messages page.
   *
   * @return the messages page
   */
  @Step("Open the messages page from the user menu")
  public MessagesPage openMessages() {
    selectMenuItem(MY_MESSAGES);
    wait.until(ExpectedConditions.urlContains("/account/messages"));
    return new MessagesPage();
  }

  /**
   * Reads the number on the cart icon right now; does not wait.
   *
   * @return number of items in the cart, {@code 0} if the icon is not shown
   */
  @Step("Read the number of items on the cart icon")
  public int getCartCount() {
    List<WebElement> badge = driver.findElements(CART_QUANTITY);
    return badge.isEmpty() ? 0 : Integer.parseInt(badge.get(0).getText().trim());
  }
}
