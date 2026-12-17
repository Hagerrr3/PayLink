package com.paylink.paylink.AccountsAndWallet.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

import com.paylink.paylink.AccountsAndWallet.Accounts.domain.StaffRole;
import com.paylink.paylink.AccountsAndWallet.Accounts.domain.StaffUser;
import com.paylink.paylink.AccountsAndWallet.Accounts.exception.InsufficientRoleException;
import com.paylink.paylink.AccountsAndWallet.Accounts.repository.StaffUserRepository;
import java.util.Optional;

import com.paylink.paylink.AccountsAndWallet.Accounts.service.StaffAccessGuard;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class StaffAccessGuardTest {

  @Mock StaffUserRepository staffRepository;
  @InjectMocks
  StaffAccessGuard guard;

  @Test
  void returnsStaffWhenRoleMatches() {
    StaffUser support = new StaffUser("Hany", "hany@paylink.eg", "HASH", StaffRole.SUPPORT);
    when(staffRepository.findById(5L)).thenReturn(Optional.of(support));

    assertThat(guard.requireRole(5L, StaffRole.SUPPORT)).isSameAs(support);
  }

  @Test
  void rejectsWrongRole() {
    StaffUser support = new StaffUser("Hany", "hany@paylink.eg", "HASH", StaffRole.SUPPORT);
    when(staffRepository.findById(5L)).thenReturn(Optional.of(support));

    assertThrows(InsufficientRoleException.class, () -> guard.requireRole(5L, StaffRole.ADMIN));
  }

  @Test
  void rejectsUnknownStaffId() {
    when(staffRepository.findById(99L)).thenReturn(Optional.empty());

    assertThrows(InsufficientRoleException.class, () -> guard.requireRole(99L, StaffRole.ADMIN));
  }
}
