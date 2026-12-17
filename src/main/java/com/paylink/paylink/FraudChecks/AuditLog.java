package com.paylink.paylink.FraudChecks;

import java.time.LocalDateTime;

public class AuditLog {
  private Long id;
  private String actorType;
  private Long actorId;
  private String action;
  private String entityType;
  private Long entityId;
  private String reason;
  private LocalDateTime createdAt;

  public AuditLog(
      Long id,
      String actorType,
      Long actorId,
      String action,
      String entityType,
      Long entityId,
      String reason) {
    this.id = id;
    this.actorType = actorType;
    this.actorId = actorId;
    this.action = action;
    this.entityType = entityType;
    this.entityId = entityId;
    this.reason = reason;
    this.createdAt = LocalDateTime.now();
  }

  public Long getId() {
    return id;
  }

  public String getActorType() {
    return actorType;
  }

  public Long getActorId() {
    return actorId;
  }

  public String getAction() {
    return action;
  }

  public String getEntityType() {
    return entityType;
  }

  public Long getEntityId() {
    return entityId;
  }

  public String getReason() {
    return reason;
  }

  public LocalDateTime getCreatedAt() {
    return createdAt;
  }
}
