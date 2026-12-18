package com.paylink.paylink.FraudChecks;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.paylink.paylink.AccountsAndWallet.Accounts.domain.Customer;
import com.paylink.paylink.AccountsAndWallet.Accounts.domain.VerificationLevel; // CHECK path
import com.paylink.paylink.AccountsAndWallet.Accounts.repository.CustomerRepository;
import com.paylink.paylink.Payment.PaymentRepository;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class FraudCheckersTest {

  private final PaymentRepository paymentRepository = mock(PaymentRepository.class);
  private final CustomerRepository customerRepository = mock(CustomerRepository.class);
  private final Customer customer = mock(Customer.class);

  @BeforeEach
  void setUp() {
    when(customer.getId()).thenReturn(1L);
  }

  // ---------- AccountBlockChecker ----------

  // Requirement: US-26 (FR-21 - Blocked account tries to pay: Rejected)
  @Test
  void aBlockedAccountIsRejected() {
    when(customer.getBlockedUntil()).thenReturn(LocalDateTime.now().plusMinutes(5));

    assertFalse(new AccountBlockChecker().isAllowed(customer, new BigDecimal("100")));
  }

  // Requirement: US-23 (FR-19 - the block lasts 10 minutes) and US-26 (unblocked accounts can pay)
  @Test
  void anAccountWhoseBlockHasEndedCanPay() {
    when(customer.getBlockedUntil()).thenReturn(LocalDateTime.now().minusMinutes(1));

    assertTrue(new AccountBlockChecker().isAllowed(customer, new BigDecimal("100")));
  }

  // ---------- VelocityChecker ----------

  // Requirement: US-23 (FR-19 - up to 5 payments in 60 seconds are allowed)
  @Test
  void fivePaymentsInAMinuteAreAllowed() {
    when(paymentRepository.countByCustomerIdAndCreatedAtAfter(eq(1L), any())).thenReturn(5L);

    assertTrue(
        new VelocityChecker(paymentRepository, customerRepository)
            .isAllowed(customer, new BigDecimal("100")));
    verify(customer, never()).blockUntil(any());
  }

  // Requirement: US-23 (FR-19, D-6 - the 6th payment in 60 seconds is rejected and the account is
  // blocked for 10 minutes)
  @Test
  void theSixthPaymentIsRejectedAndTheAccountIsBlockedForTenMinutes() {
    when(paymentRepository.countByCustomerIdAndCreatedAtAfter(eq(1L), any())).thenReturn(6L);

    assertFalse(
        new VelocityChecker(paymentRepository, customerRepository)
            .isAllowed(customer, new BigDecimal("100")));

    ArgumentCaptor<LocalDateTime> until = ArgumentCaptor.forClass(LocalDateTime.class);
    verify(customer).blockUntil(until.capture());
    assertTrue(until.getValue().isAfter(LocalDateTime.now().plusMinutes(9)));
    verify(customerRepository).save(customer);
  }

  // ---------- DailyLimitChecker ----------

  // Requirement: US-22 (FR-18 - amount below 5 EGP is Rejected)
  @Test
  void anAmountBelowTheMinimumIsRejected() {
    assertFalse(
        new DailyLimitChecker(paymentRepository).isAllowed(customer, new BigDecimal("4.99")));
  }

  // Requirement: US-22 (FR-18 - amount above 10,000 EGP is Rejected)
  @Test
  void anAmountAboveTheMaximumIsRejected() {
    assertFalse(
        new DailyLimitChecker(paymentRepository).isAllowed(customer, new BigDecimal("10000.01")));
  }

  // Requirement: US-22 (FR-18, D-4 - a basic account that would exceed 5,000 EGP today is Rejected)
  @Test
  void aBasicAccountOverItsDailyLimitIsRejected() {
    when(customer.getVerificationLevel()).thenReturn(VerificationLevel.BASIC);
    when(paymentRepository.sumAmountSince(eq(1L), any(), any())).thenReturn(new BigDecimal("4000"));

    assertFalse(
        new DailyLimitChecker(paymentRepository).isAllowed(customer, new BigDecimal("1500")));
  }

  // Requirement: US-22 (FR-18 - reaching exactly the limit is allowed)
  @Test
  void aBasicAccountMayReachExactlyItsDailyLimit() {
    when(customer.getVerificationLevel()).thenReturn(VerificationLevel.BASIC);
    when(paymentRepository.sumAmountSince(eq(1L), any(), any())).thenReturn(new BigDecimal("4000"));

    assertTrue(
        new DailyLimitChecker(paymentRepository).isAllowed(customer, new BigDecimal("1000")));
  }

  // Requirement: US-2 (FR-2 - verified customers get a 30,000 EGP daily limit) and US-22
  @Test
  void aVerifiedAccountHasAHigherDailyLimit() {
    when(customer.getVerificationLevel()).thenReturn(VerificationLevel.VERIFIED);
    when(paymentRepository.sumAmountSince(eq(1L), any(), any()))
        .thenReturn(new BigDecimal("25000"));

    assertTrue(
        new DailyLimitChecker(paymentRepository).isAllowed(customer, new BigDecimal("5000")));
  }
}
