package com.paylink.paylink.Payment;

import com.paylink.paylink.AccountsAndWallet.Accounts.domain.Customer;
import com.paylink.paylink.AccountsAndWallet.Accounts.repository.CustomerRepository;
import com.paylink.paylink.AccountsAndWallet.Wallet.domain.Hold;
import com.paylink.paylink.AccountsAndWallet.Wallet.domain.Wallet;
import com.paylink.paylink.AccountsAndWallet.Wallet.exception.InsufficientFundsException;
import com.paylink.paylink.AccountsAndWallet.Wallet.service.WalletService;
import com.paylink.paylink.BillerCatalog.BillerCatalogService;
import com.paylink.paylink.BillerCatalog.Service;
import com.paylink.paylink.BillerIntegration.BillerAdapter;
import com.paylink.paylink.BillerIntegration.PaymentStatusProvider;
import com.paylink.paylink.BillerIntegration.PaymentSubmissionProvider;
import com.paylink.paylink.BillerIntegration.SubmissionResult;
import com.paylink.paylink.BillerIntegration.SubmissionResult.Status;
import com.paylink.paylink.FeesAndCommissions.service.CommissionService;
import com.paylink.paylink.FeesAndCommissions.service.FeeCalculationService;
import com.paylink.paylink.FraudChecks.FraudCheckService;
import com.paylink.paylink.Notifications.events.PaymentCompletedEvent;
import com.paylink.paylink.Notifications.events.PaymentFailedEvent;
import com.paylink.paylink.Notifications.model.NotificationChannel;
import com.paylink.paylink.Payment.State.CompletedState;
import com.paylink.paylink.Payment.State.FailedState;
import com.paylink.paylink.Payment.State.FundsHeldState;
import com.paylink.paylink.Payment.State.InitiatedState;
import com.paylink.paylink.Payment.State.RefundedState;
import com.paylink.paylink.Payment.State.RejectedState;
import com.paylink.paylink.Payment.State.SubmittedState;
import com.paylink.paylink.Payment.State.UnknownState;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.NoSuchElementException;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.annotation.Scheduled;

@org.springframework.stereotype.Service
@org.springframework.transaction.annotation.Transactional
public class PaymentService {

  private static final org.slf4j.Logger log =
      org.slf4j.LoggerFactory.getLogger(PaymentService.class);

  // US-13: re-queries happen 1, 5 and 15 minutes after the payment became Unknown.
  private static final long[] RETRY_GAPS_MINUTES = {1, 4, 10};

  private final ApplicationEventPublisher eventPublisher;
  private final BillerCatalogService catalog;
  private final WalletService walletService;
  private final FraudCheckService fraudCheckService;
  private final PaymentRepository paymentRepository;
  private final CustomerRepository customerRepository;
  private final FeeCalculationService feeCalculationService;
  private final CommissionService commissionService;

  public PaymentService(
      ApplicationEventPublisher eventPublisher,
      BillerCatalogService catalog,
      WalletService walletService,
      FraudCheckService fraudCheckService,
      PaymentRepository paymentRepository,
      CustomerRepository customerRepository,
      FeeCalculationService feeCalculationService,
      CommissionService commissionService) {
    this.eventPublisher = eventPublisher;
    this.catalog = catalog;
    this.walletService = walletService;
    this.fraudCheckService = fraudCheckService;
    this.paymentRepository = paymentRepository;
    this.customerRepository = customerRepository;
    this.feeCalculationService = feeCalculationService;
    this.commissionService = commissionService;
  }

  // ===================== used by PaymentController =====================

