package com.paylink.paylink.Payment;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.paylink.paylink.AccountsAndWallet.Accounts.domain.Customer;
import com.paylink.paylink.AccountsAndWallet.Accounts.repository.CustomerRepository;
import com.paylink.paylink.AccountsAndWallet.Wallet.domain.Hold;
import com.paylink.paylink.AccountsAndWallet.Wallet.domain.Wallet;
import com.paylink.paylink.AccountsAndWallet.Wallet.service.WalletService;
import com.paylink.paylink.BillerCatalog.Biller;
import com.paylink.paylink.BillerCatalog.BillerCatalogService;
import com.paylink.paylink.BillerCatalog.Service;
import com.paylink.paylink.BillerIntegration.AquaCoAdapter;
import com.paylink.paylink.BillerIntegration.BillerAdapter;
import com.paylink.paylink.BillerIntegration.ElectroCoAdapter;
import com.paylink.paylink.BillerIntegration.SubmissionResult;
import com.paylink.paylink.BillerIntegration.SubmissionResult.Status;
import com.paylink.paylink.FeesAndCommissions.service.CommissionService;
import com.paylink.paylink.FeesAndCommissions.service.FeeCalculationService;
import com.paylink.paylink.FraudChecks.FraudCheckService;
import com.paylink.paylink.Notifications.events.PaymentCompletedEvent;
import com.paylink.paylink.Notifications.events.PaymentFailedEvent;
import com.paylink.paylink.Notifications.model.NotificationChannel;
import com.paylink.paylink.Payment.State.CompletedState;
import com.paylink.paylink.Payment.State.RefundedState;
import com.paylink.paylink.Payment.State.RejectedState;
import com.paylink.paylink.Payment.State.SubmittedState;
import com.paylink.paylink.Payment.State.UnknownState;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;

class PaymentServiceTest {

  private final ApplicationEventPublisher eventPublisher = mock(ApplicationEventPublisher.class);
  private final ElectroCoAdapter adapter = mock(ElectroCoAdapter.class);
  private final FeeCalculationService feeCalculationService = mock(FeeCalculationService.class);
  private final BillerCatalogService catalog = mock(BillerCatalogService.class);
  private final WalletService walletService = mock(WalletService.class);
  private final FraudCheckService fraudCheckService = mock(FraudCheckService.class);
  private final PaymentRepository paymentRepository = mock(PaymentRepository.class);
  private final CustomerRepository customerRepository = mock(CustomerRepository.class);
  private PaymentService paymentService;
  private final CommissionService commissionService = mock(CommissionService.class);

  @BeforeEach
  void setUp() {
    paymentService =
        new PaymentService(
            eventPublisher,
            catalog,
            walletService,
            fraudCheckService,
            paymentRepository,
            customerRepository,
            feeCalculationService,
            commissionService);
    // a mock returns false by default, which would reject every payment
    when(fraudCheckService.validate(any(), any())).thenReturn(true);
    when(walletService.placeHold(any(), any(), any())).thenReturn(mock(Hold.class));
  }

  // A payment that was sent to the biller and is waiting for the TopUpNet callback.
  private PaymentRecord waitingForCallback() {
    PaymentRecord record =
        new PaymentRecord(
            1L,
            10L,
            "M1",
            new BigDecimal("350.00"),
            new BigDecimal("2.50"),
            new BigDecimal("352.50"),
            "key-1");
    record.setStatus("SENT_TO_BILLER");
    Service service =
        new Service(
            10L,
            "Top up",
            new BigDecimal("5"),
            new BigDecimal("10000"),
            List.of("phoneNumber"),
            true);
    Biller biller = new Biller(1L, "TopUpNet", "MOBILE", true, List.of(service), adapter);
    when(catalog.findAll()).thenReturn(List.of(biller));
    when(paymentRepository.findByIdForUpdate(any())).thenReturn(Optional.of(record));
    Customer customer = mock(Customer.class);
    when(customer.getPhoneNumber()).thenReturn("01012345678");
    when(customerRepository.findById(any())).thenReturn(Optional.of(customer));
    when(walletService.getByCustomerId(any())).thenReturn(mock(Wallet.class));
    when(walletService.getHoldByPaymentId(any())).thenReturn(mock(Hold.class));
    return record;
  }

