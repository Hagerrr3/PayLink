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
    public SubmissionResult submit(Payment payment) {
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