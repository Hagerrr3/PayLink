
package com.paylink.paylink.Notifications.provider;

import com.paylink.paylink.Notifications.model.Notification;
import com.paylink.paylink.Notifications.model.NotificationChannel;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class EmailProvider implements NotificationProvider {

    private final RestClient restClient;
    private final String apiKey;

    public EmailProvider(
            @Value("${RESEND_API_KEY:}") String apiKey) {

        this.restClient = RestClient.builder()
                .baseUrl("https://api.resend.com")
                .build();

        this.apiKey = apiKey;
    }

    @Override
    public NotificationChannel getChannel() {
        return NotificationChannel.EMAIL;
    }

    @Override
    public void send(Notification notification) throws Exception {

        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalStateException(
                    "Resend API key is missing");
        }

        Map<String, Object> emailData = Map.of(
                "from", "PayLink <onboarding@resend.dev>",
                "to", List.of(notification.getRecipient()),
                "subject", "PayLink Notification",
                "html", "<p>" + escapeHtml(notification.getMessage()) + "</p>"
        );

        restClient.post()
                .uri("/emails")
                .header("Authorization", "Bearer " + apiKey)
                .contentType(MediaType.APPLICATION_JSON)
                .body(emailData)
                .retrieve()
                .toBodilessEntity();

        System.out.println(
                "Email sent successfully to: "
                        + notification.getRecipient());
    }

    private String escapeHtml(String value) {
        return value
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }
}
