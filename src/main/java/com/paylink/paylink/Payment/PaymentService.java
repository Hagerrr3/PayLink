package com.paylink.paylink.Payment;

import com.paylink.paylink.BillerIntegration.PaymentSubmissionProvider;
import com.paylink.paylink.Notifications.events.PaymentCompletedEvent;
import com.paylink.paylink.Notifications.events.PaymentFailedEvent;
import com.paylink.paylink.Notifications.model.NotificationChannel;
import com.paylink.paylink.Payment.State.CompletedState;
import com.paylink.paylink.Payment.State.FailedState;
import com.paylink.paylink.Payment.State.FundsHeldState;
import com.paylink.paylink.Payment.State.SubmittedState;
import com.paylink.paylink.Payment.State.UnknownState;
import org.springframework.context.ApplicationEventPublisher;

@org.springframework.stereotype.Service
@org.springframework.transaction.annotation.Transactional
public class PaymentService {

  private final PaymentSubmissionProvider paymentSubmissionProvider;
  private final ApplicationEventPublisher eventPublisher;

  public PaymentService(
      PaymentSubmissionProvider paymentSubmissionProvider,
      ApplicationEventPublisher eventPublisher) {

    this.paymentSubmissionProvider = paymentSubmissionProvider;
    this.eventPublisher = eventPublisher;
  }

  public void processPayment(Payment payment, String recipient, NotificationChannel channel) {

    // Temporary: represent the funds-held stage.
    // Actual wallet hold will be implemented later.
    payment.changeState(new FundsHeldState());

    payment.changeState(new SubmittedState());

    try {
      String receipt = paymentSubmissionProvider.submit(payment);

      if (receipt == null) {
        payment.changeState(new FailedState());

        eventPublisher.publishEvent(
            new PaymentFailedEvent(
                String.valueOf(payment.getId()), recipient, "Your payment has failed.", channel));

        return;
      }

      payment.changeState(new CompletedState());

      eventPublisher.publishEvent(
          new PaymentCompletedEvent(
              String.valueOf(payment.getId()),
              recipient,
              "Your payment has been completed successfully.",
              channel));

    } catch (RuntimeException exception) {
      payment.changeState(new UnknownState());
    }
  }
}
