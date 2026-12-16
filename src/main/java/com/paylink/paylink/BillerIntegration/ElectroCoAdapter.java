package com.paylink.paylink.BillerIntegration;

import com.paylink.paylink.BillerIntegration.SubmissionResult.Status;
import com.paylink.paylink.Payment.Payment;
import java.io.IOException;
import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

public class ElectroCoAdapter extends BillerAdapter
    implements BillInquiryProvider, PaymentSubmissionProvider {

  private final String baseUrl;
  private final HttpClient client = HttpClient.newHttpClient();

  public ElectroCoAdapter(String baseUrl) {
    this.baseUrl = baseUrl;
  }

  @Override
  public String getBillerCode() {
    return "ELECTROCO";
  }

  @Override
  public BigDecimal inquire(String reference) {
    HttpRequest request =
        HttpRequest.newBuilder()
            .uri(URI.create(baseUrl + "/bills/" + reference))
            .timeout(Duration.ofSeconds(4))
            .header("Accept", "application/json")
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

  private BigDecimal parseAmountFromResponse(String body) {
    if (body == null || body.isBlank()) {
      throw new IllegalArgumentException("Empty inquiry response");
    }
    String trimmed = body.trim();
    // Supports either a raw number ("350.00") or simple JSON like {"amount":350.00}
    int idx = trimmed.indexOf("\"amount\"");
    if (idx >= 0) {
      int colon = trimmed.indexOf(':', idx);
      String afterColon =
          trimmed.substring(colon + 1).replaceAll("[^0-9.]", " ").trim().split("\\s+")[0];
      return new BigDecimal(afterColon);
    }
    return new BigDecimal(trimmed);
  }

  @Override
  public SubmissionResult submit(Payment payment) {
    String json =
        "{\"paymentId\":"
            + payment.getId()
            + ",\"amount\":"
            + payment.getAmount().toPlainString()
            + "}";

    HttpRequest request =
        HttpRequest.newBuilder()
            .uri(URI.create(baseUrl + "/payments"))
            .timeout(Duration.ofSeconds(10))
            .header("Content-Type", "application/json")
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
}
