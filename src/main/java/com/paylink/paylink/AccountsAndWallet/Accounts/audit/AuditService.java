package com.paylink.paylink.AccountsAndWallet.Accounts.audit;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * FR-25: every money movement and admin action is written to the audit log in the same transaction.
 */
@Service
public class AuditService {

  private final AuditLogRepository repository;

  public AuditService(AuditLogRepository repository) {
    this.repository = repository;
  }

  /**
   * General form: any actor (customer, agent, staff or system), with a reason and optional details.
   */
  @Transactional
  public void record(
      AuditActorType actorType,
      Long actorId,
      AuditAction action,
      String entityType,
      Long entityId,
      String reason,
      String details) {
    repository.save(
        new AuditLog(actorType, actorId, action, entityType, entityId, reason, details));
  }

  /**
   * Convenience for staff actions (block, unblock, create account). The last argument is the "why"
   * and is stored in the reason column. Kept so existing callers do not need to change.
   */
  @Transactional
  public void record(
      Long staffId, AuditAction action, String entityType, Long entityId, String reason) {
    record(AuditActorType.STAFF, staffId, action, entityType, entityId, reason, null);
  }
}