  private BillPayment newPayment(BillerAdapter billerAdapter) {
    Service service =
        new Service(
            1L,
            "Electricity",
            new BigDecimal("5"),
            new BigDecimal("10000"),
            List.of("meterNumber"),
            true);
    new Biller(1L, "Biller", "ELECTRICITY", true, List.of(service), billerAdapter);
    return new BillPayment(
        1L,
        new BigDecimal("350.00"),
        new BigDecimal("2.50"),
        mock(Customer.class),
        mock(Wallet.class),
        "METER-1",
        service);
  }

  private void process(BillPayment payment) {
    paymentService.processPayment(payment, "test@example.com", NotificationChannel.EMAIL);
  }

  private Object publishedEvent() {
    ArgumentCaptor<Object> captor = ArgumentCaptor.forClass(Object.class);
    verify(eventPublisher).publishEvent(captor.capture());
    return captor.getValue();
  }

  // Requirement: US-9 (FR-9 - Pay a bill: on confirmation, the payment is Completed) & US-29 (FR-22
  // - Notifications on completion)
  @Test
  void aConfirmedPaymentIsCompletedAndTheCustomerIsNotified() {
    BillPayment payment = newPayment(adapter);
    when(adapter.submit(any(), any())).thenReturn(new SubmissionResult(Status.COMPLETED, "REF-1"));

    process(payment);

    assertInstanceOf(CompletedState.class, payment.getCurrentState());
    assertInstanceOf(PaymentCompletedEvent.class, publishedEvent());
  }

  // Requirement: Hard Case 3 (FR-12, FR-22), US-12 (FR-12 - Hold and release funds: biller refuses,
  // payment becomes Failed then Refunded), US-17 (Biller refusal), & US-29 (FR-22 - Notifications
  // on failure)
  @Test
  void aRefusedPaymentIsRefundedAndTheCustomerIsNotified() {
    BillPayment payment = newPayment(adapter);
    when(adapter.submit(any(), any())).thenReturn(new SubmissionResult(Status.FAILED, null));

    process(payment);

    assertInstanceOf(RefundedState.class, payment.getCurrentState());
    assertInstanceOf(PaymentFailedEvent.class, publishedEvent());
    verify(walletService).releaseHold(any());
  }

  // Requirement: Hard Case 2 (FR-13 - ElectroCo takes 12 s to answer), US-13 (FR-13 - Timeout
  // becomes Unknown, never refunded automatically), & D-8
  @Test
  void aTimeoutLeavesThePaymentUnknownAndNothingIsRefunded() {
    BillPayment payment = newPayment(adapter);
    when(adapter.submit(any(), any())).thenReturn(new SubmissionResult(Status.UNKNOWN, null));

    process(payment);

    assertInstanceOf(UnknownState.class, payment.getCurrentState());
    verify(eventPublisher, never()).publishEvent(any(Object.class));
  }

  // Requirement: US-15 (FR-14 - Async callbacks: TopUpNet async flow awaiting callback) & US-16
  // (FR-15 - Multiple biller formats: TopUpNet async)
  @Test
  void anAsyncBillerPaymentWaitsForItsCallback() {
    BillPayment payment = newPayment(adapter);
    when(adapter.submit(any(), any())).thenReturn(new SubmissionResult(Status.PENDING, "TOPUP-9"));

    process(payment);

    assertInstanceOf(SubmittedState.class, payment.getCurrentState());
    verify(eventPublisher, never()).publishEvent(any(Object.class));
  }

