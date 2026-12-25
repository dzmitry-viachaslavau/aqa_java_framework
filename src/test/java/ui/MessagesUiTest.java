package ui;

import api.base.AuthTokens;
import api.client.MessagesClient;
import api.model.requests.MessageReplyRequest;
import api.model.requests.MessageRequest;
import helpers.MessageRequestFactory;
import io.qameta.allure.Description;
import io.restassured.response.Response;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import pages.LoginPage;
import pages.MessageDetailsPage;
import pages.MessagesPage;
import ui.support.ApiOrders;
import ui.support.TestCustomer;

import static api.base.BaseApiTest.SPEC;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * UI test of "My messages", where a customer reads the answers of the shop. Sending a message
 * through the contact form is covered by {@link ContactTest}.
 *
 * <p>The API cannot delete a message, nor a customer who has written a reply, so both stay on the
 * stand until {@code migrate:fresh --seed}.
 */
class MessagesUiTest extends BaseUITest {

  @Test
  @DisplayName("[UI]. Toolshop. Messages: a customer reads the shop's reply and answers it")
  @Description("""
      1. Register a customer, send a message as the customer and reply to it as the admin through
         the API (preconditions).
      2. Log in as the customer and open 'My messages' from the user menu.
      3. Verify the message is listed with the status 'IN_PROGRESS', which it gets
         with the first reply, and open it.
      4. Verify the text of the message and the reply of the admin.
      5. Send an answer and verify it is shown after the reply of the admin.
      """)
  void customerReadsAndAnswersReplyTest() {
    TestCustomer customer = ApiOrders.registerCustomer();
    MessageRequest message = MessageRequestFactory.validWithoutContactData();
    String adminReply = "Reply of the shop " + MessageRequestFactory.uniqueWord();
    String customerReply = "Answer of the customer " + MessageRequestFactory.uniqueWord();
    sendMessageWithReply(customer, message, adminReply);

    MessagesPage messagesPage = new LoginPage()
        .open()
        .loginAs(customer.email(), customer.password())
        .header()
        .openMessages();
    assertThat(messagesPage.getStatus(message.subject()))
        .as("status of the message")
        .isEqualTo("IN_PROGRESS");

    MessageDetailsPage detailsPage = messagesPage.openMessage(message.subject());
    assertThat(detailsPage.getMessageText())
        .as("text of the message")
        .isEqualTo(message.message());
    assertThat(detailsPage.getReplies())
        .as("replies before the answer")
        .containsExactly(adminReply);

    detailsPage.reply(customerReply);
    assertThat(detailsPage.getReplies())
        .as("replies after the answer")
        .containsExactly(adminReply, customerReply);
  }

  private static void sendMessageWithReply(
      TestCustomer customer, MessageRequest message, String reply) {
    MessagesClient messages = new MessagesClient(SPEC);
    Response sent =
        messages.send(message, AuthTokens.of(customer.email(), customer.password()));
    assertThat(sent.statusCode()).as("precondition: send a message").isEqualTo(200);
    Response replied = messages.reply(sent.jsonPath().getString("id"),
        new MessageReplyRequest(reply), AuthTokens.admin());
    assertThat(replied.statusCode()).as("precondition: reply to the message").isEqualTo(201);
  }
}
