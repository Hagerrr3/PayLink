package com.paylink.paylink.Payment;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.paylink.paylink.BillerIntegration.PaymentSubmissionProvider;
import com.paylink.paylink.BillerIntegration.SubmissionResult;
import com.paylink.paylink.Notifications.events.PaymentCompletedEvent;
import com.paylink.paylink.Notifications.events.PaymentFailedEvent;
import com.paylink.paylink.Notifications.model.NotificationChannel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {

  @Mock private PaymentSubmissionProvider paymentSubmissionProvider;

  @Mock private ApplicationEventPublisher eventPublisher;

  @Mock private Payment payment;

  private PaymentService paymentService;

  @BeforeEach
  void setUp() {
    paymentService = new PaymentService(paymentSubmissionProvider, eventPublisher);
  }

  @Test
  void shouldPublishCompletedEventWhenPaymentSucceeds() {
    when(payment.getId()).thenReturn(1L);
    when(paymentSubmissionProvider.submit(payment))
        .thenReturn(new SubmissionResult(SubmissionResult.Status.COMPLETED, "RECEIPT-123"));

    paymentService.processPayment(payment, "test@example.com", NotificationChannel.EMAIL);

    verify(eventPublisher).publishEvent(any(PaymentCompletedEvent.class));
    verify(eventPublisher, never()).publishEvent(any(PaymentFailedEvent.class));
  }

  @Test
  void shouldPublishFailedEventWhenPaymentFails() {
    when(payment.getId()).thenReturn(2L);
    when(paymentSubmissionProvider.submit(payment)).thenReturn(null);

    paymentService.processPayment(payment, "test@example.com", NotificationChannel.EMAIL);

    verify(eventPublisher).publishEvent(any(PaymentFailedEvent.class));
    verify(eventPublisher, never()).publishEvent(any(PaymentCompletedEvent.class));
  }

  @Test
  void shouldNotPublishFailureEventWhenPaymentResultIsUnknown() {
    when(paymentSubmissionProvider.submit(payment))
        .thenThrow(new RuntimeException("Connection timeout"));

    paymentService.processPayment(payment, "test@example.com", NotificationChannel.EMAIL);

    verify(eventPublisher, never()).publishEvent(any(PaymentFailedEvent.class));
    verify(eventPublisher, never()).publishEvent(any(PaymentCompletedEvent.class));
  }
}