  // US-9, US-10, D-3: the same key returns the original payment, never a second one.
  public PaymentRecord pay(String idempotencyKey, PaymentController.PayRequest req) {
    if (req.amount() == null || req.amount().signum() <= 0) {
      throw new IllegalArgumentException("Amount must be greater than zero");
    }
    var existing =
        paymentRepository.findByCustomerIdAndIdempotencyKey(req.customerId(), idempotencyKey);
    if (existing.isPresent()) {
      return existing.get();
    }

    Customer customer =
        customerRepository
            .findById(req.customerId())
            .orElseThrow(() -> new NoSuchElementException("Customer not found"));
    Service service = findService(req.serviceId());
    if (!service.getBiller().getId().equals(req.billerId())) {
      throw new IllegalArgumentException("Service does not belong to this biller");
    }
    if (req.agentId() != null) {
      // US-21: fail now if the agent has no wallet, not after the biller was already paid.
      walletService.getByAgentId(req.agentId());
    }
    Wallet wallet = walletService.getByCustomerId(req.customerId());
    BigDecimal fee =
        feeCalculationService.calculateFee(
            service.getId(), req.amount(), service.getBiller().getId(), LocalDateTime.now());

    // The unique (customer_id, idempotency_key) constraint is the backstop if two identical
    // requests arrive at the same moment.
    PaymentRecord newRecord =
        new PaymentRecord(
            req.customerId(),
            req.serviceId(),
            req.billReference(),
            req.amount(),
            fee,
            req.amount().add(fee),
            idempotencyKey);
    newRecord.setAgentId(req.agentId());
    PaymentRecord record = paymentRepository.saveAndFlush(newRecord);

    BillPayment payment =
        new BillPayment(
            record.getId(), req.amount(), fee, customer, wallet, req.billReference(), service);
    String reason = processPayment(payment, recipientOf(payment), NotificationChannel.SMS);
    sync(record, payment, reason);
    return record;
  }

  // US-3, US-25
  @org.springframework.transaction.annotation.Transactional(readOnly = true)
  public PaymentRecord getPayment(Long id) {
    return paymentRepository
        .findById(id)
        .orElseThrow(() -> new NoSuchElementException("Payment " + id + " not found"));
  }

  // US-15: body like {"paymentId":5,"status":"success"}. Duplicates are ignored.
  public void handleCallback(String body) {
    Long paymentId;
    String status;
    try {
      var json = new com.fasterxml.jackson.databind.ObjectMapper().readTree(body);
      paymentId = json.get("paymentId").asLong();
      status = json.get("status").asText();
    } catch (com.fasterxml.jackson.core.JsonProcessingException | NullPointerException e) {
      throw new IllegalArgumentException("Invalid callback body");
    }

    PaymentRecord record =
        paymentRepository
            .findByIdForUpdate(paymentId)
            .orElseThrow(() -> new NoSuchElementException("Payment " + paymentId + " not found"));
    if (!"SENT_TO_BILLER".equals(record.getStatus())) {
      return; // already Completed or Failed: duplicate callback, ignore
    }

    Payment payment = toPayment(record);
    String reason = null;
    if ("success".equalsIgnoreCase(status)) {
      walletService.captureHold(holdOf(payment).getId());
      payment.complete();
      publishCompleted(payment, recipientOf(payment), NotificationChannel.SMS);
    } else if ("failed".equalsIgnoreCase(status)) {
      walletService.releaseHold(holdOf(payment).getId());
      payment.fail();
      payment.refund();
      reason = "The biller reported that the payment failed";
      publishFailed(payment, recipientOf(payment), NotificationChannel.SMS);
    } else {
      throw new IllegalArgumentException("Unknown callback status");
    }
    sync(record, payment, reason);
  }

  // ===================== Unknown payments (US-13, US-14, D-8) =====================

  @Scheduled(fixedDelay = 30_000)
  public void requeryUnknownPayments() {
    List<PaymentRecord> candidates =
        paymentRepository.findByStatusAndRetryCountLessThan("UNKNOWN", RETRY_GAPS_MINUTES.length);
    for (PaymentRecord candidate : candidates) {
      if (candidate.getNextRetryAt() == null
          || LocalDateTime.now().isBefore(candidate.getNextRetryAt())) {
        continue;
      }
      try {
        requeryUnknownPayment(candidate.getId());
      } catch (RuntimeException e) {
        log.warn("Re-query of payment {} failed: {}", candidate.getId(), e.getMessage());
      }
    }
  }

  public void requeryUnknownPayment(Long paymentId) {
    PaymentRecord record =
        paymentRepository
            .findByIdForUpdate(paymentId)
            .orElseThrow(() -> new NoSuchElementException("Payment " + paymentId + " not found"));
    if (!"UNKNOWN".equals(record.getStatus())) {
      return;
    }

    Payment payment = toPayment(record);
    int attempts = record.getRetryCount() + 1;
    record.setRetryCount(attempts);
    String reason = null;

    switch (queryBiller(payment)) {
      case COMPLETED -> {
        walletService.captureHold(holdOf(payment).getId());
        payment.complete();
        publishCompleted(payment, recipientOf(payment), NotificationChannel.SMS);
      }
      case FAILED -> {
        walletService.releaseHold(holdOf(payment).getId());
        payment.fail();
        payment.refund();
        reason = "The biller refused the payment";
        publishFailed(payment, recipientOf(payment), NotificationChannel.SMS);
      }
      default -> {
        // still unknown: money stays held, never refunded automatically (D-2, D-8)
        if (attempts < RETRY_GAPS_MINUTES.length) {
          record.setNextRetryAt(record.getNextRetryAt().plusMinutes(RETRY_GAPS_MINUTES[attempts]));
        }
      }
    }
    sync(record, payment, reason);
  }

