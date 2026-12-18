
package com.paylink.paylink.messaging;

import static org.mockito.Mockito.verify;

import com.paylink.paylink.Notifications.events.PaymentCompletedEvent;
import com.paylink.paylink.Notifications.events.PaymentFailedEvent;
import com.paylink.paylink.Notifications.messaging.NotificationEventConsumer;
import com.paylink.paylink.Notifications.model.NotificationChannel;
import com.paylink.paylink.Notifications.service.NotificationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class NotificationEventConsumerTest {

    @Mock
    private NotificationService notificationService;

    private NotificationEventConsumer consumer;

    @BeforeEach
    void setUp() {
        consumer = new NotificationEventConsumer(notificationService);
    }

    @Test
    void shouldSendNotificationWhenPaymentIsCompleted() {
        PaymentCompletedEvent event =
                new PaymentCompletedEvent(
                        "PAY-101",
                        "test@example.com",
                        "Payment completed successfully.",
                        NotificationChannel.EMAIL);

        consumer.handlePaymentCompleted(event);

        verify(notificationService).createAndSend(
                "test@example.com",
                "Payment completed successfully.",
                NotificationChannel.EMAIL);
    }

    @Test
    void shouldSendNotificationWhenPaymentFails() {
        PaymentFailedEvent event =
                new PaymentFailedEvent(
                        "PAY-102",
                        "test@example.com",
                        "Payment has failed.",
                        NotificationChannel.EMAIL);

        consumer.handlePaymentFailed(event);

        verify(notificationService).createAndSend(
                "test@example.com",
                "Payment has failed.",
                NotificationChannel.EMAIL);
    }
}
