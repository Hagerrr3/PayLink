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
public class TopUpNetAdapter extends BillerAdapter
    implements PaymentSubmissionProvider, AsyncCallbackProvider, PaymentStatusProvider {

  private final String baseUrl;
  private final HttpClient client = HttpClient.newHttpClient();

  public TopUpNetAdapter(
      @org.springframework.beans.factory.annotation.Value("${paylink.billers.topupnet.url}")
          String baseUrl) {
    this.baseUrl = baseUrl;
  }

  @Override
  public String getBillerCode() {
    return "TOPUPNET";
  }

  @Override
  public SubmissionResult submit(Long paymentId, BigDecimal amount) {
    String json = "{\"paymentId\":" + paymentId + ",\"amount\":" + amount.toPlainString() + "}";

    HttpRequest request =
        HttpRequest.newBuilder()
            .uri(URI.create(baseUrl + "/topups"))
            .timeout(Duration.ofSeconds(10))
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(json))
            .build();

    try {
      HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
      int code = response.statusCode();

      if (code == 200 || code == 202) {
        return new SubmissionResult(Status.PENDING, response.body());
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

  // US-13, US-14: asks TopUpNet what happened to a top-up whose callback never arrived.
  @Override
  public SubmissionResult queryStatus(Long paymentId) {
    HttpRequest request =
        HttpRequest.newBuilder()
            .uri(URI.create(baseUrl + "/topups/" + paymentId))
            .timeout(Duration.ofSeconds(10))
            .header("Accept", "application/json")
            .GET()
            .build();
    return sendStatusQuery(client, request);
  }

  // The real callback handling lives in PaymentService.handleCallback (US-15).
  @Override
  public void handleCallback(String data) {
    throw new UnsupportedOperationException("not implemented yet");
  }
}