  // Requirement: Section 1 (Failed notifications - payment must still complete) & US-29 (FR-23 -
  // SMS provider down: payment still completes)
  @Test
  void aFailedNotificationNeverChangesTheCompletedPayment() {
    BillPayment payment = newPayment(adapter);
    when(adapter.submit(any(), any())).thenReturn(new SubmissionResult(Status.COMPLETED, "REF-1"));
    doThrow(new RuntimeException("SMS provider down"))
        .when(eventPublisher)
        .publishEvent(any(Object.class));

    assertDoesNotThrow(() -> process(payment));

    assertInstanceOf(CompletedState.class, payment.getCurrentState());
  }

  // Requirement: US-16 (FR-15 - Multiple biller formats), US-18 (Biller outage isolation), & US-19
  // / Hard Case 8 (NFR-4 - Modifiability)
  @Test
  void aPaymentIsSubmittedToItsOwnBillersAdapterOnly() {
    AquaCoAdapter otherAdapter = mock(AquaCoAdapter.class);
    BillPayment payment = newPayment(adapter);
    newPayment(otherAdapter);
    when(adapter.submit(any(), any())).thenReturn(new SubmissionResult(Status.COMPLETED, "REF-1"));

    process(payment);

    verify(adapter).submit(payment.getId(), payment.getAmount());
    verify(otherAdapter, never()).submit(payment.getId(), payment.getAmount());
  }

  // Requirement: US-22 (FR-18 - Payments rejected with a clear reason) & US-23 (FR-19 - Velocity
  // rule): a payment rejected by the fraud checks ends Rejected, carries a reason and is never
  // sent to the biller.
  @Test
  void aPaymentRejectedByTheFraudChecksCarriesAReasonAndIsNotSubmitted() {
    BillPayment payment = newPayment(adapter);
    when(fraudCheckService.validate(any(), any())).thenReturn(false);

    String reason = paymentService.processPayment(payment, "1", NotificationChannel.SMS);

    assertInstanceOf(RejectedState.class, payment.getCurrentState());
    assertNotNull(reason);
    verify(adapter, never()).submit(any(), any());
  }

  // Requirement: US-10 (FR-10 - No double charge): the same Idempotency-Key returns the original
  // payment and creates no second one.
  @Test
  void theSameIdempotencyKeyReturnsTheOriginalPaymentAndSavesNothingNew() {
    PaymentRecord original =
        new PaymentRecord(
            1L,
            10L,
            "M1",
            new BigDecimal("350.00"),
            BigDecimal.ZERO,
            new BigDecimal("350.00"),
            "key-1");
    when(paymentRepository.findByCustomerIdAndIdempotencyKey(1L, "key-1"))
        .thenReturn(Optional.of(original));

    PaymentRecord result =
        paymentService.pay(
            "key-1",
            new PaymentController.PayRequest(1L, 1L, 10L, "M1", new BigDecimal("350"), null));
    verify(paymentRepository, never()).saveAndFlush(any());
  }

  // Requirement: Hard Case 6, US-15 (FR-14 - Async callbacks): TopUpNet may send the same
  // callback twice; the second one is ignored (one capture, one notification).
  @Test
  void aDuplicateTopUpNetCallbackIsIgnored() {
    PaymentRecord record = waitingForCallback();
    String callback = "{\"paymentId\":5,\"status\":\"success\"}";

    paymentService.handleCallback(callback);
    assertDoesNotThrow(() -> paymentService.handleCallback(callback));

    assertEquals("COMPLETED", record.getStatus());
    verify(walletService, times(1)).captureHold(any());
    verify(eventPublisher, times(1)).publishEvent(any(Object.class));
  }

  // Requirement: US-12 (FR-12), US-15 (FR-14): a "failed" callback releases the hold.
  @Test
  void aFailedTopUpNetCallbackReleasesTheHoldAndRefunds() {
    PaymentRecord record = waitingForCallback();

    paymentService.handleCallback("{\"paymentId\":5,\"status\":\"failed\"}");

    assertEquals("REFUNDED", record.getStatus());
    verify(walletService).releaseHold(any());
    verify(walletService, never()).captureHold(any());
  }

