package com.paylink.paylink.Notifications.events;

import com.paylink.paylink.Notifications.model.NotificationChannel;

public record PaymentFailedEvent(
    String paymentId, String recipient, String message, NotificationChannel channel) {}
