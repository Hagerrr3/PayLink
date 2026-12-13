package com.paylink.paylink.AccountsAndWallet.audit;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** FR-25: every admin/staff action is written to the audit log in the same transaction as the action itself. */
@Service
public class AuditService {

    private final AuditLogRepository repository;

    public AuditService(AuditLogRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public void record(Long staffId, AuditAction action, String entityType, Long entityId, String details) {
        repository.save(new AuditLog(staffId, action, entityType, entityId, details));
    }
}
