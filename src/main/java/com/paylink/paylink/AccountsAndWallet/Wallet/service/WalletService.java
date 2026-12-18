package com.paylink.paylink.AccountsAndWallet.Wallet.service;

import com.paylink.paylink.AccountsAndWallet.Accounts.exception.AccountNotFoundException;
import com.paylink.paylink.AccountsAndWallet.Wallet.domain.BalanceType;
import com.paylink.paylink.AccountsAndWallet.Wallet.domain.LedgerEntry;
import com.paylink.paylink.AccountsAndWallet.Wallet.domain.LedgerEntryType;
import com.paylink.paylink.AccountsAndWallet.Wallet.domain.ReferenceType;
import com.paylink.paylink.AccountsAndWallet.Wallet.domain.TopUp;
import com.paylink.paylink.AccountsAndWallet.Wallet.domain.TopUpMethod;
import com.paylink.paylink.AccountsAndWallet.Wallet.domain.TopUpStatus;
import com.paylink.paylink.AccountsAndWallet.Wallet.domain.Wallet;
import com.paylink.paylink.AccountsAndWallet.Wallet.repository.LedgerEntryRepository;
import com.paylink.paylink.AccountsAndWallet.Wallet.repository.TopUpRepository;
import com.paylink.paylink.AccountsAndWallet.Wallet.repository.WalletRepository;
import com.paylink.paylink.AccountsAndWallet.audit.AuditAction;
import com.paylink.paylink.AccountsAndWallet.audit.AuditActorType;
import com.paylink.paylink.AccountsAndWallet.audit.AuditService;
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

  public WalletService(
      WalletRepository walletRepository,
      LedgerEntryRepository ledgerEntryRepository,
      TopUpRepository topUpRepository,
      AuditService auditService) {
    this.walletRepository = walletRepository;
    this.ledgerEntryRepository = ledgerEntryRepository;
    this.topUpRepository = topUpRepository;
    this.auditService = auditService;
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
  public List<LedgerEntry> getHistory(Long walletId) {
    if (!walletRepository.existsById(walletId)) {
      throw new AccountNotFoundException("Wallet", walletId);
    }
    return ledgerEntryRepository.findByWalletIdOrderByCreatedAtDescIdDesc(walletId);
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

    Wallet wallet =
        walletRepository
            .findByIdForUpdate(walletId)
            .orElseThrow(() -> new AccountNotFoundException("Wallet", walletId));
    wallet.deposit(amount); // also validates the amount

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

    AuditActorType actorType;
    Long actorId;
    if (cash) {
      actorType = AuditActorType.AGENT;
      actorId = agentId;
    } else if (wallet.getCustomerId() != null) {
      actorType = AuditActorType.CUSTOMER;
      actorId = wallet.getCustomerId();
    } else {
      actorType = AuditActorType.AGENT;
      actorId = wallet.getAgentId();
    }
    auditService.record(
        actorType,
        actorId,
        AuditAction.WALLET_TOPUP,
        "Wallet",
        walletId,
        "Top-up via " + method,
        "amount=" + amount.toPlainString());
    return topUp;
  }
}
