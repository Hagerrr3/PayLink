package com.paylink.paylink.Notifications.events;

import com.paylink.paylink.Notifications.model.NotificationChannel;

public record PaymentCompletedEvent(
    String paymentId, String recipient, String message, NotificationChannel channel) {}
