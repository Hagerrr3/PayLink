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

public class ElectroCoAdapterTest {

  private HttpServer server;

  @AfterEach
  void stopFakeElectroCo() {
    if (server != null) {
      server.stop(0);
    }
  }

  // A fake ElectroCo that answers with the given status after the given delay.
  private void startFakeElectroCo(
      int status, String body, long delayMillis, AtomicReference<String> receivedBody)
      throws IOException {
    server = HttpServer.create(new InetSocketAddress(0), 0);
    server.createContext(
        "/payments",
        exchange -> {
          receivedBody.set(new String(exchange.getRequestBody().readAllBytes()));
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

  private void startFakeElectroCo(int status, String body) throws IOException {
    startFakeElectroCo(status, body, 0, new AtomicReference<>());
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
  private ElectroCoAdapter adapter() {
    return new ElectroCoAdapter("http://localhost:" + server.getAddress().getPort());
  }

  private BillPayment newPayment() {
    return new BillPayment(
        1L,
        new BigDecimal("350.00"),
        new BigDecimal("2.50"),
        mock(User.class),
        mock(Wallet.class),
        "METER-1",
        mock(Service.class));
  }

  @Test
  void anAcceptedPaymentIsCompletedWithTheBillersReference() throws IOException {
    startFakeElectroCo(200, "REF-123");

    SubmissionResult result = adapter().submit(newPayment());

    assertEquals(Status.COMPLETED, result.getStatus());
    assertEquals("REF-123", result.getReference());
  }

  @Test
  void aRefusedPaymentFails() throws IOException {
    startFakeElectroCo(400, "refused");

    SubmissionResult result = adapter().submit(newPayment());

    assertEquals(Status.FAILED, result.getStatus());
    assertNull(result.getReference());
  }

  @Test
  void aBillerThatAnswersAfterTwelveSecondsIsUnknown() throws IOException {
    startFakeElectroCo(200, "REF-123", 12_000, new AtomicReference<>());

    assertEquals(Status.UNKNOWN, adapter().submit(newPayment()).getStatus());
  }

    // US-8: a valid meter number shows the bill amount
  @Test
  void aValidReferenceReturnsTheBillAmount() throws IOException {
    startFakeInquiry(200, "{\"amount\":350.00}");

    BigDecimal amount = adapter().inquire("METER-1");

    assertEquals(0, new BigDecimal("350.00").compareTo(amount));
  }

  // US-8: an invalid meter number gives a clear error
  @Test
  void anUnknownReferenceGivesAnError() throws IOException {
    startFakeInquiry(404, "not found");

    assertThrows(IllegalStateException.class, () -> adapter().inquire("WRONG"));
  }
}
