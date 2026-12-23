package pages.components;

import io.qameta.allure.Step;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import pages.BasePage;
import pages.ContactPage;
import pages.InvoicesPage;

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
}
