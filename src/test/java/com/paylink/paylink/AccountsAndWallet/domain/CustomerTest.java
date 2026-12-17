package com.paylink.paylink.AccountsAndWallet.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.paylink.paylink.AccountsAndWallet.Accounts.domain.AccountStatus;
import com.paylink.paylink.AccountsAndWallet.Accounts.domain.Customer;
import com.paylink.paylink.AccountsAndWallet.Accounts.domain.VerificationLevel;
import com.paylink.paylink.AccountsAndWallet.Accounts.exception.InvalidAccountStateException;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;

class CustomerTest {

  private Customer newCustomer() {
    return new Customer("Sara Ali", "01012345678", "sara@example.com", "HASH");
  }

  @Test
  void newCustomerStartsWithBasicVerificationAndActiveStatus() {
    Customer customer = newCustomer();

    assertThat(customer.getVerificationLevel()).isEqualTo(VerificationLevel.BASIC);
    assertThat(customer.getStatus()).isEqualTo(AccountStatus.ACTIVE);
    assertThat(customer.getCreatedAt()).isNotNull();
  }

  @Test
  void constructorRejectsBlankFields() {
    assertThrows(
        IllegalArgumentException.class,
        () -> new Customer(" ", "01012345678", "sara@example.com", "HASH"));
    assertThrows(
        IllegalArgumentException.class,
        () -> new Customer("Sara Ali", null, "sara@example.com", "HASH"));
    assertThrows(
        IllegalArgumentException.class, () -> new Customer("Sara Ali", "01012345678", "", "HASH"));
    assertThrows(
        IllegalArgumentException.class,
        () -> new Customer("Sara Ali", "01012345678", "sara@example.com", null));
  }

  @Test
  void upgradeToVerifiedRaisesLevel() {
    Customer customer = newCustomer();

    customer.upgradeToVerified();

    assertThat(customer.getVerificationLevel()).isEqualTo(VerificationLevel.VERIFIED);
  }

  @Test
  void upgradingAnAlreadyVerifiedCustomerIsRejected() {
    Customer customer = newCustomer();
    customer.upgradeToVerified();

    assertThrows(InvalidAccountStateException.class, customer::upgradeToVerified);
  }

  @Test
  void blockedCustomerCannotBeUpgraded() {
    Customer customer = newCustomer();
    customer.block();

    assertThrows(InvalidAccountStateException.class, customer::upgradeToVerified);
    assertThat(customer.getVerificationLevel()).isEqualTo(VerificationLevel.BASIC);
  }

  @Test
  void blockAndUnblockChangeStatus() {
    Customer customer = newCustomer();

    customer.block();
    assertThat(customer.getStatus()).isEqualTo(AccountStatus.BLOCKED);

    customer.unblock();
    assertThat(customer.getStatus()).isEqualTo(AccountStatus.ACTIVE);
  }

  @Test
  void blockingTwiceOrUnblockingAnActiveCustomerIsRejected() {
    Customer customer = newCustomer();
    assertThrows(InvalidAccountStateException.class, customer::unblock);

    customer.block();
    assertThrows(InvalidAccountStateException.class, customer::block);
  }

  @Test
  void updateProfileChangesNameEmailAndPhoneButNotLevelOrStatus() {
    Customer customer = newCustomer();
    customer.upgradeToVerified();

    customer.updateProfile("Sara Hassan", "01198765432", "sara.h@example.com");

    assertThat(customer.getFullName()).isEqualTo("Sara Hassan");
    assertThat(customer.getPhoneNumber()).isEqualTo("01198765432");
    assertThat(customer.getEmail()).isEqualTo("sara.h@example.com");
    assertThat(customer.getVerificationLevel()).isEqualTo(VerificationLevel.VERIFIED);
    assertThat(customer.getStatus()).isEqualTo(AccountStatus.ACTIVE);
  }

  @Test
  void blockUntilBlocksTemporarilyWithoutChangingStatus() {
    Customer customer = newCustomer();
    LocalDateTime now = LocalDateTime.now();

    customer.blockUntil(now.plusMinutes(10));

    assertThat(customer.getStatus()).isEqualTo(AccountStatus.ACTIVE);
    assertThat(customer.isBlockedAt(now)).isTrue();
    assertThat(customer.isBlockedAt(now.plusMinutes(11))).isFalse();
  }

  @Test
  void manualBlockIsBlockedRegardlessOfTime() {
    Customer customer = newCustomer();
    customer.block();

    assertThat(customer.isBlockedAt(LocalDateTime.now().plusYears(1))).isTrue();
  }

  @Test
  void unblockClearsATemporaryBlock() {
    Customer customer = newCustomer();
    customer.blockUntil(LocalDateTime.now().plusMinutes(10));

    customer.unblock();

    assertThat(customer.getBlockedUntil()).isNull();
    assertThat(customer.isBlockedAt(LocalDateTime.now())).isFalse();
  }
}
