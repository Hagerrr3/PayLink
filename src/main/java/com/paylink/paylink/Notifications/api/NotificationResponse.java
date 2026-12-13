package com.paylink.paylink.Notifications.api;

import com.paylink.paylink.Notifications.model.Notification;
import com.paylink.paylink.Notifications.model.NotificationChannel;
import com.paylink.paylink.Notifications.model.NotificationStatus;
import java.time.Instant;
import java.util.UUID;

public record NotificationResponse(
    UUID id,
    String recipient,
    String message,
    NotificationChannel channel,
    NotificationStatus status,
    int attempts,
    Instant createdAt,
    Instant sentAt,
    String lastError) {

  public static NotificationResponse from(Notification notification) {
    return new NotificationResponse(
        notification.getId(),
        notification.getRecipient(),
        notification.getMessage(),
        notification.getChannel(),
        notification.getStatus(),
        notification.getAttempts(),
        notification.getCreatedAt(),
        notification.getSentAt(),
        notification.getLastError());
  }
}
