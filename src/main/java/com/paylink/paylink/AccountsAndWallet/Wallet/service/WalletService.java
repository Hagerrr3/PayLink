package com.paylink.paylink.AccountsAndWallet.Wallet.service;

import com.paylink.paylink.AccountsAndWallet.Accounts.exception.AccountNotFoundException;
import com.paylink.paylink.AccountsAndWallet.Accounts.exception.InvalidAccountStateException;
import com.paylink.paylink.AccountsAndWallet.Wallet.domain.*;
import com.paylink.paylink.AccountsAndWallet.Wallet.repository.*;
import com.paylink.paylink.AccountsAndWallet.Wallet.repository.HoldRepository;
import com.paylink.paylink.AccountsAndWallet.audit.*;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class WalletService {

  private final WalletRepository walletRepository;
  private final LedgerEntryRepository ledgerEntryRepository;
  private final TopUpRepository topUpRepository;
  private final AuditService auditService;
  private final HoldRepository holdRepository;

  public WalletService(
      WalletRepository walletRepository,
      LedgerEntryRepository ledgerEntryRepository,
      TopUpRepository topUpRepository,
      AuditService auditService,
      HoldRepository holdRepository) {
    this.walletRepository = walletRepository;
    this.ledgerEntryRepository = ledgerEntryRepository;
    this.topUpRepository = topUpRepository;
    this.auditService = auditService;
    this.holdRepository = holdRepository;
  }

  public Wallet createWalletForCustomer(Long customerId) {
    return walletRepository.save(Wallet.forCustomer(customerId));
  }

  public Wallet createWalletForAgent(Long agentId) {
    return walletRepository.save(Wallet.forAgent(agentId));
  }

  @Transactional(readOnly = true)
  public Wallet getByCustomerId(Long customerId) {
    return walletRepository
        .findByCustomerId(customerId)
        .orElseThrow(() -> new AccountNotFoundException("Wallet of customer", customerId));
  }

  @Transactional(readOnly = true)
  public Wallet getByAgentId(Long agentId) {
    return walletRepository
        .findByAgentId(agentId)
        .orElseThrow(() -> new AccountNotFoundException("Wallet of agent", agentId));
  }

  @Transactional(readOnly = true)
  public List<LedgerEntry> getHistory(Long walletId) {
    if (!walletRepository.existsById(walletId)) {
      throw new AccountNotFoundException("Wallet", walletId);
    }
    return ledgerEntryRepository.findByWalletIdOrderByCreatedAtDescIdDesc(walletId);
  }

  @Transactional(readOnly = true)
  public Hold getHoldByPaymentId(Long paymentId) {
    return holdRepository
        .findByPaymentId(paymentId)
        .orElseThrow(() -> new AccountNotFoundException("Hold of payment", paymentId));
  }

  /**
   * FR-4 (simulated): the top-up succeeds at once. The wallet row is locked, the balance is raised,
   * and the top-up, the ledger entry and the audit row are written in this one transaction.
   */
  public TopUp topUp(Long walletId, BigDecimal amount, TopUpMethod method, Long agentId) {
    boolean cash = method == TopUpMethod.AGENT_CASH;
    if (cash && agentId == null) {
      throw new IllegalArgumentException("An agent is required for agent cash top-ups");
    }

    Wallet wallet = lockWallet(walletId);
    wallet.deposit(amount);

    TopUp topUp =
        topUpRepository.save(
            new TopUp(
                walletId,
                cash ? agentId : null,
                amount,
                method,
                "TOPUP-" + UUID.randomUUID(),
                TopUpStatus.COMPLETED));

    ledgerEntryRepository.save(
        new LedgerEntry(
            walletId,
            LedgerEntryType.TOPUP,
            BalanceType.AVAILABLE,
            amount,
            ReferenceType.TOPUP,
            topUp.getId(),
            "Wallet top-up (" + method + ")"));

    String reason = "Top-up via " + method;
    String details = "amount=" + amount.toPlainString();
    if (cash) {
      auditService.record(
          AuditActorType.AGENT,
          agentId,
          AuditAction.WALLET_TOPUP,
          "Wallet",
          walletId,
          reason,
          details);
    } else {
      auditByOwner(wallet, AuditAction.WALLET_TOPUP, reason, details);
    }
    return topUp;
  }

  /** FR-12: reserves money for a payment before the biller is called. One hold per payment. */
  public Hold placeHold(Long walletId, Long paymentId, BigDecimal amount) {
    Wallet wallet = lockWallet(walletId);

    // checked after the lock, so a concurrent hold for the same payment is already visible
    if (holdRepository.existsByPaymentId(paymentId)) {
      throw new InvalidAccountStateException("A hold already exists for payment " + paymentId);
    }

    Hold hold = holdRepository.save(wallet.placeHold(paymentId, amount));
    ledgerEntryRepository.save(
        new LedgerEntry(
            walletId,
            LedgerEntryType.HOLD,
            BalanceType.AVAILABLE,
            amount.negate(),
            ReferenceType.PAYMENT,
            paymentId,
            "Funds held for payment"));
    ledgerEntryRepository.save(
        new LedgerEntry(
            walletId,
            LedgerEntryType.HOLD,
            BalanceType.HELD,
            amount,
            ReferenceType.PAYMENT,
            paymentId,
            "Funds held for payment"));
    auditByOwner(
        wallet,
        AuditAction.WALLET_HOLD,
        "Hold for payment " + paymentId,
        "amount=" + amount.toPlainString());
    return hold;
  }

  /**
   * The biller confirmed: the held money becomes a final charge. Repeating the call changes
   * nothing.
   */
  public void captureHold(Long holdId) {
    Hold hold = lockHold(holdId);
    if (hold.getStatus() == HoldStatus.CONVERTED) {
      return;
    }
    Wallet wallet = lockWallet(hold.getWalletId());
    wallet.captureHold(hold);

    ledgerEntryRepository.save(
        new LedgerEntry(
            hold.getWalletId(),
            LedgerEntryType.CHARGE,
            BalanceType.HELD,
            hold.getAmount().negate(),
            ReferenceType.PAYMENT,
            hold.getPaymentId(),
            "Payment charged"));
    auditBySystem(
        wallet,
        AuditAction.WALLET_CHARGE,
        "Hold converted to a charge for payment " + hold.getPaymentId(),
        "amount=" + hold.getAmount().toPlainString());
  }

  /**
   * The payment failed: the held money goes back to the wallet (the refund). Repeating the call
   * changes nothing.
   */
  public void releaseHold(Long holdId) {
    Hold hold = lockHold(holdId);
    if (hold.getStatus() == HoldStatus.RELEASED) {
      return;
    }
    Wallet wallet = lockWallet(hold.getWalletId());
    wallet.releaseHold(hold);

    ledgerEntryRepository.save(
        new LedgerEntry(
            hold.getWalletId(),
            LedgerEntryType.RELEASE,
            BalanceType.HELD,
            hold.getAmount().negate(),
            ReferenceType.PAYMENT,
            hold.getPaymentId(),
            "Held funds released"));
    ledgerEntryRepository.save(
        new LedgerEntry(
            hold.getWalletId(),
            LedgerEntryType.RELEASE,
            BalanceType.AVAILABLE,
            hold.getAmount(),
            ReferenceType.PAYMENT,
            hold.getPaymentId(),
            "Held funds released"));
    auditBySystem(
        wallet,
        AuditAction.WALLET_RELEASE,
        "Hold released for payment " + hold.getPaymentId(),
        "amount=" + hold.getAmount().toPlainString());
  }

  /**
   * Adds money to the available balance for a refund of a completed payment or an agent commission.
   * The same (type, reference) cannot be credited twice: the ledger's unique constraint rejects it.
   */
  public void credit(
      Long walletId,
      BigDecimal amount,
      LedgerEntryType entryType,
      Long referenceId,
      String reason) {
    ReferenceType referenceType =
        switch (entryType) {
          case REFUND -> ReferenceType.REFUND;
          case COMMISSION -> ReferenceType.COMMISSION;
          default ->
              throw new IllegalArgumentException(
                  "credit supports REFUND and COMMISSION entries only");
        };

    Wallet wallet = lockWallet(walletId);
    wallet.deposit(amount);

    ledgerEntryRepository.save(
        new LedgerEntry(
            walletId,
            entryType,
            BalanceType.AVAILABLE,
            amount,
            referenceType,
            referenceId,
            reason));
    auditBySystem(
        wallet, AuditAction.WALLET_CREDIT, reason, entryType + " amount=" + amount.toPlainString());
  }

  private Wallet lockWallet(Long walletId) {
    return walletRepository
        .findByIdForUpdate(walletId)
        .orElseThrow(() -> new AccountNotFoundException("Wallet", walletId));
  }

  private Hold lockHold(Long holdId) {
    return holdRepository
        .findByIdForUpdate(holdId)
        .orElseThrow(() -> new AccountNotFoundException("Hold", holdId));
  }

  /** The wallet's owner is the actor: the customer paying, or the agent owning the wallet. */
  private void auditByOwner(Wallet wallet, AuditAction action, String reason, String details) {
    if (wallet.getCustomerId() != null) {
      auditService.record(
          AuditActorType.CUSTOMER,
          wallet.getCustomerId(),
          action,
          "Wallet",
          wallet.getId(),
          reason,
          details);
    } else {
      auditService.record(
          AuditActorType.AGENT,
          wallet.getAgentId(),
          action,
          "Wallet",
          wallet.getId(),
          reason,
          details);
    }
  }

  /** Outcomes of biller calls and refund or commission processing have no person acting. */
  private void auditBySystem(Wallet wallet, AuditAction action, String reason, String details) {
    auditService.record(
        AuditActorType.SYSTEM, null, action, "Wallet", wallet.getId(), reason, details);
  }
}
