package com.paylink.paylink.Notifications.observer;

import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import com.paylink.paylink.BillerIntegration.PaymentSubmissionProvider;
import com.paylink.paylink.Notifications.events.PaymentCompletedEvent;
import com.paylink.paylink.Notifications.events.PaymentFailedEvent;
import com.paylink.paylink.Notifications.model.NotificationChannel;
import com.paylink.paylink.Notifications.service.NotificationService;
import com.paylink.paylink.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.support.TransactionTemplate;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class PaymentEventIntegrationTest {

  @MockitoBean private PaymentSubmissionProvider paymentSubmissionProvider;

  @Autowired private ApplicationEventPublisher eventPublisher;

  @Autowired private TransactionTemplate transactionTemplate;

  @MockitoBean private NotificationService notificationService;

  @Test
  void shouldNotifyAfterPaymentCompletedEventIsCommitted() {

    PaymentCompletedEvent event =
        new PaymentCompletedEvent(
            "PAY-101",
            "test@example.com",
            "Payment completed successfully.",
            NotificationChannel.EMAIL);

    transactionTemplate.executeWithoutResult(
        status -> {
          eventPublisher.publishEvent(event);
        });

    verify(notificationService, times(1))
        .createAndSend(
            "test@example.com", "Payment completed successfully.", NotificationChannel.EMAIL);
  }

  @Test
  void shouldNotifyAfterPaymentFailedEventIsCommitted() {

    PaymentFailedEvent event =
        new PaymentFailedEvent(
            "PAY-102", "test@example.com", "Payment has failed.", NotificationChannel.EMAIL);

    transactionTemplate.executeWithoutResult(
        status -> {
          eventPublisher.publishEvent(event);
        });

    verify(notificationService, times(1))
        .createAndSend("test@example.com", "Payment has failed.", NotificationChannel.EMAIL);
  }
}
