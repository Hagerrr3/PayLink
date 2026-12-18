package com.paylink.paylink.AccountsAndWallet.Wallet.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.paylink.paylink.AccountsAndWallet.Accounts.exception.InvalidAccountStateException;
import com.paylink.paylink.AccountsAndWallet.Wallet.exception.InsufficientFundsException;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class WalletTest {

  @Test
  void forCustomerCreatesAnActiveEmptyWallet() {
    Wallet wallet = Wallet.forCustomer(3L);

    assertThat(wallet.getCustomerId()).isEqualTo(3L);
    assertThat(wallet.getAgentId()).isNull();
    assertThat(wallet.getAvailableBalance()).isEqualByComparingTo("0.00");
    assertThat(wallet.getHeldBalance()).isEqualByComparingTo("0.00");
    assertThat(wallet.getStatus()).isEqualTo(WalletStatus.ACTIVE);
    assertThat(wallet.getCreatedAt()).isNotNull();
  }

  @Test
  void forAgentCreatesAnActiveEmptyWallet() {
    Wallet wallet = Wallet.forAgent(4L);

    assertThat(wallet.getAgentId()).isEqualTo(4L);
    assertThat(wallet.getCustomerId()).isNull();
    assertThat(wallet.getAvailableBalance()).isEqualByComparingTo("0.00");
    assertThat(wallet.getHeldBalance()).isEqualByComparingTo("0.00");
    assertThat(wallet.getStatus()).isEqualTo(WalletStatus.ACTIVE);
  }

  @Test
  void depositIncreasesTheAvailableBalanceOnly() {
    Wallet wallet = Wallet.forCustomer(3L);

    wallet.deposit(new BigDecimal("100.00"));
    wallet.deposit(new BigDecimal("50.50"));

    assertThat(wallet.getAvailableBalance()).isEqualByComparingTo("150.50");
    assertThat(wallet.getHeldBalance()).isEqualByComparingTo("0.00");
  }

  @Test
  void depositRejectsMissingNonPositiveAndTooPreciseAmounts() {
    Wallet wallet = Wallet.forCustomer(3L);

    assertThrows(IllegalArgumentException.class, () -> wallet.deposit(null));
    assertThrows(IllegalArgumentException.class, () -> wallet.deposit(BigDecimal.ZERO));
    assertThrows(IllegalArgumentException.class, () -> wallet.deposit(new BigDecimal("-5.00")));
    assertThrows(IllegalArgumentException.class, () -> wallet.deposit(new BigDecimal("10.005")));
    assertThat(wallet.getAvailableBalance()).isEqualByComparingTo("0.00");
  }

  private Wallet fundedWallet(String balance) {
    Wallet wallet = Wallet.forCustomer(3L);
    ReflectionTestUtils.setField(wallet, "id", 10L);
    wallet.deposit(new BigDecimal(balance));
    return wallet;
  }

  @Test
  void placeHoldMovesMoneyFromAvailableToHeldAndReturnsAHeldHold() {
    Wallet wallet = fundedWallet("100.00");

    Hold hold = wallet.placeHold(77L, new BigDecimal("80.00"));

    assertThat(wallet.getAvailableBalance()).isEqualByComparingTo("20.00");
    assertThat(wallet.getHeldBalance()).isEqualByComparingTo("80.00");
    assertThat(hold.getStatus()).isEqualTo(HoldStatus.HELD);
    assertThat(hold.getWalletId()).isEqualTo(10L);
    assertThat(hold.getPaymentId()).isEqualTo(77L);
    assertThat(hold.getAmount()).isEqualByComparingTo("80.00");
  }

  @Test
  void placeHoldRejectsAnAmountAboveTheAvailableBalance() {
    Wallet wallet = fundedWallet("50.00");

    assertThrows(
        InsufficientFundsException.class, () -> wallet.placeHold(77L, new BigDecimal("80.00")));

    assertThat(wallet.getAvailableBalance()).isEqualByComparingTo("50.00");
    assertThat(wallet.getHeldBalance()).isEqualByComparingTo("0.00");
  }

  @Test
  void captureHoldRemovesTheHeldMoneyAndConvertsTheHold() {
    Wallet wallet = fundedWallet("100.00");
    Hold hold = wallet.placeHold(77L, new BigDecimal("80.00"));

    wallet.captureHold(hold);

    assertThat(wallet.getHeldBalance()).isEqualByComparingTo("0.00");
    assertThat(wallet.getAvailableBalance()).isEqualByComparingTo("20.00");
    assertThat(hold.getStatus()).isEqualTo(HoldStatus.CONVERTED);
  }

  @Test
  void releaseHoldReturnsTheHeldMoneyToTheAvailableBalance() {
    Wallet wallet = fundedWallet("100.00");
    Hold hold = wallet.placeHold(77L, new BigDecimal("80.00"));

    wallet.releaseHold(hold);

    assertThat(wallet.getHeldBalance()).isEqualByComparingTo("0.00");
    assertThat(wallet.getAvailableBalance()).isEqualByComparingTo("100.00");
    assertThat(hold.getStatus()).isEqualTo(HoldStatus.RELEASED);
    assertThat(hold.getReleasedAt()).isNotNull();
  }

  @Test
  void aHoldCanOnlyBeCapturedOrReleasedOnce() {
    Wallet wallet = fundedWallet("100.00");
    Hold hold = wallet.placeHold(77L, new BigDecimal("80.00"));
    wallet.captureHold(hold);

    assertThrows(InvalidAccountStateException.class, () -> wallet.releaseHold(hold));
    assertThrows(InvalidAccountStateException.class, () -> wallet.captureHold(hold));

    assertThat(wallet.getHeldBalance()).isEqualByComparingTo("0.00");
    assertThat(wallet.getAvailableBalance()).isEqualByComparingTo("20.00");
  }
}
