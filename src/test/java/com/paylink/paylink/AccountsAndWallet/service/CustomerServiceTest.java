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
import com.paylink.paylink.AccountsAndWallet.Accounts.domain.AccountStatus;
import com.paylink.paylink.AccountsAndWallet.Accounts.domain.Customer;
import com.paylink.paylink.AccountsAndWallet.Accounts.domain.StaffRole;
import com.paylink.paylink.AccountsAndWallet.Accounts.domain.StaffUser;
import com.paylink.paylink.AccountsAndWallet.Accounts.domain.VerificationLevel;
import com.paylink.paylink.AccountsAndWallet.Accounts.exception.AccountNotFoundException;
import com.paylink.paylink.AccountsAndWallet.Accounts.exception.DuplicateAccountException;
import com.paylink.paylink.AccountsAndWallet.Accounts.exception.InsufficientRoleException;
import com.paylink.paylink.AccountsAndWallet.Accounts.repository.CustomerRepository;
import java.util.Optional;

import com.paylink.paylink.AccountsAndWallet.Accounts.service.CustomerService;
import com.paylink.paylink.AccountsAndWallet.Accounts.service.StaffAccessGuard;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class CustomerServiceTest {

  @Mock CustomerRepository customerRepository;
  @Mock PasswordEncoder passwordEncoder;
  @Mock
  StaffAccessGuard guard;
  @Mock AuditService auditService;
  @InjectMocks
  CustomerService service;

  private Customer existingCustomer() {
    Customer customer = new Customer("Sara Ali", "01012345678", "sara@example.com", "HASH");
    ReflectionTestUtils.setField(customer, "id", 1L);
    when(customerRepository.findById(1L)).thenReturn(Optional.of(customer));
    return customer;
  }

  private StaffUser supportStaff() {
    StaffUser support = new StaffUser("Hany", "hany@paylink.eg", "HASH", StaffRole.SUPPORT);
    ReflectionTestUtils.setField(support, "id", 7L);
    when(guard.requireRole(7L, StaffRole.SUPPORT)).thenReturn(support);
    return support;
  }

  // ---- registration (FR-1) ----

  @Test
  void registerCreatesActiveBasicCustomerWithHashedPasswordAndNormalisedEmail() {
    when(passwordEncoder.encode("Secret123")).thenReturn("ENCODED");
    when(customerRepository.save(any(Customer.class))).thenAnswer(inv -> inv.getArgument(0));

    Customer saved =
        service.register(" Sara Ali ", "01012345678", " Sara@Example.com ", "Secret123");

    assertThat(saved.getVerificationLevel()).isEqualTo(VerificationLevel.BASIC);
    assertThat(saved.getStatus()).isEqualTo(AccountStatus.ACTIVE);
    assertThat(saved.getPasswordHash()).isEqualTo("ENCODED");
    assertThat(saved.getEmail()).isEqualTo("sara@example.com");
    assertThat(saved.getFullName()).isEqualTo("Sara Ali");
  }

  @Test
  void registerRejectsDuplicatePhone() {
    when(customerRepository.existsByPhoneNumber("01012345678")).thenReturn(true);

    assertThrows(
        DuplicateAccountException.class,
        () -> service.register("Sara Ali", "01012345678", "sara@example.com", "Secret123"));
    verify(customerRepository, never()).save(any());
  }

  @Test
  void registerRejectsDuplicateEmail() {
    when(customerRepository.existsByEmail("sara@example.com")).thenReturn(true);

    assertThrows(
        DuplicateAccountException.class,
        () -> service.register("Sara Ali", "01012345678", "sara@example.com", "Secret123"));
    verify(customerRepository, never()).save(any());
  }

  @Test
  void registerRejectsShortPassword() {
    assertThrows(
        IllegalArgumentException.class,
        () -> service.register("Sara Ali", "01012345678", "sara@example.com", "short"));
    verifyNoInteractions(customerRepository);
  }

  // ---- lookup ----

  @Test
  void getByIdThrowsWhenCustomerDoesNotExist() {
    when(customerRepository.findById(42L)).thenReturn(Optional.empty());

    assertThrows(AccountNotFoundException.class, () -> service.getById(42L));
  }

  // ---- verification level (FR-2) ----

  @Test
  void upgradeVerificationMakesCustomerVerifiedAndSavesIt() {
    Customer customer = existingCustomer();

    Customer result = service.upgradeVerification(1L);

    assertThat(result.getVerificationLevel()).isEqualTo(VerificationLevel.VERIFIED);
    verify(customerRepository).save(customer);
  }

  // ---- profile ----

  @Test
  void updateProfileChangesTheDetails() {
    Customer customer = existingCustomer();

    service.updateProfile(1L, "Sara Hassan", "01198765432", "SARA.H@example.com");

    assertThat(customer.getFullName()).isEqualTo("Sara Hassan");
    assertThat(customer.getEmail()).isEqualTo("sara.h@example.com");
    verify(customerRepository).save(customer);
  }

  @Test
  void updateProfileRejectsEmailUsedByAnotherCustomer() {
    existingCustomer();
    when(customerRepository.existsByEmailAndIdNot("taken@example.com", 1L)).thenReturn(true);

    assertThrows(
        DuplicateAccountException.class,
        () -> service.updateProfile(1L, "Sara Ali", "01012345678", "taken@example.com"));
    verify(customerRepository, never()).save(any());
  }

  // ---- block / unblock (FR-21) ----

  @Test
  void supportCanBlockCustomerAndTheActionIsAudited() {
    Customer customer = existingCustomer();
    supportStaff();

    service.blockCustomer(7L, 1L, "Suspected fraud");

    assertThat(customer.getStatus()).isEqualTo(AccountStatus.BLOCKED);
    verify(customerRepository).save(customer);
    verify(auditService)
        .record(7L, AuditAction.CUSTOMER_BLOCKED, "Customer", 1L, "Suspected fraud");
  }

  @Test
  void supportCanUnblockCustomerAndTheActionIsAudited() {
    Customer customer = existingCustomer();
    customer.block();
    supportStaff();

    service.unblockCustomer(7L, 1L, "Identity confirmed");

    assertThat(customer.getStatus()).isEqualTo(AccountStatus.ACTIVE);
    verify(auditService)
        .record(7L, AuditAction.CUSTOMER_UNBLOCKED, "Customer", 1L, "Identity confirmed");
  }

  @Test
  void nonSupportStaffCannotBlockAndNothingIsChangedOrAudited() {
    when(guard.requireRole(3L, StaffRole.SUPPORT))
        .thenThrow(new InsufficientRoleException("not support"));

    assertThrows(InsufficientRoleException.class, () -> service.blockCustomer(3L, 1L, "reason"));
    verify(customerRepository, never()).save(any());
    verifyNoInteractions(auditService);
  }

  @Test
  void blockRequiresAReason() {
    assertThrows(IllegalArgumentException.class, () -> service.blockCustomer(7L, 1L, "  "));
    verifyNoInteractions(guard, auditService);
  }
}
