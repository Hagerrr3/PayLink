package com.paylink.paylink.BillerIntegration;

import com.paylink.paylink.Payment.Payment;
import com.paylink.paylink.Payment.State.CompletedState;
import com.paylink.paylink.Payment.State.FailedState;
import com.paylink.paylink.Payment.State.UnknownState;
import java.io.IOException;
import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

public class AquaCoAdapter extends BillerAdapter
        implements BillInquiryProvider, PaymentSubmissionProvider {

    private final String baseUrl;
    private final HttpClient client = HttpClient.newHttpClient();

    public AquaCoAdapter(String baseUrl) {
        this.baseUrl = baseUrl;
    }

    @Override
    public String getBillerCode() {
        return "AQUACO";
    }

    @Override
    public BigDecimal inquire(String reference) {
        throw new UnsupportedOperationException("not implemented yet");
    }

    @Override
    public String submit(Payment payment) {
        String xml = "<payment><paymentId>" + payment.getId() + "</paymentId>"
                + "<amount>" + payment.getAmount().toPlainString() + "</amount></payment>";

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + "/payments"))
                .timeout(Duration.ofSeconds(10))
                .header("Content-Type", "application/xml")
                .POST(HttpRequest.BodyPublishers.ofString(xml))
                .build();

        try {
            HttpResponse<String> response =
                    client.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() == 200) {
                payment.changeState(new CompletedState());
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
}