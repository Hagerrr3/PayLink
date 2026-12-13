package com.paylink.paylink.BillerIntegration;

import com.paylink.paylink.BillerIntegration.SubmissionResult.Status;
import com.paylink.paylink.Payment.Payment;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

public class TopUpNetAdapter extends BillerAdapter
        implements PaymentSubmissionProvider, AsyncCallbackProvider {

    private final String baseUrl;
    private final HttpClient client = HttpClient.newHttpClient();

    public TopUpNetAdapter(String baseUrl) {
        this.baseUrl = baseUrl;
    }

    @Override
    public String getBillerCode() {
        return "TOPUPNET";
    }

    @Override
    public SubmissionResult submit(Payment payment) {
        String json = "{\"paymentId\":" + payment.getId()
                + ",\"amount\":" + payment.getAmount().toPlainString() + "}";

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + "/topups"))
                .timeout(Duration.ofSeconds(10))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json))
                .build();

        try {
            HttpResponse<String> response =
                    client.send(request, HttpResponse.BodyHandlers.ofString());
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

    @Override
    public void handleCallback(String data) {
        throw new UnsupportedOperationException("not implemented yet");
    }
}