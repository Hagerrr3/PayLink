package com.paylink.paylink.AccountsAndWallet.Wallet.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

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
}
