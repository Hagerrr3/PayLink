
package com.paylink.paylink.Notifications.provider;

import com.paylink.paylink.Notifications.model.Notification;
import com.paylink.paylink.Notifications.model.NotificationChannel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class PushProvider implements NotificationProvider {

    private static final Logger log =
            LoggerFactory.getLogger(PushProvider.class);

    @Override
    public NotificationChannel getChannel() {
        return NotificationChannel.PUSH;
    }

    @Override
    public void send(Notification notification) {
        log.info("Push notification sent to {}: {}",
                notification.getRecipient(),
                notification.getMessage());
    }
}
