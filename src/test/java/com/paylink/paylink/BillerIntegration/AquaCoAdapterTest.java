package com.paylink.paylink.BillerIntegration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;

import com.paylink.paylink.AccountsAndWallet.User;
import com.paylink.paylink.AccountsAndWallet.Wallet;
import com.paylink.paylink.BillerCatalog.Service;
import com.paylink.paylink.BillerIntegration.SubmissionResult.Status;
import com.paylink.paylink.Payment.BillPayment;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.math.BigDecimal;
import java.net.InetSocketAddress;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

public class AquaCoAdapterTest {

  private HttpServer server;

  @AfterEach
  void stopFakeAquaCo() {
    if (server != null) {
      server.stop(0);
    }
  }

  // A fake AquaCo that answers with the given status after the given delay.
  private void startFakeAquaCo(
      int status,
      String body,
      long delayMillis,
      AtomicReference<String> receivedBody,
      AtomicReference<String> receivedContentType)
      throws IOException {
    server = HttpServer.create(new InetSocketAddress(0), 0);
    server.createContext(
        "/payments",
        exchange -> {
          receivedBody.set(new String(exchange.getRequestBody().readAllBytes()));
          receivedContentType.set(exchange.getRequestHeaders().getFirst("Content-Type"));
          try {
            Thread.sleep(delayMillis);
          } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
          }
          byte[] bytes = body.getBytes();
          exchange.sendResponseHeaders(status, bytes.length);
          exchange.getResponseBody().write(bytes);
          exchange.close();
        });
    server.start();
  }

  private void startFakeAquaCo(int status, String body) throws IOException {
    startFakeAquaCo(status, body, 0, new AtomicReference<>(), new AtomicReference<>());
  }

  private void startFakeInquiry(int status, String body) throws IOException {
    server = HttpServer.create(new InetSocketAddress(0), 0);
    server.createContext(
        "/bills",
        exchange -> {
          byte[] bytes = body.getBytes();
          exchange.sendResponseHeaders(status, bytes.length);
          exchange.getResponseBody().write(bytes);
          exchange.close();
        });
    server.start();
  }

  private AquaCoAdapter adapter() {
    return new AquaCoAdapter("http://localhost:" + server.getAddress().getPort());
  }

  private BillPayment newPayment() {
    return new BillPayment(
        1L,
        new BigDecimal("120.00"),
        new BigDecimal("2.50"),
        mock(User.class),
        mock(Wallet.class),
        "WATER-1",
        mock(Service.class));
  }

  @Test
  void anAcceptedPaymentIsCompletedWithTheBillersReference() throws IOException {
    startFakeAquaCo(200, "<receipt>AQ-77</receipt>");

    SubmissionResult result = adapter().submit(newPayment());

    assertEquals(Status.COMPLETED, result.getStatus());
    assertEquals("<receipt>AQ-77</receipt>", result.getReference());
  }

  @Test
  void anOverpaymentRefusedByTheBillerFails() throws IOException {
    startFakeAquaCo(400, "<error>overpayment</error>");

    SubmissionResult result = adapter().submit(newPayment());

    assertEquals(Status.FAILED, result.getStatus());
    assertNull(result.getReference());
  }

  @Test
  void aThreeSecondReplyIsStillAnAcceptedPayment() throws IOException {
    startFakeAquaCo(
        200, "<receipt>AQ-77</receipt>", 3_000, new AtomicReference<>(), new AtomicReference<>());

    assertEquals(Status.COMPLETED, adapter().submit(newPayment()).getStatus());
  }

  // US-8: a valid reference shows the bill amount
  @Test
  void aValidReferenceReturnsTheBillAmount() throws IOException {
    startFakeInquiry(200, "<bill><amount>120.00</amount></bill>");

    BigDecimal amount = adapter().inquire("WATER-1");

    assertEquals(0, new BigDecimal("120.00").compareTo(amount));
  }

  // US-8: an invalid reference gives a clear error
  @Test
  void anUnknownReferenceGivesAnError() throws IOException {
    startFakeInquiry(404, "<error>not found</error>");

    assertThrows(IllegalStateException.class, () -> adapter().inquire("WRONG"));
  }

  @Test
  void thePaymentIsSentAsXml() throws IOException {
    AtomicReference<String> received = new AtomicReference<>();
    AtomicReference<String> contentType = new AtomicReference<>();
    startFakeAquaCo(200, "<receipt>AQ-77</receipt>", 0, received, contentType);

    adapter().submit(newPayment());

    assertEquals("application/xml", contentType.get());
  }
}
