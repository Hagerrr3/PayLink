package com.paylink.paylink.BillerCatalog;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.paylink.paylink.AccountsAndWallet.audit.AuditAction;
import com.paylink.paylink.AccountsAndWallet.audit.AuditActorType;
import com.paylink.paylink.AccountsAndWallet.audit.AuditService;
import com.paylink.paylink.BillerIntegration.BillerAdapter;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class BillerCatalogServiceTest {

  private static final Long ADMIN_ID = 7L;
  private static final String REASON = "test reason";

  private BillerCatalogService catalog;
  private AuditService auditService;
  private final List<Biller> stored = new ArrayList<>();

  @BeforeEach
  void setUp() {
    BillerRepository repository = mock(BillerRepository.class);
    auditService = mock(AuditService.class);
    when(repository.findAll()).thenAnswer(i -> List.copyOf(stored));
    when(repository.findById(any()))
        .thenAnswer(
            i -> stored.stream().filter(b -> b.getId().equals(i.getArgument(0))).findFirst());
    when(repository.existsById(any()))
        .thenAnswer(i -> stored.stream().anyMatch(b -> b.getId().equals(i.getArgument(0))));
    when(repository.save(any()))
        .thenAnswer(
            i -> {
              Biller b = i.getArgument(0);
              stored.removeIf(x -> x.getId().equals(b.getId()));
              stored.add(b);
              return b;
            });
    catalog = new BillerCatalogService(repository, auditService);
  }

  // ---------- helpers ----------

  private static BillerAdapter adapter() {
    return mock(BillerAdapter.class);
  }

  private static Service service(Long id, String name) {
    return new Service(
        id, name, new BigDecimal("5"), new BigDecimal("10000"), List.of("meterNumber"), true);
  }

  private static Biller biller(Long id, String name, Service... services) {
    return new Biller(id, name, "ELECTRICITY", true, List.of(services), adapter());
  }

  private Biller addDefaultBiller() {
    Biller b = biller(1L, "ElectroCo", service(10L, "Electricity bill"));
    catalog.add(b, ADMIN_ID, REASON);
    return b;
  }

  // ---------- US-6: add and edit billers (admin) ----------

  // US-6: "Given a new biller, when I add it with its required fields and min and max amounts,
  // then it appears in the catalog."
  @Test
  void add_validBiller_appearsInCatalog() {
    Biller b = addDefaultBiller();

    assertEquals(1, catalog.findAll().size());
    assertSame(b, catalog.findById(1L));
  }

  // US-6: a biller is identified by its id; adding the same id twice must be rejected.
  @Test
  void add_duplicateId_isRejected() {
    addDefaultBiller();

    assertThrows(
        IllegalStateException.class,
        () -> catalog.add(biller(1L, "OtherName", service(11L, "Other")), ADMIN_ID, REASON));
    assertEquals(1, catalog.findAll().size());
  }

  // Class diagram: Biller "1" *-- "1..*" Service, so a biller without services is rejected.
  @Test
  void add_billerWithoutServices_isRejected() {
    assertThrows(
        IllegalArgumentException.class, () -> catalog.add(biller(1L, "Empty"), ADMIN_ID, REASON));
  }

  // US-6: a service needs valid min and max amounts (max not below min, min not negative).
  @Test
  void add_serviceWithInvalidAmounts_isRejected() {
    Service maxBelowMin =
        new Service(10L, "Bad", new BigDecimal("100"), new BigDecimal("50"), List.of("x"), true);
    Service negativeMin =
        new Service(11L, "Bad2", new BigDecimal("-1"), new BigDecimal("50"), List.of("x"), true);

    assertThrows(
        IllegalArgumentException.class,
        () -> catalog.add(biller(1L, "A", maxBelowMin), ADMIN_ID, REASON));
    assertThrows(
        IllegalArgumentException.class,
        () -> catalog.add(biller(2L, "B", negativeMin), ADMIN_ID, REASON));
  }

  // US-6: "add, edit and disable billers and services". Editing replaces the stored biller.
  @Test
  void update_existingBiller_replacesIt() {
    addDefaultBiller();
    Biller edited = biller(1L, "ElectroCo Renamed", service(10L, "Electricity bill"));

    catalog.update(edited, ADMIN_ID, REASON);

    assertSame(edited, catalog.findById(1L));
  }

  // ---------- US-7: browse billers (customer) ----------

  // US-7: customers browse only billers they can actually pay, so disabled ones are excluded.
  @Test
  void findActive_excludesDisabledBillers() {
    catalog.add(biller(1L, "ElectroCo", service(10L, "Electricity bill")), ADMIN_ID, REASON);
    catalog.add(biller(2L, "AquaCo", service(20L, "Water bill")), ADMIN_ID, REASON);

    catalog.disable(2L, ADMIN_ID, REASON);

    List<Biller> active = catalog.findActive();
    assertEquals(1, active.size());
    assertEquals("ElectroCo", active.get(0).getName());
  }

  // US-7: "when the screen opens, then it asks for the meter number" so the required fields
  // of the service must be available through the catalog.
  @Test
  void findById_exposesServiceRequiredFields() {
    addDefaultBiller();

    Service s = catalog.findById(1L).getServices().get(0);

    assertEquals(List.of("meterNumber"), s.getRequiredFields());
  }

  // ---------- US-6: disabled biller cannot be paid ----------

  // US-9: an active biller with an active service is payable, and the returned service
  // points back to its biller (the payment flow uses service.getBiller().getAdapter()).
  @Test
  void getPayableService_activeBillerAndService_returnsService() {
    Biller b = addDefaultBiller();

    Service s = catalog.getPayableService(1L, 10L);

    assertEquals(10L, s.getId());
    assertSame(b, s.getBiller());
  }

  // US-6: "Given a biller is disabled, when a customer tries to pay it, then the payment is
  // rejected with a clear reason." (hard case: "Disabled biller cannot be paid")
  @Test
  void getPayableService_disabledBiller_throws() {
    addDefaultBiller();
    catalog.disable(1L, ADMIN_ID, REASON);

    IllegalStateException ex =
        assertThrows(IllegalStateException.class, () -> catalog.getPayableService(1L, 10L));
    assertTrue(ex.getMessage().contains("ElectroCo")); // clear reason names the biller
  }

  // US-6: "disable billers and services". A disabled service is not payable, while the
  // other services of the same biller still are.
  @Test
  void getPayableService_disabledService_throwsButSiblingStillWorks() {
    catalog.add(
        biller(1L, "ElectroCo", service(10L, "Electricity bill"), service(11L, "Meter fee")),
        ADMIN_ID,
        REASON);

    catalog.disableService(1L, 10L, ADMIN_ID, REASON);

    assertThrows(IllegalStateException.class, () -> catalog.getPayableService(1L, 10L));
    assertEquals(11L, catalog.getPayableService(1L, 11L).getId());
  }

  // US-6: paying an unknown biller must fail with a clear error.
  // PaymentService catches NoSuchElementException and rejects the payment.
  @Test
  void getPayableService_unknownBiller_throws() {
    assertThrows(NoSuchElementException.class, () -> catalog.getPayableService(99L, 10L));
  }

  // ---------- US-28: every admin action is audited (who, when and why) ----------

  // US-28: "Given any money movement or admin action, when it happens, then an audit record
  // stores who, when and why." Adding a biller.
  @Test
  void add_writesAnAuditRecord() {
    addDefaultBiller();

    verify(auditService)
        .record(
            eq(AuditActorType.ADMIN),
            eq(ADMIN_ID),
            eq(AuditAction.BILLER_ADDED),
            eq("Biller"),
            eq(1L),
            eq(REASON),
            any());
  }

  // US-28: editing a biller is audited.
  @Test
  void update_writesAnAuditRecord() {
    addDefaultBiller();

    catalog.update(
        biller(1L, "ElectroCo Renamed", service(10L, "Electricity bill")), ADMIN_ID, REASON);

    verify(auditService)
        .record(
            eq(AuditActorType.ADMIN),
            eq(ADMIN_ID),
            eq(AuditAction.BILLER_UPDATED),
            eq("Biller"),
            eq(1L),
            eq(REASON),
            any());
  }

  // US-28: disabling a biller is audited.
  @Test
  void disable_writesAnAuditRecord() {
    addDefaultBiller();

    catalog.disable(1L, ADMIN_ID, REASON);

    verify(auditService)
        .record(
            eq(AuditActorType.ADMIN),
            eq(ADMIN_ID),
            eq(AuditAction.BILLER_DISABLED),
            eq("Biller"),
            eq(1L),
            eq(REASON),
            any());
  }

  // US-28: disabling a service is audited.
  @Test
  void disableService_writesAnAuditRecord() {
    addDefaultBiller();

    catalog.disableService(1L, 10L, ADMIN_ID, REASON);

    verify(auditService)
        .record(
            eq(AuditActorType.ADMIN),
            eq(ADMIN_ID),
            eq(AuditAction.SERVICE_DISABLED),
            eq("Service"),
            eq(10L),
            eq(REASON),
            any());
  }
}
