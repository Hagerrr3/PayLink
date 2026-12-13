package com.paylink.paylink.BillerIntegration;

import com.paylink.paylink.Payment.Payment;
import com.paylink.paylink.Payment.State.FailedState;
import com.paylink.paylink.Payment.State.UnknownState;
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
    public String submit(Payment payment) {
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

            if (response.statusCode() == 200 || response.statusCode() == 202) {
                return response.body();
            }
            if (response.statusCode() >= 400 && response.statusCode() < 500) {
                payment.changeState(new FailedState());
            } else {
                payment.changeState(new UnknownState());
            }
            return null;

        
        } catch (IOException | InterruptedException e) {
            if (e instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }
            payment.changeState(new UnknownState());
            return null;
        }
    }

    @Override
    public void handleCallback(String data) {
        throw new UnsupportedOperationException("not implemented yet");
    }
}