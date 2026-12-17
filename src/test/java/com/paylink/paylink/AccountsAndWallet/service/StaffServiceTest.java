package com.paylink.paylink.AccountsAndWallet.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.paylink.paylink.AccountsAndWallet.Accounts.audit.AuditAction;
import com.paylink.paylink.AccountsAndWallet.Accounts.audit.AuditService;
import com.paylink.paylink.AccountsAndWallet.Accounts.domain.StaffRole;
import com.paylink.paylink.AccountsAndWallet.Accounts.domain.StaffUser;
import com.paylink.paylink.AccountsAndWallet.Accounts.exception.AccountNotFoundException;
import com.paylink.paylink.AccountsAndWallet.Accounts.exception.DuplicateAccountException;
import com.paylink.paylink.AccountsAndWallet.Accounts.exception.InsufficientRoleException;
import com.paylink.paylink.AccountsAndWallet.Accounts.repository.StaffUserRepository;
import java.util.Optional;

import com.paylink.paylink.AccountsAndWallet.Accounts.service.StaffAccessGuard;
import com.paylink.paylink.AccountsAndWallet.Accounts.service.StaffService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class StaffServiceTest {

  @Mock StaffUserRepository staffRepository;
  @Mock PasswordEncoder passwordEncoder;
  @Mock
  StaffAccessGuard guard;
  @Mock AuditService auditService;
  @InjectMocks
  StaffService service;

  private void adminActs() {
    StaffUser admin = new StaffUser("Mona", "mona@paylink.eg", "HASH", StaffRole.ADMIN);
    ReflectionTestUtils.setField(admin, "id", 1L);
    when(guard.requireRole(1L, StaffRole.ADMIN)).thenReturn(admin);
  }

  @Test
  void adminCanCreateSupportEmployeeAndTheActionIsAudited() {
    adminActs();
    when(passwordEncoder.encode("Secret123")).thenReturn("ENCODED");
    when(staffRepository.save(any(StaffUser.class)))
        .thenAnswer(
            inv -> {
              StaffUser s = inv.getArgument(0);
              ReflectionTestUtils.setField(s, "id", 8L);
              return s;
            });

    StaffUser created =
        service.createStaff(1L, "Hany", "Hany@PayLink.eg", "Secret123", StaffRole.SUPPORT);

    assertThat(created.hasRole(StaffRole.SUPPORT)).isTrue();
    assertThat(created.getEmail()).isEqualTo("hany@paylink.eg");
    assertThat(created.getPasswordHash()).isEqualTo("ENCODED");
    verify(auditService)
        .record(
            1L,
            AuditAction.STAFF_CREATED,
            "StaffUser",
            8L,
            "Staff account created with role SUPPORT");
  }

  @Test
  void supportCannotCreateStaff() {
    when(guard.requireRole(7L, StaffRole.ADMIN))
        .thenThrow(new InsufficientRoleException("not admin"));

    assertThrows(
        InsufficientRoleException.class,
        () -> service.createStaff(7L, "X", "x@paylink.eg", "Secret123", StaffRole.ADMIN));
    verify(staffRepository, never()).save(any());
    verifyNoInteractions(auditService);
  }

  @Test
  void createStaffRejectsDuplicateEmail() {
    adminActs();
    when(staffRepository.existsByEmail("hany@paylink.eg")).thenReturn(true);

    assertThrows(
        DuplicateAccountException.class,
        () -> service.createStaff(1L, "Hany", "hany@paylink.eg", "Secret123", StaffRole.SUPPORT));
    verify(staffRepository, never()).save(any());
  }

  @Test
  void createStaffRequiresARole() {
    assertThrows(
        IllegalArgumentException.class,
        () -> service.createStaff(1L, "Hany", "hany@paylink.eg", "Secret123", null));
    verifyNoInteractions(guard);
  }

  @Test
  void ensureInitialAdminCreatesAdminWhenNoneExists() {
    when(staffRepository.existsByRole(StaffRole.ADMIN)).thenReturn(false);
    when(passwordEncoder.encode("Secret123")).thenReturn("ENCODED");

    boolean created = service.ensureInitialAdmin("Mona", "mona@paylink.eg", "Secret123");

    assertThat(created).isTrue();
    verify(staffRepository).save(any(StaffUser.class));
  }

  @Test
  void ensureInitialAdminDoesNothingWhenAnAdminAlreadyExists() {
    when(staffRepository.existsByRole(StaffRole.ADMIN)).thenReturn(true);

    assertThat(service.ensureInitialAdmin("Mona", "mona@paylink.eg", "Secret123")).isFalse();
    verify(staffRepository, never()).save(any());
  }

  @Test
  void getByIdThrowsWhenMissing() {
    when(staffRepository.findById(9L)).thenReturn(Optional.empty());

    assertThrows(AccountNotFoundException.class, () -> service.getById(9L));
  }
}
