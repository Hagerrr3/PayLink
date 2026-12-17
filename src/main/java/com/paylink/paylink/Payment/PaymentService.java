package com.paylink.paylink.Payment;

import com.paylink.paylink.BillerIntegration.BillerAdapter;
import com.paylink.paylink.BillerIntegration.PaymentSubmissionProvider;
import com.paylink.paylink.BillerIntegration.SubmissionResult;
import com.paylink.paylink.BillerIntegration.SubmissionResult.Status;
import com.paylink.paylink.Notifications.events.PaymentCompletedEvent;
import com.paylink.paylink.Notifications.events.PaymentFailedEvent;
import com.paylink.paylink.Notifications.model.NotificationChannel;
import org.springframework.context.ApplicationEventPublisher;

@org.springframework.stereotype.Service
@org.springframework.transaction.annotation.Transactional
public class PaymentService {

  private final ApplicationEventPublisher eventPublisher;

  public PaymentService(ApplicationEventPublisher eventPublisher) {
    this.eventPublisher = eventPublisher;
  }

  public void processPayment(Payment payment, String recipient, NotificationChannel channel) {
    PaymentSubmissionProvider provider = findProvider(payment);

    // TODO: fraud check (FraudCheckService) and wallet hold. If either fails: payment.reject().
    payment.holdFunds();
    payment.submit();

    SubmissionResult result = submitToBiller(provider, payment);

    switch (result.getStatus()) {
      case COMPLETED -> {
        // TODO: capture the wallet hold.
        payment.complete();
        publish(
            new PaymentCompletedEvent(
                String.valueOf(payment.getId()),
                recipient,
                "Your payment has been completed successfully.",
                channel));
      }
      case FAILED -> {
        // TODO: release the wallet hold, then payment.refund().
        payment.fail();
        publish(
            new PaymentFailedEvent(
                String.valueOf(payment.getId()), recipient, "Your payment has failed.", channel));
      }
      case UNKNOWN -> payment.markUnknown();
      case PENDING -> {} // stays in SentToBiller until the biller's callback
    }
  }

  private PaymentSubmissionProvider findProvider(Payment payment) {
    if (!(payment instanceof BillPayment billPayment)) {
      throw new IllegalArgumentException("Only bill payments can be submitted to a biller");
    }
    BillerAdapter adapter = billPayment.getService().getBiller().getAdapter();
    if (!(adapter instanceof PaymentSubmissionProvider provider)) {
      throw new IllegalStateException("This biller does not accept submitted payments");
    }
    return provider;
  }

  private SubmissionResult submitToBiller(PaymentSubmissionProvider provider, Payment payment) {
    try {
      SubmissionResult result = provider.submit(payment.getId(), payment.getAmount());
      if (result == null) {
        return new SubmissionResult(Status.UNKNOWN, null);
      }
      return result;
    } catch (RuntimeException e) {
      return new SubmissionResult(Status.UNKNOWN, null);
    }
  }

  private void publish(Object event) {
    try {
      eventPublisher.publishEvent(event);
    } catch (RuntimeException e) {
      // A failed notification must never change the payment.
    }
  }
}
