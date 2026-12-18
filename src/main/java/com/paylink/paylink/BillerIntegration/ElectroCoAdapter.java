package com.paylink.paylink.BillerIntegration;

import com.paylink.paylink.BillerIntegration.SubmissionResult.Status;
import java.io.IOException;
import java.math.BigDecimal;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.time.Duration;
import java.util.HexFormat;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

@org.springframework.stereotype.Component
public class ElectroCoAdapter extends BillerAdapter
    implements BillInquiryProvider, PaymentSubmissionProvider, PaymentStatusProvider {

  private final String baseUrl;
  private final String secret;
  private final HttpClient client = HttpClient.newHttpClient();

  public ElectroCoAdapter(
      @org.springframework.beans.factory.annotation.Value("${paylink.billers.electroco.url}")
          String baseUrl,
      @org.springframework.beans.factory.annotation.Value("${paylink.billers.electroco.secret}")
          String secret) {
    this.baseUrl = baseUrl;
    this.secret = secret;
  }

  @Override
  public String getBillerCode() {
    return "ELECTROCO";
  }

  @Override
  public BigDecimal inquire(String reference) {
    String path = "/bills/" + URLEncoder.encode(reference, StandardCharsets.UTF_8);

    HttpRequest request =
        HttpRequest.newBuilder()
            .uri(URI.create(baseUrl + path))
            .timeout(Duration.ofSeconds(4))
            .header("Accept", "application/json")
            .header("X-Signature", sign(path))
            .GET()
            .build();

    try {
      HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
      if (response.statusCode() != 200) {
        throw new IllegalStateException(
            "ElectroCo inquiry failed for reference "
                + reference
                + " with status "
                + response.statusCode());
      }
      return parseAmountFromResponse(response.body());
    } catch (IOException | InterruptedException e) {
      if (e instanceof InterruptedException) {
        Thread.currentThread().interrupt();
      }
      throw new IllegalStateException("ElectroCo inquiry error for reference " + reference, e);
    }
  }

  // v2 answers {"amountPiasters":35000}; the rest of PayLink works in pounds.
  private BigDecimal parseAmountFromResponse(String body) {
    if (body == null || body.isBlank()) {
      throw new IllegalArgumentException("Empty inquiry response");
    }
    int idx = body.indexOf("\"amountPiasters\"");
    if (idx < 0) {
      throw new IllegalArgumentException("Inquiry response has no amountPiasters");
    }
    int colon = body.indexOf(':', idx);
    String digits = body.substring(colon + 1).replaceAll("[^0-9]", " ").trim().split("\\s+")[0];
    return new BigDecimal(digits).movePointLeft(2);
  }

  @Override
  public SubmissionResult submit(Long paymentId, BigDecimal amount) {
    String json =
        "{\"transactionRef\":"
            + paymentId
            + ",\"amountPiasters\":"
            + amount.movePointRight(2).longValueExact()
            + "}";

    HttpRequest request =
        HttpRequest.newBuilder()
            .uri(URI.create(baseUrl + "/payments"))
            .timeout(Duration.ofSeconds(10))
            .header("Content-Type", "application/json")
            .header("X-Signature", sign(json))
            .POST(HttpRequest.BodyPublishers.ofString(json))
            .build();

    try {
      HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
      int code = response.statusCode();

      if (code == 200) {
        return new SubmissionResult(Status.COMPLETED, response.body());
      }
      if (code >= 400 && code < 500) {
        return new SubmissionResult(Status.FAILED, null);
      }
      return new SubmissionResult(Status.UNKNOWN, null);

    } catch (IOException | InterruptedException e) {
      if (e instanceof InterruptedException) {
        Thread.currentThread().interrupt();
      }
      return new SubmissionResult(Status.UNKNOWN, null);
    }
  }

  // US-13, US-14: asks ElectroCo what happened to a payment whose answer was lost or late.
  @Override
  public SubmissionResult queryStatus(Long paymentId) {
    String path = "/payments/" + paymentId;
    HttpRequest request =
        HttpRequest.newBuilder()
            .uri(URI.create(baseUrl + path))
            .timeout(Duration.ofSeconds(10))
            .header("Accept", "application/json")
            .header("X-Signature", sign(path))
            .GET()
            .build();
    return sendStatusQuery(client, request);
  }

  // v2: every request carries an HMAC-SHA256 signature of its body (or path, for a GET).
  private String sign(String text) {
    try {
      Mac mac = Mac.getInstance("HmacSHA256");
      mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
      return HexFormat.of().formatHex(mac.doFinal(text.getBytes(StandardCharsets.UTF_8)));
    } catch (GeneralSecurityException e) {
      throw new IllegalStateException("Could not sign the ElectroCo request", e);
    }
  }
}
