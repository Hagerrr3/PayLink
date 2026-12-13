package com.paylink.paylink.Notifications.api;

import com.paylink.paylink.Notifications.model.NotificationChannel;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record CreateNotificationRequest(
    @NotBlank String recipient, @NotBlank String message, @NotNull NotificationChannel channel) {}
