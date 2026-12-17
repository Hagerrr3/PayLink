package com.paylink.paylink.AccountsAndWallet.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.paylink.paylink.AccountsAndWallet.Accounts.domain.AccountStatus;
import com.paylink.paylink.AccountsAndWallet.Accounts.domain.StaffRole;
import com.paylink.paylink.AccountsAndWallet.Accounts.domain.StaffUser;
import org.junit.jupiter.api.Test;

class StaffUserTest {

  @Test
  void newStaffUserIsActiveAndKeepsItsRole() {
    StaffUser admin = new StaffUser("Mona Admin", "mona@paylink.eg", "HASH", StaffRole.ADMIN);

    assertThat(admin.getStatus()).isEqualTo(AccountStatus.ACTIVE);
    assertThat(admin.isActive()).isTrue();
    assertThat(admin.hasRole(StaffRole.ADMIN)).isTrue();
    assertThat(admin.hasRole(StaffRole.SUPPORT)).isFalse();
  }

  @Test
  void roleIsRequired() {
    assertThrows(
        IllegalArgumentException.class,
        () -> new StaffUser("Mona Admin", "mona@paylink.eg", "HASH", null));
  }

  @Test
  void blankFieldsAreRejected() {
    assertThrows(
        IllegalArgumentException.class,
        () -> new StaffUser("", "mona@paylink.eg", "HASH", StaffRole.SUPPORT));
    assertThrows(
        IllegalArgumentException.class,
        () -> new StaffUser("Mona Admin", " ", "HASH", StaffRole.SUPPORT));
  }
}