  private Status queryBiller(Payment payment) {
    try {
      BillerAdapter adapter = ((BillPayment) payment).getService().getBiller().getAdapter();
      if (!(adapter instanceof PaymentStatusProvider provider)) {
        return Status.UNKNOWN;
      }
      SubmissionResult result = provider.queryStatus(payment.getId());
      return result == null ? Status.UNKNOWN : result.getStatus();
    } catch (RuntimeException e) {
      return Status.UNKNOWN;
    }
  }

  // ===================== payment flow =====================

  // Returns the reason when the payment ended Rejected or Failed, otherwise null (US-22).
  public String processPayment(Payment payment, String recipient, NotificationChannel channel) {
    if (payment instanceof BillPayment bp) {
      Service svc = bp.getService();
      try {
        catalog.getPayableService(svc.getBiller().getId(), svc.getId());
      } catch (IllegalStateException | NoSuchElementException e) {
        payment.reject(); // disabled biller or service (US-6)
        return e.getMessage();
      }
      if (payment.getAmount().compareTo(svc.getMinAmount()) < 0
          || payment.getAmount().compareTo(svc.getMaxAmount()) > 0) {
        payment.reject();
        return "Amount must be between "
            + svc.getMinAmount().toPlainString()
            + " and "
            + svc.getMaxAmount().toPlainString()
            + " EGP for this service";
      }
    }

    PaymentSubmissionProvider provider = findProvider(payment);

    // US-22, US-23, US-26: limits, daily total, velocity, blocked account.
    if (!fraudCheckService.validate(payment.getInitiatedBy(), payment.getAmount())) {
      payment.reject();
      return "Rejected by fraud checks (payment limit, velocity or blocked account)";
    }

    // US-12: the money is held before the biller is called.
    try {
      payment.setHold(
          walletService.placeHold(
              payment.getWallet().getId(), payment.getId(), payment.getTotalAmount()));
    } catch (InsufficientFundsException e) {
      payment.reject();
      return "Insufficient wallet balance";
    }
    payment.holdFunds();
    payment.submit();

    SubmissionResult result = submitToBiller(provider, payment);
    String reason = null;

    switch (result.getStatus()) {
      case COMPLETED -> {
        walletService.captureHold(holdOf(payment).getId());
        // the agent commission (US-21) is credited in sync(), once the payment is stored Completed
        payment.complete();
        publishCompleted(payment, recipient, channel);
      }
      case FAILED -> {
        walletService.releaseHold(holdOf(payment).getId());
        payment.fail();
        payment.refund();
        reason = "The biller refused the payment";
        publishFailed(payment, recipient, channel);
      }
      case UNKNOWN -> payment.markUnknown(); // money stays held (US-13)
      case PENDING -> {} // stays SENT_TO_BILLER until the biller's callback
    }
    return reason;
  }

  // ===================== helpers =====================

  // A payment rebuilt from the database has no hold in memory, so it is looked up by payment id.
  private Hold holdOf(Payment payment) {
    if (payment.getHold() == null) {
      payment.setHold(walletService.getHoldByPaymentId(payment.getId()));
    }
    return payment.getHold();
  }

  private void sync(PaymentRecord record, Payment payment, String reason) {
    String newStatus = statusOf(payment);
    boolean justCompleted =
        "COMPLETED".equals(newStatus) && !"COMPLETED".equals(record.getStatus());

    if ("UNKNOWN".equals(newStatus) && !"UNKNOWN".equals(record.getStatus())) {
      record.setRetryCount(0);
      record.setNextRetryAt(LocalDateTime.now().plusMinutes(RETRY_GAPS_MINUTES[0]));
    }
    if ("COMPLETED".equals(newStatus) && record.getCompletedAt() == null) {
      record.setCompletedAt(LocalDateTime.now());
    }
    record.setStatus(newStatus);
    if (reason != null) {
      record.setReason(reason);
    }
    paymentRepository.save(record);

    // US-21: 40% of the service fee goes to the agent, only when the payment completes.
    if (justCompleted && record.getAgentId() != null) {
      commissionService.calculateAndCreditCommission(
          record.getAgentId(), payment.getId(), payment.getFee());
    }
  }

