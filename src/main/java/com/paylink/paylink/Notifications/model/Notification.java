package com.paylink.paylink.Notifications.model;

// import jakarta.persistence.Column;
// import jakarta.persistence.Entity;
// import jakarta.persistence.EnumType;
// import jakarta.persistence.Enumerated;
// import jakarta.persistence.Id;
// import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

// @Entity
// @Table(name = "notifications")
public class Notification {

  // @Id
  private UUID id;

  // @Column(nullable = false)
  private String recipient;

  // @Column(nullable = false, columnDefinition = "text")
  private String message;

  // @Enumerated(EnumType.STRING)
  // @Column(nullable = false, length = 20)
  private NotificationChannel channel;

  // @Enumerated(EnumType.STRING)
  // @Column(nullable = false, length = 20)
  private NotificationStatus status;

  // @Column(nullable = false)
  private int attempts;

  // @Column(name = "created_at", nullable = false)
  private Instant createdAt;

  // @Column(name = "sent_at")
  private Instant sentAt;

  // @Column(name = "last_error", columnDefinition = "text")
  private String lastError;

  // protected Notification() {
  //     Required by JPA.
  // }

  public Notification(String recipient, String message, NotificationChannel channel) {
    this.id = UUID.randomUUID();
    this.recipient = recipient;
    this.message = message;
    this.channel = channel;
    this.status = NotificationStatus.PENDING;
    this.attempts = 0;
    this.createdAt = Instant.now();
  }

  public void markSent() {
    this.status = NotificationStatus.SENT;
    this.sentAt = Instant.now();
    this.lastError = null;
  }

  public void markUndelivered(String error) {
    this.status = NotificationStatus.UNDELIVERED;
    this.lastError = error;
  }

  public void setAttempts(int attempts) {
    this.attempts = attempts;
  }

  public UUID getId() {
    return id;
  }

  public String getRecipient() {
    return recipient;
  }

  public String getMessage() {
    return message;
  }

  public NotificationChannel getChannel() {
    return channel;
  }

  public NotificationStatus getStatus() {
    return status;
  }

  public int getAttempts() {
    return attempts;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }

  public Instant getSentAt() {
    return sentAt;
  }

  public String getLastError() {
    return lastError;
  }
}
