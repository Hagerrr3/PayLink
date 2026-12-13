package com.paylink.paylink.Notifications.api;

import com.paylink.paylink.Notifications.model.Notification;
import com.paylink.paylink.Notifications.service.NotificationService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

  private final NotificationService notificationService;

  public NotificationController(NotificationService notificationService) {
    this.notificationService = notificationService;
  }

  @PostMapping
  public ResponseEntity<NotificationResponse> create(
      @Valid @RequestBody CreateNotificationRequest request) {
    Notification notification =
        notificationService.createAndSend(
            request.recipient(), request.message(), request.channel());

    return ResponseEntity.created(URI.create("/api/notifications/" + notification.getId()))
        .body(NotificationResponse.from(notification));
  }

  @GetMapping("/{id}")
  public NotificationResponse getById(@PathVariable UUID id) {
    try {
      return NotificationResponse.from(notificationService.getById(id));
    } catch (IllegalArgumentException exception) {
      throw new ResponseStatusException(HttpStatus.NOT_FOUND, exception.getMessage());
    }
  }
}
