package pages;

import io.qameta.allure.Step;
import org.openqa.selenium.By;
import org.openqa.selenium.support.ui.ExpectedConditions;

/**
 * Page object for "My messages" ({@code /account/messages}): the messages a logged-in customer has
 * sent through the contact form.
 */
public class MessagesPage extends BasePage {

  private static final String ROW_BY_SUBJECT = "//tr[td[1][normalize-space()='%s']]";

  private static By status(String subject) {
    return By.xpath(String.format(ROW_BY_SUBJECT, subject) + "/td[3]");
  }

  private static By detailsLink(String subject) {
    return By.xpath(String.format(ROW_BY_SUBJECT, subject) + "//a");
  }

  /**
   * Reads the status of a message, waiting until the message is listed.
   *
   * @param subject subject of the message
   * @return status, e.g. {@code NEW}
   */
  @Step("Read the status of the message '{subject}'")
  public String getStatus(String subject) {
    return wait.until(ExpectedConditions.visibilityOfElementLocated(status(subject)))
        .getText().trim();
  }

  /**
   * Opens a message with its replies.
   *
   * @param subject subject of the message
   * @return the page of the message
   */
  @Step("Open the message '{subject}'")
  public MessageDetailsPage openMessage(String subject) {
    wait.until(ExpectedConditions.elementToBeClickable(detailsLink(subject))).click();
    return new MessageDetailsPage(subject);
  }
}
