package com.paylink.paylink.AccountsAndWallet.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.paylink.paylink.AccountsAndWallet.Accounts.domain.AccountStatus;
import com.paylink.paylink.AccountsAndWallet.Accounts.domain.Customer;
import com.paylink.paylink.AccountsAndWallet.Accounts.domain.VerificationLevel;
import com.paylink.paylink.AccountsAndWallet.Accounts.repository.CustomerRepository;
import com.paylink.paylink.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(TestcontainersConfiguration.class)
class CustomerRepositoryTest {

  @Autowired
  CustomerRepository repository;

  private Customer customer(String phone, String email) {
    return new Customer("Sara Ali", phone, email, "HASH");
  }

  @Test
  void persistsCustomerWithBasicLevelAndActiveStatus() {
    Customer saved = repository.saveAndFlush(customer("01012345678", "sara@example.com"));

    Customer loaded = repository.findById(saved.getId()).orElseThrow();
    assertThat(loaded.getVerificationLevel()).isEqualTo(VerificationLevel.BASIC);
    assertThat(loaded.getStatus()).isEqualTo(AccountStatus.ACTIVE);
  }

  @Test
  void existsQueriesMatchPhoneAndEmail() {
    Customer saved = repository.saveAndFlush(customer("01012345678", "sara@example.com"));

    assertThat(repository.existsByPhoneNumber("01012345678")).isTrue();
    assertThat(repository.existsByEmail("sara@example.com")).isTrue();
    assertThat(repository.existsByEmail("nobody@example.com")).isFalse();
    assertThat(repository.existsByEmailAndIdNot("sara@example.com", saved.getId())).isFalse();
    assertThat(repository.existsByPhoneNumberAndIdNot("01012345678", saved.getId() + 1)).isTrue();
  }

  @Test
  void databaseRejectsDuplicatePhoneNumbers() {
    repository.saveAndFlush(customer("01012345678", "a@example.com"));

    assertThrows(
        DataIntegrityViolationException.class,
        () -> repository.saveAndFlush(customer("01012345678", "b@example.com")));
  }
}
