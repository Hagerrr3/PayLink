package com.paylink.paylink.Notifications.command;

import com.paylink.paylink.Notifications.model.Notification;
import com.paylink.paylink.Notifications.provider.NotificationProvider;
import com.paylink.paylink.Notifications.repository.NotificationRepository;

public class SendNotificationCommand implements NotificationCommand {

  public static final int MAX_ATTEMPTS = 4;

  private final Notification notification;
  private final NotificationRepository repository;
  private final NotificationProvider provider;

  public SendNotificationCommand(
      Notification notification, NotificationRepository repository, NotificationProvider provider) {
    this.notification = notification;
    this.repository = repository;
    this.provider = provider;
  }

  @Override
  public void execute() {
    String lastError = "Unknown delivery error";

    for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
      notification.setAttempts(attempt);

      try {
        provider.send(notification);
        notification.markSent();
        repository.save(notification);
        return;
      } catch (Exception exception) {
        lastError =
            exception.getMessage() == null
                ? exception.getClass().getSimpleName()
                : exception.getMessage();

        if (attempt == MAX_ATTEMPTS) {
          notification.markUndelivered(lastError);
        }

        repository.save(notification);
      }
    }
  }
}
