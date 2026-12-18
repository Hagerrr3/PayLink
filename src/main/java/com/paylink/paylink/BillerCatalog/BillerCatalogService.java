package com.paylink.paylink.BillerCatalog;

import com.paylink.paylink.AccountsAndWallet.audit.AuditAction;
import com.paylink.paylink.AccountsAndWallet.audit.AuditActorType;
import com.paylink.paylink.AccountsAndWallet.audit.AuditService;
import java.util.List;
import java.util.NoSuchElementException;

@org.springframework.stereotype.Service
@org.springframework.transaction.annotation.Transactional
public class BillerCatalogService {

  private final BillerRepository repository;
  private final AuditService auditService;

  public BillerCatalogService(BillerRepository repository, AuditService auditService) {
    this.repository = repository;
    this.auditService = auditService;
  }

  // ---- US-7: browse ----

  public List<Biller> findAll() {
    return repository.findAll();
  }

  public List<Biller> findActive() {
    return repository.findAll().stream().filter(Biller::isActive).toList();
  }

  public Biller findById(Long id) {
    return repository
        .findById(id)
        .orElseThrow(() -> new NoSuchElementException("Biller " + id + " not found"));
  }

  // ---- US-6: manage (US-28: every admin action is audited with who, when and why) ----

  public void add(Biller biller, Long adminId, String reason) {
    if (biller == null) {
      throw new IllegalArgumentException("Biller is required");
    }
    if (biller.getId() != null && repository.existsById(biller.getId())) {
      throw new IllegalStateException("Biller id " + biller.getId() + " already exists");
    }
    boolean nameTaken =
        repository.findAll().stream().anyMatch(b -> b.getName().equalsIgnoreCase(biller.getName()));
    if (nameTaken) {
      throw new IllegalStateException("Biller name '" + biller.getName() + "' already exists");
    }
    validateServices(biller);
    Biller saved = repository.save(biller);
    auditService.record(
        AuditActorType.ADMIN,
        adminId,
        AuditAction.BILLER_ADDED,
        "Biller",
        saved.getId(),
        reason,
        "name=" + saved.getName());
  }

  public void update(Biller biller, Long adminId, String reason) {
    if (biller == null || biller.getId() == null || !repository.existsById(biller.getId())) {
      throw new NoSuchElementException("Biller not found");
    }
    validateServices(biller);
    repository.save(biller);
    auditService.record(
        AuditActorType.ADMIN,
        adminId,
        AuditAction.BILLER_UPDATED,
        "Biller",
        biller.getId(),
        reason,
        "name=" + biller.getName());
  }

  public void disable(Long billerId, Long adminId, String reason) {
    findById(billerId).setActive(false);
    auditService.record(
        AuditActorType.ADMIN,
        adminId,
        AuditAction.BILLER_DISABLED,
        "Biller",
        billerId,
        reason,
        "active=false");
  }

  public void disableService(Long billerId, Long serviceId, Long adminId, String reason) {
    findService(findById(billerId), serviceId).setActive(false);
    auditService.record(
        AuditActorType.ADMIN,
        adminId,
        AuditAction.SERVICE_DISABLED,
        "Service",
        serviceId,
        reason,
        "biller=" + billerId);
  }

  // ---- used by payment and inquiry: one place that enforces "disabled biller cannot be paid" ----

  public Service getPayableService(Long billerId, Long serviceId) {
    Biller biller = findById(billerId);
    if (!biller.isActive()) {
      throw new IllegalStateException("Biller " + biller.getName() + " is disabled");
    }
    Service service = findService(biller, serviceId);
    if (!service.isActive()) {
      throw new IllegalStateException("Service " + service.getName() + " is disabled");
    }
    return service;
  }

  // ---- helpers ----

  private Service findService(Biller biller, Long serviceId) {
    return biller.getServices().stream()
        .filter(s -> s.getId().equals(serviceId))
        .findFirst()
        .orElseThrow(
            () ->
                new NoSuchElementException(
                    "Service " + serviceId + " not found for biller " + biller.getName()));
  }

  private void validateServices(Biller biller) {
    if (biller.getServices() == null || biller.getServices().isEmpty()) {
      throw new IllegalArgumentException("A biller needs at least one service");
    }
    for (Service s : biller.getServices()) {
      if (s.getMinAmount() == null
          || s.getMaxAmount() == null
          || s.getMinAmount().signum() < 0
          || s.getMaxAmount().compareTo(s.getMinAmount()) < 0) {
        throw new IllegalArgumentException("Invalid min/max amounts for service " + s.getName());
      }
    }
  }
}
