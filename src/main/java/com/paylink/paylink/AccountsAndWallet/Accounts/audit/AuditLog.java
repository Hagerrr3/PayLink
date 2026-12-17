package com.paylink.paylink.AccountsAndWallet.Accounts.audit;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

/**
 * ERD entity "AuditLog": who (actorType + actorId), when (createdAt), what (action, entity) and why
 * (reason). actorId is a plain column with no foreign key because it points to customers, agents or
 * staff_users depending on actorType; it is null only for SYSTEM actions.
 */
@Entity
@Table(name = "audit_logs")
public class AuditLog {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  @Column(name = "audit_id")
  private Long id;

  @Enumerated(EnumType.STRING)
  @Column(name = "actor_type", nullable = false)
  private AuditActorType actorType;

  @Column(name = "actor_id")
  private Long actorId;

  @Enumerated(EnumType.STRING)
  @Column(name = "action", nullable = false)
  private AuditAction action;

  @Column(name = "entity_type", nullable = false)
  private String entityType;

  @Column(name = "entity_id")
  private Long entityId;

  @Column(name = "reason", length = 1000)
  private String reason;

  @Column(name = "details", columnDefinition = "text")
  private String details;

  @Column(name = "created_at", nullable = false, updatable = false)
  private LocalDateTime createdAt;

  protected AuditLog() {
    // required by JPA
  }

  public AuditLog(
      AuditActorType actorType,
      Long actorId,
      AuditAction action,
      String entityType,
      Long entityId,
      String reason,
      String details) {
    if (actorType == null || action == null || entityType == null) {
      throw new IllegalArgumentException("actorType, action and entityType are required");
    }
    // Mirrors the database CHECK so a mistake fails here with a clear message.
    if (actorType != AuditActorType.SYSTEM && actorId == null) {
      throw new IllegalArgumentException("actorId is required unless the actor is SYSTEM");
    }
    this.actorType = actorType;
    this.actorId = actorId;
    this.action = action;
    this.entityType = entityType;
    this.entityId = entityId;
    this.reason = reason;
    this.details = details;
    this.createdAt = LocalDateTime.now();
  }

  public Long getId() {
    return id;
  }

  public AuditActorType getActorType() {
    return actorType;
  }

  public Long getActorId() {
    return actorId;
  }

  public AuditAction getAction() {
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

  public String getDetails() {
    return details;
  }

  public LocalDateTime getCreatedAt() {
    return createdAt;
  }
}
