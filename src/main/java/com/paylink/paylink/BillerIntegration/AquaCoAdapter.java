package com.paylink.paylink.BillerIntegration;

import com.paylink.paylink.BillerIntegration.SubmissionResult.Status;
import java.io.IOException;
import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

@org.springframework.stereotype.Component
public class AquaCoAdapter extends BillerAdapter
    implements BillInquiryProvider, PaymentSubmissionProvider, PaymentStatusProvider {

  private final String baseUrl;
  private final HttpClient client = HttpClient.newHttpClient();

  public AquaCoAdapter(
      @org.springframework.beans.factory.annotation.Value("${paylink.billers.aquaco.url}")
          String baseUrl) {
    this.baseUrl = baseUrl;
  }

  @Override
  public String getBillerCode() {
    return "AQUACO";
  }

  @Override
  public BigDecimal inquire(String reference) {
    HttpRequest request =
        HttpRequest.newBuilder()
            .uri(URI.create(baseUrl + "/bills/" + reference))
            .timeout(Duration.ofSeconds(10))
            .header("Accept", "application/xml")
            .GET()
            .build();

    try {
      HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
      if (response.statusCode() != 200) {
        throw new IllegalStateException(
            "AquaCo inquiry failed for reference "
                + reference
                + " with status "
                + response.statusCode());
      }
      return parseAmountFromXml(response.body());
    } catch (IOException | InterruptedException e) {
      if (e instanceof InterruptedException) {
        Thread.currentThread().interrupt();
      }
      throw new IllegalStateException("AquaCo inquiry error for reference " + reference, e);
    }
  }

  private BigDecimal parseAmountFromXml(String body) {
    if (body == null || body.isBlank()) {
      throw new IllegalArgumentException("Empty AquaCo inquiry response");
    }
    int start = body.indexOf("<amount>");
    int end = body.indexOf("</amount>");
    if (start >= 0 && end > start) {
      String raw = body.substring(start + "<amount>".length(), end).trim();
      return new BigDecimal(raw);
    }
    return new BigDecimal(body.trim());
  }

  @Override
  public SubmissionResult submit(Long paymentId, BigDecimal amount) {
    String xml =
        "<payment><paymentId>"
            + paymentId
            + "</paymentId>"
            + "<amount>"
            + amount.toPlainString()
            + "</amount></payment>";

    HttpRequest request =
        HttpRequest.newBuilder()
            .uri(URI.create(baseUrl + "/payments"))
            .timeout(Duration.ofSeconds(10))
            .header("Content-Type", "application/xml")
            .POST(HttpRequest.BodyPublishers.ofString(xml))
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

  // US-13, US-14: asks AquaCo what happened to a payment whose answer was lost or late.
  @Override
  public SubmissionResult queryStatus(Long paymentId) {
    HttpRequest request =
        HttpRequest.newBuilder()
            .uri(URI.create(baseUrl + "/payments/" + paymentId))
            .timeout(Duration.ofSeconds(10))
            .header("Accept", "application/xml")
            .GET()
            .build();
    return sendStatusQuery(client, request);
  }
}