  private static String statusOf(Payment payment) {
    PaymentState s = payment.getCurrentState();
    if (s instanceof InitiatedState) return "INITIATED";
    if (s instanceof FundsHeldState) return "FUNDS_HELD";
    if (s instanceof SubmittedState) return "SENT_TO_BILLER";
    if (s instanceof CompletedState) return "COMPLETED";
    if (s instanceof FailedState) return "FAILED";
    if (s instanceof UnknownState) return "UNKNOWN";
    if (s instanceof RefundedState) return "REFUNDED";
    if (s instanceof RejectedState) return "REJECTED";
    throw new IllegalStateException("Unmapped payment state " + s.getClass().getSimpleName());
  }

  private static PaymentState stateOf(String status) {
    return switch (status) {
      case "INITIATED" -> new InitiatedState();
      case "FUNDS_HELD" -> new FundsHeldState();
      case "SENT_TO_BILLER" -> new SubmittedState();
      case "COMPLETED" -> new CompletedState();
      case "FAILED" -> new FailedState();
      case "UNKNOWN" -> new UnknownState();
      case "REFUNDED" -> new RefundedState();
      case "REJECTED" -> new RejectedState();
      default -> throw new IllegalStateException("Unknown payment status " + status);
    };
  }

  private static String recipientOf(Payment payment) {
    return payment.getInitiatedBy().getPhoneNumber();
  }

  // Rebuilds the payment object (with its state) from the stored row.
  private Payment toPayment(PaymentRecord r) {
    Customer customer =
        customerRepository
            .findById(r.getCustomerId())
            .orElseThrow(() -> new NoSuchElementException("Customer not found"));
    Wallet wallet = walletService.getByCustomerId(r.getCustomerId());
    Service service = findService(r.getServiceId());
    BillPayment payment =
        new BillPayment(
            r.getId(), r.getAmount(), r.getFee(), customer, wallet, r.getBillReference(), service);
    payment.changeState(stateOf(r.getStatus()));
    return payment;
  }

  // Not getPayableService: a stored payment must still load after its biller is disabled.
  private Service findService(Long serviceId) {
    return catalog.findAll().stream()
        .flatMap(b -> b.getServices().stream())
        .filter(s -> s.getId().equals(serviceId))
        .findFirst()
        .orElseThrow(() -> new NoSuchElementException("Service " + serviceId + " not found"));
  }

  private PaymentSubmissionProvider findProvider(Payment payment) {
    if (!(payment instanceof BillPayment billPayment)) {
      throw new IllegalArgumentException("Only bill payments can be submitted to a biller");
    }
    BillerAdapter adapter = billPayment.getService().getBiller().getAdapter();
    if (!(adapter instanceof PaymentSubmissionProvider provider)) {
      throw new IllegalStateException("This biller does not accept submitted payments");
    }
    return provider;
  }

  private SubmissionResult submitToBiller(PaymentSubmissionProvider provider, Payment payment) {
    try {
      SubmissionResult result = provider.submit(payment.getId(), payment.getAmount());
      if (result == null) {
        return new SubmissionResult(Status.UNKNOWN, null);
      }
      return result;
    } catch (RuntimeException e) {
      return new SubmissionResult(Status.UNKNOWN, null);
    }
  }

  private void publishCompleted(Payment payment, String recipient, NotificationChannel channel) {
    publish(
        new PaymentCompletedEvent(
            String.valueOf(payment.getId()),
            recipient,
            "Your payment has been completed successfully.",
            channel));
  }

  private void publishFailed(Payment payment, String recipient, NotificationChannel channel) {
    publish(
        new PaymentFailedEvent(
            String.valueOf(payment.getId()), recipient, "Your payment has failed.", channel));
  }

  private void publish(Object event) {
    try {
      eventPublisher.publishEvent(event);
    } catch (RuntimeException e) {
      // US-29: a failed notification must never change the payment, so only log it.
      log.warn("Could not publish {}: {}", event.getClass().getSimpleName(), e.getMessage(), e);
    }
  }
}
