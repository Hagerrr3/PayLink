package com.paylink.paylink.AccountsAndWallet.Accounts.service;

import static com.paylink.paylink.AccountsAndWallet.Accounts.service.InputRules.normaliseEmail;
import static com.paylink.paylink.AccountsAndWallet.Accounts.service.InputRules.requireValidPassword;
import static com.paylink.paylink.AccountsAndWallet.Accounts.service.InputRules.trim;

import com.paylink.paylink.AccountsAndWallet.Accounts.audit.AuditAction;
import com.paylink.paylink.AccountsAndWallet.Accounts.audit.AuditService;
import com.paylink.paylink.AccountsAndWallet.Accounts.domain.StaffRole;
import com.paylink.paylink.AccountsAndWallet.Accounts.domain.StaffUser;
import com.paylink.paylink.AccountsAndWallet.Accounts.exception.AccountNotFoundException;
import com.paylink.paylink.AccountsAndWallet.Accounts.exception.DuplicateAccountException;
import com.paylink.paylink.AccountsAndWallet.Accounts.repository.StaffUserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class StaffService {

  private final StaffUserRepository staffRepository;
  private final PasswordEncoder passwordEncoder;
  private final StaffAccessGuard guard;
  private final AuditService auditService;

  public StaffService(
      StaffUserRepository staffRepository,
      PasswordEncoder passwordEncoder,
      StaffAccessGuard guard,
      AuditService auditService) {
    this.staffRepository = staffRepository;
    this.passwordEncoder = passwordEncoder;
    this.guard = guard;
    this.auditService = auditService;
  }

  /** An ADMIN creates Admin or Support accounts. */
  public StaffUser createStaff(
      Long adminId, String fullName, String email, String rawPassword, StaffRole role) {
    if (role == null) {
      throw new IllegalArgumentException("role must not be null");
    }
    requireValidPassword(rawPassword);
    StaffUser admin = guard.requireRole(adminId, StaffRole.ADMIN);
    String normalisedEmail = normaliseEmail(email);
    if (staffRepository.existsByEmail(normalisedEmail)) {
      throw new DuplicateAccountException("A staff member with this email already exists");
    }
    StaffUser staff =
        staffRepository.save(
            new StaffUser(
                trim(fullName), normalisedEmail, passwordEncoder.encode(rawPassword), role));
    auditService.record(
        admin.getId(),
        AuditAction.STAFF_CREATED,
        "StaffUser",
        staff.getId(),
        "Staff account created with role " + role);
    return staff;
  }

  /**
   * Bootstrap: someone must be able to create the first admin. Creates it only when no ADMIN exists
   * yet. Not audited because there is no acting staff member.
   */
  public boolean ensureInitialAdmin(String fullName, String email, String rawPassword) {
    requireValidPassword(rawPassword);
    if (staffRepository.existsByRole(StaffRole.ADMIN)) {
      return false;
    }
    staffRepository.save(
        new StaffUser(
            trim(fullName),
            normaliseEmail(email),
            passwordEncoder.encode(rawPassword),
            StaffRole.ADMIN));
    return true;
  }

  @Transactional(readOnly = true)
  public StaffUser getById(Long staffId) {
    return staffRepository
        .findById(staffId)
        .orElseThrow(() -> new AccountNotFoundException("Staff member", staffId));
  }
}
