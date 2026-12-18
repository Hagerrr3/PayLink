package com.paylink.paylink.AccountsAndWallet.Wallet.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.paylink.paylink.AccountsAndWallet.Accounts.exception.AccountNotFoundException;
import com.paylink.paylink.AccountsAndWallet.Accounts.exception.InvalidAccountStateException;
import com.paylink.paylink.AccountsAndWallet.Wallet.domain.*;
import com.paylink.paylink.AccountsAndWallet.Wallet.exception.InsufficientFundsException;
import com.paylink.paylink.AccountsAndWallet.Wallet.repository.HoldRepository;
import com.paylink.paylink.AccountsAndWallet.Wallet.repository.LedgerEntryRepository;
import com.paylink.paylink.AccountsAndWallet.Wallet.repository.TopUpRepository;
import com.paylink.paylink.AccountsAndWallet.Wallet.repository.WalletRepository;
import com.paylink.paylink.AccountsAndWallet.audit.AuditAction;
import com.paylink.paylink.AccountsAndWallet.audit.AuditActorType;
import com.paylink.paylink.AccountsAndWallet.audit.AuditService;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class WalletServiceTest {

  @Mock WalletRepository walletRepository;
  @Mock LedgerEntryRepository ledgerEntryRepository;
  @Mock TopUpRepository topUpRepository;
  @Mock AuditService auditService;
  @Mock HoldRepository holdRepository;
  @InjectMocks WalletService service;

  private Wallet customerWallet(Long walletId, Long customerId) {
    Wallet wallet = Wallet.forCustomer(customerId);
    ReflectionTestUtils.setField(wallet, "id", walletId);
    return wallet;
  }

  /** The saved top-up gets id 55, as the database would assign it. */
  private void topUpSaveAssignsId55() {
    when(topUpRepository.save(any(TopUp.class)))
        .thenAnswer(
            inv -> {
              TopUp topUp = inv.getArgument(0);
              ReflectionTestUtils.setField(topUp, "id", 55L);
              return topUp;
            });
  }

  // ---- wallet creation ----

  @Test
  void createWalletForCustomerSavesAnEmptyWalletOwnedByTheCustomer() {
    when(walletRepository.save(any(Wallet.class))).thenAnswer(inv -> inv.getArgument(0));

    Wallet wallet = service.createWalletForCustomer(3L);

    assertThat(wallet.getCustomerId()).isEqualTo(3L);
    assertThat(wallet.getAgentId()).isNull();
    assertThat(wallet.getAvailableBalance()).isEqualByComparingTo("0.00");
    verify(walletRepository).save(any(Wallet.class));
  }

  @Test
  void createWalletForAgentSavesAnEmptyWalletOwnedByTheAgent() {
    when(walletRepository.save(any(Wallet.class))).thenAnswer(inv -> inv.getArgument(0));

    Wallet wallet = service.createWalletForAgent(4L);

    assertThat(wallet.getAgentId()).isEqualTo(4L);
    assertThat(wallet.getCustomerId()).isNull();
    verify(walletRepository).save(any(Wallet.class));
  }

  // ---- top-up (FR-4) ----

  @Test
  void cardTopUpIncreasesTheBalanceAndRecordsTheTopUpAndALedgerEntry() {
    Wallet wallet = customerWallet(10L, 3L);
    when(walletRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(wallet));
    topUpSaveAssignsId55();

    TopUp result = service.topUp(10L, new BigDecimal("250.00"), TopUpMethod.CARD, null);

    assertThat(wallet.getAvailableBalance()).isEqualByComparingTo("250.00");
    assertThat(result.getStatus()).isEqualTo(TopUpStatus.COMPLETED);
    assertThat(result.getAmount()).isEqualByComparingTo("250.00");
    assertThat(result.getTransactionReference()).isNotBlank();

    ArgumentCaptor<LedgerEntry> entry = ArgumentCaptor.forClass(LedgerEntry.class);
    verify(ledgerEntryRepository).save(entry.capture());
    assertThat(entry.getValue().getWalletId()).isEqualTo(10L);
    assertThat(entry.getValue().getEntryType()).isEqualTo(LedgerEntryType.TOPUP);
    assertThat(entry.getValue().getBalanceType()).isEqualTo(BalanceType.AVAILABLE);
    assertThat(entry.getValue().getAmount()).isEqualByComparingTo("250.00");
    assertThat(entry.getValue().getReferenceType()).isEqualTo(ReferenceType.TOPUP);
    assertThat(entry.getValue().getReferenceId()).isEqualTo(55L);
  }

  @Test
  void cardTopUpIsAuditedAgainstTheCustomerWhoOwnsTheWallet() {
    when(walletRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(customerWallet(10L, 3L)));
    topUpSaveAssignsId55();

    service.topUp(10L, new BigDecimal("100.00"), TopUpMethod.CARD, null);

    verify(auditService)
        .record(
            eq(AuditActorType.CUSTOMER),
            eq(3L),
            eq(AuditAction.WALLET_TOPUP),
            eq("Wallet"),
            eq(10L),
            anyString(),
            any());
  }

  @Test
  void agentCashTopUpIsRecordedAndAuditedAgainstTheAgent() {
    when(walletRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(customerWallet(10L, 3L)));
    topUpSaveAssignsId55();

    TopUp result = service.topUp(10L, new BigDecimal("100.00"), TopUpMethod.AGENT_CASH, 4L);

    assertThat(result.getAgentId()).isEqualTo(4L);
    verify(auditService)
        .record(
            eq(AuditActorType.AGENT),
            eq(4L),
            eq(AuditAction.WALLET_TOPUP),
            eq("Wallet"),
            eq(10L),
            anyString(),
            any());
  }

  @Test
  void agentCashTopUpWithoutAnAgentIsRejectedBeforeAnythingIsTouched() {
    assertThrows(
        IllegalArgumentException.class,
        () -> service.topUp(10L, new BigDecimal("100.00"), TopUpMethod.AGENT_CASH, null));

    verifyNoInteractions(walletRepository, ledgerEntryRepository, auditService);
    verify(topUpRepository, never()).save(any());
  }

  @Test
  void topUpOfAnUnknownWalletIsRejected() {
    when(walletRepository.findByIdForUpdate(99L)).thenReturn(Optional.empty());

    assertThrows(
        AccountNotFoundException.class,
        () -> service.topUp(99L, new BigDecimal("10.00"), TopUpMethod.CARD, null));

    verify(topUpRepository, never()).save(any());
    verifyNoInteractions(ledgerEntryRepository, auditService);
  }

  // ---- balance and history (FR-3) ----

  @Test
  void getByCustomerIdReturnsTheCustomersWallet() {
    Wallet wallet = customerWallet(10L, 3L);
    when(walletRepository.findByCustomerId(3L)).thenReturn(Optional.of(wallet));

    assertThat(service.getByCustomerId(3L)).isSameAs(wallet);
  }

  @Test
  void getByCustomerIdThrowsWhenTheCustomerHasNoWallet() {
    when(walletRepository.findByCustomerId(9L)).thenReturn(Optional.empty());

    assertThrows(AccountNotFoundException.class, () -> service.getByCustomerId(9L));
  }

  @Test
  void historyReturnsTheLedgerEntriesNewestFirst() {
    LedgerEntry newer =
        new LedgerEntry(
            10L,
            LedgerEntryType.TOPUP,
            BalanceType.AVAILABLE,
            new BigDecimal("50.00"),
            ReferenceType.TOPUP,
            2L,
            "Wallet top-up");
    LedgerEntry older =
        new LedgerEntry(
            10L,
            LedgerEntryType.TOPUP,
            BalanceType.AVAILABLE,
            new BigDecimal("100.00"),
            ReferenceType.TOPUP,
            1L,
            "Wallet top-up");
    when(walletRepository.existsById(10L)).thenReturn(true);
    when(ledgerEntryRepository.findByWalletIdOrderByCreatedAtDescIdDesc(10L))
        .thenReturn(List.of(newer, older));

    assertThat(service.getHistory(10L)).containsExactly(newer, older);
  }

  @Test
  void historyOfAnUnknownWalletIsRejected() {
    when(walletRepository.existsById(99L)).thenReturn(false);

    assertThrows(AccountNotFoundException.class, () -> service.getHistory(99L));
  }

  // ---- hold, release, charge and credit ----

  private Wallet fundedCustomerWallet(String balance) {
    Wallet wallet = customerWallet(10L, 3L);
    wallet.deposit(new BigDecimal(balance));
    return wallet;
  }

  private Hold holdOn(Wallet wallet, Long holdId, Long paymentId, String amount) {
    Hold hold = wallet.placeHold(paymentId, new BigDecimal(amount));
    ReflectionTestUtils.setField(hold, "id", holdId);
    return hold;
  }

  private LedgerEntry entryOf(List<LedgerEntry> entries, BalanceType balanceType) {
    return entries.stream()
        .filter(e -> e.getBalanceType() == balanceType)
        .findFirst()
        .orElseThrow();
  }

  @Test
  void placeHoldMovesFundsSavesTheHoldWritesTwoLedgerEntriesAndAudits() {
    Wallet wallet = fundedCustomerWallet("100.00");
    when(walletRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(wallet));
    when(holdRepository.save(any(Hold.class))).thenAnswer(inv -> inv.getArgument(0));

    Hold hold = service.placeHold(10L, 77L, new BigDecimal("80.00"));

    assertThat(hold.getStatus()).isEqualTo(HoldStatus.HELD);
    assertThat(hold.getPaymentId()).isEqualTo(77L);
    assertThat(wallet.getAvailableBalance()).isEqualByComparingTo("20.00");
    assertThat(wallet.getHeldBalance()).isEqualByComparingTo("80.00");

    ArgumentCaptor<LedgerEntry> entries = ArgumentCaptor.forClass(LedgerEntry.class);
    verify(ledgerEntryRepository, times(2)).save(entries.capture());
    LedgerEntry available = entryOf(entries.getAllValues(), BalanceType.AVAILABLE);
    LedgerEntry held = entryOf(entries.getAllValues(), BalanceType.HELD);
    assertThat(available.getEntryType()).isEqualTo(LedgerEntryType.HOLD);
    assertThat(available.getAmount()).isEqualByComparingTo("-80.00");
    assertThat(held.getAmount()).isEqualByComparingTo("80.00");
    assertThat(held.getReferenceType()).isEqualTo(ReferenceType.PAYMENT);
    assertThat(held.getReferenceId()).isEqualTo(77L);
    verify(auditService)
        .record(
            eq(AuditActorType.CUSTOMER),
            eq(3L),
            eq(AuditAction.WALLET_HOLD),
            eq("Wallet"),
            eq(10L),
            anyString(),
            anyString());
  }

  @Test
  void placeHoldWithInsufficientFundsWritesNothing() {
    Wallet wallet = fundedCustomerWallet("50.00");
    when(walletRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(wallet));

    assertThrows(
        InsufficientFundsException.class,
        () -> service.placeHold(10L, 77L, new BigDecimal("80.00")));

    verify(holdRepository, never()).save(any());
    verifyNoInteractions(ledgerEntryRepository, auditService);
  }

  @Test
  void aSecondHoldForTheSamePaymentIsRejected() {
    when(walletRepository.findByIdForUpdate(10L))
        .thenReturn(Optional.of(fundedCustomerWallet("100.00")));
    when(holdRepository.existsByPaymentId(77L)).thenReturn(true);

    assertThrows(
        InvalidAccountStateException.class,
        () -> service.placeHold(10L, 77L, new BigDecimal("10.00")));

    verify(holdRepository, never()).save(any());
    verifyNoInteractions(ledgerEntryRepository, auditService);
  }

  @Test
  void captureHoldChargesTheHeldMoneyWritesOneLedgerEntryAndAuditsTheSystem() {
    Wallet wallet = fundedCustomerWallet("100.00");
    Hold hold = holdOn(wallet, 5L, 77L, "80.00");
    when(holdRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(hold));
    when(walletRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(wallet));

    service.captureHold(5L);

    assertThat(hold.getStatus()).isEqualTo(HoldStatus.CONVERTED);
    assertThat(wallet.getHeldBalance()).isEqualByComparingTo("0.00");
    assertThat(wallet.getAvailableBalance()).isEqualByComparingTo("20.00");
    ArgumentCaptor<LedgerEntry> entry = ArgumentCaptor.forClass(LedgerEntry.class);
    verify(ledgerEntryRepository).save(entry.capture());
    assertThat(entry.getValue().getEntryType()).isEqualTo(LedgerEntryType.CHARGE);
    assertThat(entry.getValue().getBalanceType()).isEqualTo(BalanceType.HELD);
    assertThat(entry.getValue().getAmount()).isEqualByComparingTo("-80.00");
    assertThat(entry.getValue().getReferenceId()).isEqualTo(77L);
    verify(auditService)
        .record(
            eq(AuditActorType.SYSTEM),
            isNull(),
            eq(AuditAction.WALLET_CHARGE),
            eq("Wallet"),
            eq(10L),
            anyString(),
            anyString());
  }

  @Test
  void capturingAnAlreadyCapturedHoldChangesNothing() {
    Wallet wallet = fundedCustomerWallet("100.00");
    Hold hold = holdOn(wallet, 5L, 77L, "80.00");
    wallet.captureHold(hold);
    when(holdRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(hold));

    service.captureHold(5L);

    verifyNoInteractions(walletRepository, ledgerEntryRepository, auditService);
  }

  @Test
  void releaseHoldReturnsTheFundsWritesTwoLedgerEntriesAndAuditsTheSystem() {
    Wallet wallet = fundedCustomerWallet("100.00");
    Hold hold = holdOn(wallet, 5L, 77L, "80.00");
    when(holdRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(hold));
    when(walletRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(wallet));

    service.releaseHold(5L);

    assertThat(hold.getStatus()).isEqualTo(HoldStatus.RELEASED);
    assertThat(wallet.getHeldBalance()).isEqualByComparingTo("0.00");
    assertThat(wallet.getAvailableBalance()).isEqualByComparingTo("100.00");
    ArgumentCaptor<LedgerEntry> entries = ArgumentCaptor.forClass(LedgerEntry.class);
    verify(ledgerEntryRepository, times(2)).save(entries.capture());
    assertThat(entryOf(entries.getAllValues(), BalanceType.HELD).getAmount())
        .isEqualByComparingTo("-80.00");
    assertThat(entryOf(entries.getAllValues(), BalanceType.AVAILABLE).getAmount())
        .isEqualByComparingTo("80.00");
    assertThat(entries.getAllValues()).allMatch(e -> e.getEntryType() == LedgerEntryType.RELEASE);
    verify(auditService)
        .record(
            eq(AuditActorType.SYSTEM),
            isNull(),
            eq(AuditAction.WALLET_RELEASE),
            eq("Wallet"),
            eq(10L),
            anyString(),
            anyString());
  }

  @Test
  void releasingAnAlreadyReleasedHoldChangesNothing() {
    Wallet wallet = fundedCustomerWallet("100.00");
    Hold hold = holdOn(wallet, 5L, 77L, "80.00");
    wallet.releaseHold(hold);
    when(holdRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(hold));

    service.releaseHold(5L);

    verifyNoInteractions(walletRepository, ledgerEntryRepository, auditService);
  }

  @Test
  void creditAddsToTheAvailableBalanceWritesARefundEntryAndAuditsTheSystem() {
    Wallet wallet = fundedCustomerWallet("100.00");
    when(walletRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(wallet));

    service.credit(
        10L, new BigDecimal("25.00"), LedgerEntryType.REFUND, 9L, "Refund of payment 77");

    assertThat(wallet.getAvailableBalance()).isEqualByComparingTo("125.00");
    ArgumentCaptor<LedgerEntry> entry = ArgumentCaptor.forClass(LedgerEntry.class);
    verify(ledgerEntryRepository).save(entry.capture());
    assertThat(entry.getValue().getEntryType()).isEqualTo(LedgerEntryType.REFUND);
    assertThat(entry.getValue().getBalanceType()).isEqualTo(BalanceType.AVAILABLE);
    assertThat(entry.getValue().getAmount()).isEqualByComparingTo("25.00");
    assertThat(entry.getValue().getReferenceType()).isEqualTo(ReferenceType.REFUND);
    assertThat(entry.getValue().getReferenceId()).isEqualTo(9L);
    verify(auditService)
        .record(
            eq(AuditActorType.SYSTEM),
            isNull(),
            eq(AuditAction.WALLET_CREDIT),
            eq("Wallet"),
            eq(10L),
            anyString(),
            anyString());
  }

  @Test
  void creditAcceptsOnlyRefundAndCommissionEntries() {
    assertThrows(
        IllegalArgumentException.class,
        () ->
            service.credit(
                10L, new BigDecimal("25.00"), LedgerEntryType.CHARGE, 9L, "not allowed"));

    verifyNoInteractions(walletRepository, ledgerEntryRepository, auditService);
  }

  @Test
  void getHoldByPaymentIdReturnsTheHoldOfThatPayment() {
    Hold hold = holdOn(fundedCustomerWallet("100.00"), 5L, 77L, "80.00");
    when(holdRepository.findByPaymentId(77L)).thenReturn(Optional.of(hold));

    assertThat(service.getHoldByPaymentId(77L)).isSameAs(hold);
  }
}
