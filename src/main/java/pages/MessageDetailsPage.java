package pages;

import io.qameta.allure.Step;
import org.openqa.selenium.By;
import org.openqa.selenium.support.ui.ExpectedConditions;

import java.util.List;

/**
 * Page object for one message of a customer ({@code /account/messages/{id}}): the message, the
 * replies to it and the form to reply.
 */
public class MessageDetailsPage extends BasePage {

  private static final By MESSAGE_HEADER = By.cssSelector(".card.bg-secondary .card-header");
  private static final By MESSAGE_TEXT = By.cssSelector(".card.bg-secondary .card-text");
  /** Texts of the replies; the reply form is a card too, but has no {@code card-text}. */
  private static final By REPLY_TEXT = By.cssSelector(".card.bg-light .card-text");
  private static final By REPLY = By.cssSelector("[data-test='message']");
  private static final By SUBMIT = By.cssSelector("[data-test='reply-submit']");

  /**
   * Waits until the message is loaded.
   *
   * @param subject subject expected in the header of the message
   */
  public MessageDetailsPage(String subject) {
    wait.until(ExpectedConditions.textToBePresentInElementLocated(MESSAGE_HEADER, subject));
  }

  @Step("Read the text of the message")
  public String getMessageText() {
    return driver.findElement(MESSAGE_TEXT).getText().trim();
  }

  /**
   * Reads the texts of all replies right now; does not wait.
   *
   * @return texts in the order of the page
   */
  @Step("Read the replies")
  public List<String> getReplies() {
    return driver.findElements(REPLY_TEXT).stream()
        .map(reply -> reply.getText().trim())
        .toList();
  }

  /**
   * Sends a reply and waits until one more reply is shown.
   *
   * @param text text of the reply
   * @return this page, to allow chaining
   */
  @Step("Reply '{text}'")
  public MessageDetailsPage reply(String text) {
    int before = driver.findElements(REPLY_TEXT).size();
    fill(REPLY, text);
    wait.until(ExpectedConditions.elementToBeClickable(SUBMIT)).click();
    wait.until(ExpectedConditions.numberOfElementsToBe(REPLY_TEXT, before + 1));
    return this;
  }
}
