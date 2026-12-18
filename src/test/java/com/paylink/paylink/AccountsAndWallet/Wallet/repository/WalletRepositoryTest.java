package com.paylink.paylink.AccountsAndWallet.Wallet.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.paylink.paylink.AccountsAndWallet.Accounts.domain.Agent;
import com.paylink.paylink.AccountsAndWallet.Accounts.domain.Customer;
import com.paylink.paylink.AccountsAndWallet.Accounts.repository.AgentRepository;
import com.paylink.paylink.AccountsAndWallet.Accounts.repository.CustomerRepository;
import com.paylink.paylink.AccountsAndWallet.Wallet.domain.*;
import com.paylink.paylink.TestcontainersConfiguration;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(TestcontainersConfiguration.class)
class WalletRepositoryTest {

  @Autowired WalletRepository walletRepository;
  @Autowired LedgerEntryRepository ledgerEntryRepository;
  @Autowired CustomerRepository customerRepository;
  @Autowired AgentRepository agentRepository;

  private Customer savedCustomer() {
    return customerRepository.saveAndFlush(
        new Customer("Sara Ali", "01012345678", "sara@example.com", "HASH"));
  }

  @Test
  void persistsWalletsForACustomerAndAnAgentWithZeroBalances() {
    Customer customer = savedCustomer();
    Agent agent =
        agentRepository.saveAndFlush(
            new Agent("Omar Samy", "01112345678", "Omar Market", "12 Tahrir St", "HASH"));

    walletRepository.saveAndFlush(Wallet.forCustomer(customer.getId()));
    Wallet agentWallet = walletRepository.saveAndFlush(Wallet.forAgent(agent.getId()));

    assertThat(walletRepository.findByCustomerId(customer.getId())).isPresent();
    Wallet locked = walletRepository.findByIdForUpdate(agentWallet.getId()).orElseThrow();
    assertThat(locked.getAgentId()).isEqualTo(agent.getId());
    assertThat(locked.getAvailableBalance()).isEqualByComparingTo("0.00");
    assertThat(locked.getStatus()).isEqualTo(WalletStatus.ACTIVE);
  }

  @Test
  void databaseAllowsOnlyOneWalletPerCustomer() {
    Customer customer = savedCustomer();
    walletRepository.saveAndFlush(Wallet.forCustomer(customer.getId()));

    assertThrows(
        DataIntegrityViolationException.class,
        () -> walletRepository.saveAndFlush(Wallet.forCustomer(customer.getId())));
  }

  @Test
  void ledgerEntriesComeBackNewestFirst() {
    Wallet wallet = walletRepository.saveAndFlush(Wallet.forCustomer(savedCustomer().getId()));
    LedgerEntry older =
        ledgerEntryRepository.saveAndFlush(
            new LedgerEntry(
                wallet.getId(),
                LedgerEntryType.TOPUP,
                BalanceType.AVAILABLE,
                new BigDecimal("100.00"),
                ReferenceType.TOPUP,
                1L,
                "Wallet top-up"));
    LedgerEntry newer =
        ledgerEntryRepository.saveAndFlush(
            new LedgerEntry(
                wallet.getId(),
                LedgerEntryType.TOPUP,
                BalanceType.AVAILABLE,
                new BigDecimal("50.00"),
                ReferenceType.TOPUP,
                2L,
                "Wallet top-up"));

    List<LedgerEntry> history =
        ledgerEntryRepository.findByWalletIdOrderByCreatedAtDescIdDesc(wallet.getId());

    assertThat(history)
        .extracting(LedgerEntry::getId)
        .containsExactly(newer.getId(), older.getId());
  }
}
