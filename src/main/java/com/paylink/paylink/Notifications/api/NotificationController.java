package com.paylink.paylink.Notifications.api;

import com.paylink.paylink.Notifications.model.Notification;
import com.paylink.paylink.Notifications.service.NotificationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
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

@Tag(name = "Notifications", description = "Create, send, and retrieve payment notifications")
@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

  private final NotificationService notificationService;

  public NotificationController(NotificationService notificationService) {
    this.notificationService = notificationService;
  }

  @Operation(
      summary = "Create and send a notification",
      description =
          "Creates a notification for the specified recipient and attempts to send it through the selected channel.")
  @ApiResponses({
    @ApiResponse(responseCode = "201", description = "Notification created successfully"),
    @ApiResponse(
        responseCode = "400",
        description = "Invalid notification request or validation failed"),
    @ApiResponse(responseCode = "500", description = "Unexpected server error")
  })
  @PostMapping
  public ResponseEntity<NotificationResponse> create(
      @Valid @RequestBody CreateNotificationRequest request) {
    Notification notification =
        notificationService.createAndSend(
            request.recipient(), request.message(), request.channel());

    return ResponseEntity.created(URI.create("/api/notifications/" + notification.getId()))
        .body(NotificationResponse.from(notification));
  }

  @Operation(
      summary = "Get a notification by ID",
      description = "Retrieves the details and current delivery status of a notification.")
  @ApiResponses({
    @ApiResponse(responseCode = "200", description = "Notification found"),
    @ApiResponse(responseCode = "404", description = "Notification not found")
  })
  @GetMapping("/{id}")
  public NotificationResponse getById(
      @Parameter(description = "Unique identifier of the notification") @PathVariable UUID id) {
    try {
      return NotificationResponse.from(notificationService.getById(id));
    } catch (IllegalArgumentException exception) {
      throw new ResponseStatusException(HttpStatus.NOT_FOUND, exception.getMessage());
    }
  }
}
