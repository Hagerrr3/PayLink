package com.paylink.paylink.BillerIntegration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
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
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.util.HexFormat;
import java.util.concurrent.atomic.AtomicReference;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

public class ElectroCoAdapterTest {

  private static final String SECRET = "test-secret";

  private HttpServer server;

  @AfterEach
  void stopFakeElectroCo() {
    if (server != null) {
      server.stop(0);
    }
  }

  // A fake ElectroCo (API v2) that answers with the given status after the given delay.
  private void startFakeElectroCo(
      int status,
      String body,
      long delayMillis,
      AtomicReference<String> receivedBody,
      AtomicReference<String> receivedSignature)
      throws IOException {
    server = HttpServer.create(new InetSocketAddress(0), 0);
    server.createContext(
        "/payments",
        exchange -> {
          receivedBody.set(new String(exchange.getRequestBody().readAllBytes()));
          receivedSignature.set(exchange.getRequestHeaders().getFirst("X-Signature"));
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
    startFakeElectroCo(status, body, 0, new AtomicReference<>(), new AtomicReference<>());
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
    return new ElectroCoAdapter("http://localhost:" + server.getAddress().getPort(), SECRET);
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

  private String hmac(String text) throws GeneralSecurityException {
    Mac mac = Mac.getInstance("HmacSHA256");
    mac.init(new SecretKeySpec(SECRET.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
    return HexFormat.of().formatHex(mac.doFinal(text.getBytes(StandardCharsets.UTF_8)));
  }

  // Requirement: US-9 (FR-9) biller confirmation completes the payment, US-16 (FR-15)
  @Test
  void anAcceptedPaymentIsCompletedWithTheBillersReference() throws IOException {
    startFakeElectroCo(200, "REF-123");

    SubmissionResult result = adapter().submit(newPayment());

    assertEquals(Status.COMPLETED, result.getStatus());
    assertEquals("REF-123", result.getReference());
  }

  // Requirement: US-12 (FR-12), US-17 biller refusal makes the payment Failed
  @Test
  void aRefusedPaymentFails() throws IOException {
    startFakeElectroCo(400, "refused");

    SubmissionResult result = adapter().submit(newPayment());

    assertEquals(Status.FAILED, result.getStatus());
    assertNull(result.getReference());
  }

  // Requirement: Hard case 2 (FR-13) ElectroCo takes 12 s, so the payment is Unknown
  @Test
  void aBillerThatAnswersAfterTwelveSecondsIsUnknown() throws IOException {
    startFakeElectroCo(200, "REF-123", 12_000, new AtomicReference<>(), new AtomicReference<>());

    assertEquals(Status.UNKNOWN, adapter().submit(newPayment()).getStatus());
  }

  @Test
  void aBillerThatCannotBeReachedIsUnknown() throws IOException {
    startFakeElectroCo(200, "REF-123");
    ElectroCoAdapter adapter = adapter();
    server.stop(0);

    assertEquals(Status.UNKNOWN, adapter.submit(newPayment()).getStatus());
  }

  // Requirement: US-8 (FR-8) a valid meter number shows the bill amount
  @Test
  void aValidReferenceReturnsTheBillAmountInPounds() throws IOException {
    startFakeInquiry(200, "{\"amountPiasters\":35000}");

    BigDecimal amount = adapter().inquire("METER-1");

    assertEquals(0, new BigDecimal("350.00").compareTo(amount));
  }

  // Requirement: US-8 (FR-8) an invalid meter number gives a clear error
  @Test
  void anUnknownReferenceGivesAnError() throws IOException {
    startFakeInquiry(404, "not found");

    assertThrows(IllegalStateException.class, () -> adapter().inquire("WRONG"));
  }

  // Requirement: Brief section 2.4, v2 change request: new field names, amounts in piasters
  @Test
  void theV2RequestUsesTheNewFieldNamesAndPiasters() throws IOException {
    AtomicReference<String> received = new AtomicReference<>();
    startFakeElectroCo(200, "REF-123", 0, received, new AtomicReference<>());

    adapter().submit(newPayment());

    assertTrue(received.get().contains("\"transactionRef\":1"));
    assertTrue(received.get().contains("\"amountPiasters\":35000"));
  }

  // Requirement: Brief section 2.4, v2 change request: every request must be signed
  @Test
  void theV2RequestIsSigned() throws Exception {
    AtomicReference<String> received = new AtomicReference<>();
    AtomicReference<String> signature = new AtomicReference<>();
    startFakeElectroCo(200, "REF-123", 0, received, signature);

    adapter().submit(newPayment());

    assertEquals(hmac(received.get()), signature.get());
  }
}
