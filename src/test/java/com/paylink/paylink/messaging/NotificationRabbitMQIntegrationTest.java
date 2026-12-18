
package com.paylink.paylink.messaging;

import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;

import com.paylink.paylink.Notifications.events.PaymentCompletedEvent;
import com.paylink.paylink.Notifications.events.PaymentFailedEvent;
import com.paylink.paylink.Notifications.messaging.NotificationEventPublisher;
import com.paylink.paylink.Notifications.model.NotificationChannel;
import com.paylink.paylink.Notifications.service.NotificationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@SpringBootTest
class NotificationRabbitMQIntegrationTest {

    @Autowired
    private NotificationEventPublisher publisher;

    @MockitoBean
    private NotificationService notificationService;

    @Test
    void shouldDeliverCompletedEventThroughRabbitMQ() {
        PaymentCompletedEvent event =
                new PaymentCompletedEvent(
                        "PAY-101",
                        "test@example.com",
                        "Payment completed successfully.",
                        NotificationChannel.EMAIL);

        publisher.publish(event);

        verify(notificationService, timeout(5000))
                .createAndSend(
                        "test@example.com",
                        "Payment completed successfully.",
                        NotificationChannel.EMAIL);
    }

    @Test
    void shouldDeliverFailedEventThroughRabbitMQ() {
        PaymentFailedEvent event =
                new PaymentFailedEvent(
                        "PAY-102",
                        "test@example.com",
                        "Payment has failed.",
                        NotificationChannel.EMAIL);

        publisher.publish(event);

        verify(notificationService, timeout(5000))
                .createAndSend(
                        "test@example.com",
                        "Payment has failed.",
                        NotificationChannel.EMAIL);
    }
}
