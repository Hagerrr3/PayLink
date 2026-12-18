
package com.paylink.paylink.Payment;

import static org.mockito.Mockito.verify;

import com.paylink.paylink.Notifications.events.PaymentCompletedEvent;
import com.paylink.paylink.Notifications.events.PaymentFailedEvent;
import com.paylink.paylink.Notifications.messaging.NotificationEventPublisher;
import com.paylink.paylink.Notifications.model.NotificationChannel;
import com.paylink.paylink.Notifications.observer.PaymentNotificationObserver;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class PaymentNotificationObserverTest {

    @Mock
    private NotificationEventPublisher eventPublisher;

    private PaymentNotificationObserver observer;

    @BeforeEach
    void setUp() {
        observer = new PaymentNotificationObserver(eventPublisher);
    }

    @Test
    void shouldPublishEventWhenPaymentIsCompleted() {

        PaymentCompletedEvent event =
                new PaymentCompletedEvent(
                        "PAY-101",
                        "test@example.com",
                        "Payment completed successfully.",
                        NotificationChannel.EMAIL);

        observer.onPaymentCompleted(event);

        verify(eventPublisher).publish(event);
    }

    @Test
    void shouldPublishEventWhenPaymentFails() {

        PaymentFailedEvent event =
                new PaymentFailedEvent(
                        "PAY-102",
                        "test@example.com",
                        "Payment has failed.",
                        NotificationChannel.EMAIL);

        observer.onPaymentFailed(event);

        verify(eventPublisher).publish(event);
    }
}
