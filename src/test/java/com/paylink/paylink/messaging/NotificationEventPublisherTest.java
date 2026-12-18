package com.paylink.paylink.messaging;
import com.paylink.paylink.Notifications.messaging.NotificationEventPublisher;
import com.paylink.paylink.Notifications.messaging.RabbitMQConfig;
import static org.mockito.Mockito.verify;

import com.paylink.paylink.Notifications.events.PaymentCompletedEvent;
import com.paylink.paylink.Notifications.events.PaymentFailedEvent;
import com.paylink.paylink.Notifications.model.NotificationChannel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

@ExtendWith(MockitoExtension.class)
class NotificationEventPublisherTest {

    @Mock
    private RabbitTemplate rabbitTemplate;

    private NotificationEventPublisher publisher;

    @BeforeEach
    void setUp() {
        publisher = new NotificationEventPublisher(rabbitTemplate);
    }

    @Test
    void shouldPublishCompletedEventToCompletedQueue() {
        PaymentCompletedEvent event =
                new PaymentCompletedEvent(
                        "PAY-101",
                        "test@example.com",
                        "Payment completed successfully.",
                        NotificationChannel.EMAIL);

        publisher.publish(event);

        verify(rabbitTemplate).convertAndSend(
                RabbitMQConfig.PAYMENT_COMPLETED_QUEUE, event);
    }

    @Test
    void shouldPublishFailedEventToFailedQueue() {
        PaymentFailedEvent event =
                new PaymentFailedEvent(
                        "PAY-102",
                        "test@example.com",
                        "Payment has failed.",
                        NotificationChannel.EMAIL);

        publisher.publish(event);

        verify(rabbitTemplate).convertAndSend(
                RabbitMQConfig.PAYMENT_FAILED_QUEUE, event);
    }
}


