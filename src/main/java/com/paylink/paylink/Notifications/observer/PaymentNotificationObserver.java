
package com.paylink.paylink.Notifications.observer;

import com.paylink.paylink.Notifications.events.PaymentCompletedEvent;
import com.paylink.paylink.Notifications.events.PaymentFailedEvent;
import com.paylink.paylink.Notifications.messaging.NotificationEventPublisher;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class PaymentNotificationObserver {

    private final NotificationEventPublisher eventPublisher;

    public PaymentNotificationObserver(NotificationEventPublisher eventPublisher) {
        this.eventPublisher = eventPublisher;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onPaymentCompleted(PaymentCompletedEvent event) {
        eventPublisher.publish(event);
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onPaymentFailed(PaymentFailedEvent event) {
        eventPublisher.publish(event);
    }
}
