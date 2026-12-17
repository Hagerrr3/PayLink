package com.paylink.paylink.BillerIntegration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.paylink.paylink.BillerIntegration.SubmissionResult.Status;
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

  // Requirement: US-15 (FR-14 - Async callbacks: the payment waits for the TopUpNet callback),
  // US-16 (FR-15 - TopUpNet is asynchronous), Brief section 2.4 (TopUpNet replies "accepted" first)
  @Test
  void anAcceptedTopUpStaysPendingUntilTheCallback() throws IOException {
    startFakeTopUpNet(200, "TOPUP-9");

    SubmissionResult result = adapter().submit(1L, new BigDecimal("50.00"));

    assertEquals(Status.PENDING, result.getStatus());
    assertEquals("TOPUP-9", result.getReference());
  }

  // Requirement: US-12 (FR-12 - a biller refusal makes the payment Failed)
  @Test
  void aRefusedTopUpFails() throws IOException {
    startFakeTopUpNet(400, "refused");

    SubmissionResult result = adapter().submit(1L, new BigDecimal("50.00"));

    assertEquals(Status.FAILED, result.getStatus());
    assertNull(result.getReference());
  }
}
