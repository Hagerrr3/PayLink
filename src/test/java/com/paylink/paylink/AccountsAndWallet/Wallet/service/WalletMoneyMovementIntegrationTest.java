package com.paylink.paylink.AccountsAndWallet.Wallet.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.paylink.paylink.AccountsAndWallet.Accounts.domain.Customer;
import com.paylink.paylink.AccountsAndWallet.Accounts.repository.CustomerRepository;
import com.paylink.paylink.AccountsAndWallet.Wallet.domain.BalanceType;
import com.paylink.paylink.AccountsAndWallet.Wallet.domain.Hold;
import com.paylink.paylink.AccountsAndWallet.Wallet.domain.LedgerEntryType;
import com.paylink.paylink.AccountsAndWallet.Wallet.domain.TopUpMethod;
import com.paylink.paylink.AccountsAndWallet.Wallet.domain.Wallet;
import com.paylink.paylink.AccountsAndWallet.Wallet.exception.InsufficientFundsException;
import com.paylink.paylink.AccountsAndWallet.Wallet.repository.LedgerEntryRepository;
import com.paylink.paylink.AccountsAndWallet.Wallet.repository.WalletRepository;
import com.paylink.paylink.TestcontainersConfiguration;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * Real PostgreSQL, real transactions (no rollback), because locking and the ledger sums cannot be
 * checked with mocks. Every test creates its own customer, so committed data never clashes.
 */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class WalletMoneyMovementIntegrationTest {

  @Autowired WalletService walletService;
  @Autowired WalletRepository walletRepository;
  @Autowired LedgerEntryRepository ledgerEntryRepository;
  @Autowired CustomerRepository customerRepository;
  @Autowired JdbcTemplate jdbcTemplate;

  private Customer newCustomer() {
    String phone = String.format("010%08d", ThreadLocalRandom.current().nextInt(100_000_000));
    return customerRepository.save(
        new Customer("Test Customer", phone, UUID.randomUUID() + "@example.com", "HASH"));
  }

  /** The Payment module owns payments; a test needs one row because payment_holds references it. */
  private Long newPayment(Long customerId, String amount) {
    Long serviceId =
        jdbcTemplate.queryForObject(
            "select service_id from services order by service_id limit 1", Long.class);
    return jdbcTemplate.queryForObject(
        "insert into payments (payment_reference, customer_id, service_id, bill_reference, "
            + "idempotency_key, amount, service_fee, total_amount) "
            + "values (?, ?, ?, 'TEST-BILL', ?, ?, 0, ?) returning payment_id",
        Long.class,
        "T-" + UUID.randomUUID(),
        customerId,
        serviceId,
        "K-" + UUID.randomUUID(),
        new BigDecimal(amount),
        new BigDecimal(amount));
  }

  @Test
  void twoSimultaneousHoldsOnOneWalletCannotSpendTheSameMoney() throws Exception {
    Customer customer = newCustomer();
    Wallet wallet = walletService.createWalletForCustomer(customer.getId());
    walletService.topUp(wallet.getId(), new BigDecimal("100.00"), TopUpMethod.CARD, null);
    Long firstPayment = newPayment(customer.getId(), "80.00");
    Long secondPayment = newPayment(customer.getId(), "80.00");

    CountDownLatch start = new CountDownLatch(1);
    Callable<Boolean> first = holdAttempt(start, wallet.getId(), firstPayment);
    Callable<Boolean> second = holdAttempt(start, wallet.getId(), secondPayment);
    ExecutorService pool = Executors.newFixedThreadPool(2);
    Future<Boolean> firstResult = pool.submit(first);
    Future<Boolean> secondResult = pool.submit(second);
    start.countDown();
    List<Boolean> outcomes =
        List.of(firstResult.get(30, TimeUnit.SECONDS), secondResult.get(30, TimeUnit.SECONDS));
    pool.shutdown();

    assertThat(outcomes).containsExactlyInAnyOrder(true, false);
    Wallet after = walletRepository.findById(wallet.getId()).orElseThrow();
    assertThat(after.getAvailableBalance()).isEqualByComparingTo("20.00");
    assertThat(after.getHeldBalance()).isEqualByComparingTo("80.00");
  }

  private Callable<Boolean> holdAttempt(CountDownLatch start, Long walletId, Long paymentId) {
    return () -> {
      start.await();
      try {
        walletService.placeHold(walletId, paymentId, new BigDecimal("80.00"));
        return true;
      } catch (InsufficientFundsException e) {
        return false;
      }
    };
  }

  @Test
  void afterAMixOfOperationsEachBalanceEqualsTheSumOfItsLedgerEntries() {
    Customer customer = newCustomer();
    Long walletId = walletService.createWalletForCustomer(customer.getId()).getId();
    walletService.topUp(walletId, new BigDecimal("200.00"), TopUpMethod.CARD, null);
    Hold released =
        walletService.placeHold(
            walletId, newPayment(customer.getId(), "50.00"), new BigDecimal("50.00"));
    Hold charged =
        walletService.placeHold(
            walletId, newPayment(customer.getId(), "30.00"), new BigDecimal("30.00"));

    walletService.releaseHold(released.getId());
    walletService.captureHold(charged.getId());
    walletService.credit(
        walletId, new BigDecimal("10.00"), LedgerEntryType.REFUND, 9001L, "Test refund");

    Wallet wallet = walletRepository.findById(walletId).orElseThrow();
    assertThat(wallet.getAvailableBalance()).isEqualByComparingTo("180.00");
    assertThat(wallet.getHeldBalance()).isEqualByComparingTo("0.00");
    assertThat(wallet.getAvailableBalance())
        .isEqualByComparingTo(
            ledgerEntryRepository.sumAmountByWalletIdAndBalanceType(
                walletId, BalanceType.AVAILABLE));
    assertThat(wallet.getHeldBalance())
        .isEqualByComparingTo(
            ledgerEntryRepository.sumAmountByWalletIdAndBalanceType(walletId, BalanceType.HELD));
  }
}
