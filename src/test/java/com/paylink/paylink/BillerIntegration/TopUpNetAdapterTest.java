package com.paylink.paylink.BillerIntegration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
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

public class TopUpNetAdapterTest {

  private HttpServer server;

  @AfterEach
  void stopFakeTopUpNet() {
    if (server != null) {
      server.stop(0);
    }
  }

  private void startFakeTopUpNet(int status, String body, AtomicReference<String> receivedBody)
      throws IOException {
    server = HttpServer.create(new InetSocketAddress(0), 0);
    server.createContext(
        "/topups",
        exchange -> {
          receivedBody.set(new String(exchange.getRequestBody().readAllBytes()));
          byte[] bytes = body.getBytes();
          exchange.sendResponseHeaders(status, bytes.length);
          exchange.getResponseBody().write(bytes);
          exchange.close();
        });
    server.start();
  }

  private void startFakeTopUpNet(int status, String body) throws IOException {
    startFakeTopUpNet(status, body, new AtomicReference<>());
  }

  private TopUpNetAdapter adapter() {
    return new TopUpNetAdapter("http://localhost:" + server.getAddress().getPort());
  }

  private BillPayment newPayment() {
    return new BillPayment(
        1L,
        new BigDecimal("50.00"),
        new BigDecimal("1.00"),
        mock(User.class),
        mock(Wallet.class),
        "01001234567",
        mock(Service.class));
  }

  @Test
  void anAcceptedTopUpStaysPendingUntilTheCallback() throws IOException {
    startFakeTopUpNet(200, "TOPUP-9");

    SubmissionResult result = adapter().submit(newPayment());

    assertEquals(Status.PENDING, result.getStatus());
    assertEquals("TOPUP-9", result.getReference());
  }

  @Test
  void aRefusedTopUpFails() throws IOException {
    startFakeTopUpNet(400, "refused");

    SubmissionResult result = adapter().submit(newPayment());

    assertEquals(Status.FAILED, result.getStatus());
    assertNull(result.getReference());
  }

  @Test
  void aBillerThatCannotBeReachedIsUnknown() throws IOException {
    startFakeTopUpNet(200, "TOPUP-9");
    TopUpNetAdapter adapter = adapter();
    server.stop(0);

    assertEquals(Status.UNKNOWN, adapter.submit(newPayment()).getStatus());
  }
}
