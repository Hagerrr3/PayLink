package com.paylink.paylink.AccountsAndWallet.Accounts.service;

import static com.paylink.paylink.AccountsAndWallet.Accounts.service.InputRules.normaliseEmail;
import static com.paylink.paylink.AccountsAndWallet.Accounts.service.InputRules.requireReason;
import static com.paylink.paylink.AccountsAndWallet.Accounts.service.InputRules.requireValidPassword;
import static com.paylink.paylink.AccountsAndWallet.Accounts.service.InputRules.trim;

import com.paylink.paylink.AccountsAndWallet.Accounts.domain.Customer;
import com.paylink.paylink.AccountsAndWallet.Accounts.domain.StaffRole;
import com.paylink.paylink.AccountsAndWallet.Accounts.domain.StaffUser;
import com.paylink.paylink.AccountsAndWallet.Accounts.exception.AccountNotFoundException;
import com.paylink.paylink.AccountsAndWallet.Accounts.exception.DuplicateAccountException;
import com.paylink.paylink.AccountsAndWallet.Accounts.repository.CustomerRepository;
import com.paylink.paylink.AccountsAndWallet.Wallet.service.WalletService;
import com.paylink.paylink.AccountsAndWallet.audit.AuditAction;
import com.paylink.paylink.AccountsAndWallet.audit.AuditService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class CustomerService {

  private final CustomerRepository customerRepository;
  private final PasswordEncoder passwordEncoder;
  private final StaffAccessGuard guard;
  private final AuditService auditService;
  private final WalletService walletService;

  public CustomerService(
      CustomerRepository customerRepository,
      PasswordEncoder passwordEncoder,
      StaffAccessGuard guard,
      AuditService auditService,
      WalletService walletService) {
    this.customerRepository = customerRepository;
    this.passwordEncoder = passwordEncoder;
    this.guard = guard;
    this.auditService = auditService;
    this.walletService = walletService;
  }

  /**
   * FR-1: self-registration. The new customer is BASIC and ACTIVE (enforced by the Customer
   * constructor).
   */
  public Customer register(String fullName, String phoneNumber, String email, String rawPassword) {
    requireValidPassword(rawPassword);
    String phone = trim(phoneNumber);
    String normalisedEmail = normaliseEmail(email);
    if (customerRepository.existsByPhoneNumber(phone)) {
      throw new DuplicateAccountException("A customer with this phone number already exists");
    }
    if (customerRepository.existsByEmail(normalisedEmail)) {
      throw new DuplicateAccountException("A customer with this email already exists");
    }
    Customer customer =
        new Customer(trim(fullName), phone, normalisedEmail, passwordEncoder.encode(rawPassword));
    Customer saved = customerRepository.save(customer);
    walletService.createWalletForCustomer(saved.getId());
    return saved;
  }

  @Transactional(readOnly = true)
  public Customer getById(Long customerId) {
    return customerRepository
        .findById(customerId)
        .orElseThrow(() -> new AccountNotFoundException("Customer", customerId));
  }

  public Customer updateProfile(
      Long customerId, String fullName, String phoneNumber, String email) {
    Customer customer = getById(customerId);
    String phone = trim(phoneNumber);
    String normalisedEmail = normaliseEmail(email);
    if (customerRepository.existsByPhoneNumberAndIdNot(phone, customerId)) {
      throw new DuplicateAccountException("Another customer already uses this phone number");
    }
    if (customerRepository.existsByEmailAndIdNot(normalisedEmail, customerId)) {
      throw new DuplicateAccountException("Another customer already uses this email");
    }
    customer.updateProfile(trim(fullName), phone, normalisedEmail);
    customerRepository.save(customer);
    return customer;
  }

  /**
   * FR-2 / UC11: BASIC -> VERIFIED. Real identity checks are simulated: the upgrade is applied
   * immediately.
   */
  public Customer upgradeVerification(Long customerId) {
    Customer customer = getById(customerId);
    customer.upgradeToVerified();
    customerRepository.save(customer);
    return customer;
  }

  /** FR-21 / UC22: only SUPPORT staff may block. */
  public Customer blockCustomer(Long staffId, Long customerId, String reason) {
    String why = requireReason(reason);
    StaffUser staff = guard.requireRole(staffId, StaffRole.SUPPORT);
    Customer customer = getById(customerId);
    customer.block();
    customerRepository.save(customer);
    auditService.record(
        staff.getId(), AuditAction.CUSTOMER_BLOCKED, "Customer", customer.getId(), why);
    return customer;
  }

  public Customer unblockCustomer(Long staffId, Long customerId, String reason) {
    String why = requireReason(reason);
    StaffUser staff = guard.requireRole(staffId, StaffRole.SUPPORT);
    Customer customer = getById(customerId);
    customer.unblock();
    customerRepository.save(customer);
    auditService.record(
        staff.getId(), AuditAction.CUSTOMER_UNBLOCKED, "Customer", customer.getId(), why);
    return customer;
  }
}