  // Requirement: US-13 (FR-13), D-8: an Unknown payment is re-queried 1, 5 and 15 minutes after
  // it became Unknown, and is never refunded automatically.
  @Test
  void anUnknownPaymentIsRequeriedAt1Then5Then15MinutesAndNeverRefunded() {
    PaymentRecord record = waitingForCallback();
    LocalDateTime firstRetry = LocalDateTime.of(2026, 1, 1, 12, 1); // 1 minute after Unknown
    record.setStatus("UNKNOWN");
    record.setRetryCount(0);
    record.setNextRetryAt(firstRetry);
    // the biller still cannot say (a mock returns null, which counts as Unknown)

    paymentService.requeryUnknownPayment(5L);
    assertEquals(1, record.getRetryCount());
    assertEquals(firstRetry.plusMinutes(4), record.getNextRetryAt()); // 5 minutes after Unknown

    paymentService.requeryUnknownPayment(5L);
    assertEquals(2, record.getRetryCount());
    assertEquals(firstRetry.plusMinutes(14), record.getNextRetryAt()); // 15 minutes after Unknown

    paymentService.requeryUnknownPayment(5L);
    assertEquals(3, record.getRetryCount()); // no more retries are scheduled
    assertEquals("UNKNOWN", record.getStatus());
    verify(walletService, never()).releaseHold(any());
    verify(walletService, never()).captureHold(any());
  }

  // Requirement: FR-16, US-20 (fees): the fee comes from the fee calculator, not a fixed number.
  @Test
  void theFeeIsCalculatedForTheServiceAndTheAmount() {
    waitingForCallback(); // sets up the catalog, customer and wallet mocks
    when(feeCalculationService.calculateFee(any(), any(), any(), any()))
        .thenReturn(new BigDecimal("2.50"));
    when(paymentRepository.saveAndFlush(any())).thenAnswer(i -> i.getArgument(0));

    PaymentRecord saved =
        paymentService.pay(
            "key-9",
            new PaymentController.PayRequest(1L, 1L, 10L, "M1", new BigDecimal("350.00"), null));

    verify(feeCalculationService)
        .calculateFee(eq(10L), eq(new BigDecimal("350.00")), eq(1L), any());
    assertEquals(0, new BigDecimal("2.50").compareTo(saved.getFee()));
  }

  // Requirement: US-21 (FR-17 - Agent payment: 40% of the fee is credited as commission when the
  // payment completes)
  @Test
  void aCompletedAgentPaymentCreditsTheCommission() {
    stubStoredPayment("SENT_TO_BILLER", 5L);

    paymentService.handleCallback("{\"paymentId\":1,\"status\":\"success\"}");

    verify(commissionService)
        .calculateAndCreditCommission(eq(5L), any(), eq(new BigDecimal("2.50")));
  }

  // Requirement: US-21 (FR-17 - when the payment fails, no commission is credited)
  @Test
  void aFailedAgentPaymentCreditsNoCommission() {
    stubStoredPayment("SENT_TO_BILLER", 5L);

    paymentService.handleCallback("{\"paymentId\":1,\"status\":\"failed\"}");

    verify(commissionService, never()).calculateAndCreditCommission(any(), any(), any());
  }

  private void stubStoredPayment(String status, Long agentId) {
    PaymentRecord record =
        new PaymentRecord(
            1L,
            1L,
            "METER-1",
            new BigDecimal("350.00"),
            new BigDecimal("2.50"),
            new BigDecimal("352.50"),
            "key-1");
    record.setStatus(status);
    record.setAgentId(agentId);

    BillPayment template = newPayment(adapter); // gives a service (id 1) that belongs to a biller
    when(paymentRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(record));
    when(customerRepository.findById(1L)).thenReturn(Optional.of(mock(Customer.class)));
    when(walletService.getByCustomerId(1L)).thenReturn(mock(Wallet.class));
    when(walletService.getHoldByPaymentId(any())).thenReturn(mock(Hold.class));
    when(catalog.findAll()).thenReturn(List.of(template.getService().getBiller()));
  }
}
