package com.paylink.paylink.AccountsAndWallet.Accounts.domain;

import com.paylink.paylink.AccountsAndWallet.Accounts.exception.InvalidAccountStateException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

/** ERD entity "Customer". Always starts BASIC and ACTIVE (FR-1). */
@Entity
@Table(name = "customers")
public class Customer {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  @Column(name = "customer_id")
  private Long id;

  @Column(name = "full_name", nullable = false)
  private String fullName;

  @Column(name = "phone_number", nullable = false, unique = true)
  private String phoneNumber;

  @Column(name = "email", nullable = false, unique = true)
  private String email;

  @Column(name = "password_hash", nullable = false)
  private String passwordHash;

  @Enumerated(EnumType.STRING)
  @Column(name = "verification_level", nullable = false)
  private VerificationLevel verificationLevel;

  @Enumerated(EnumType.STRING)
  @Column(name = "status", nullable = false)
  private AccountStatus status;

  @Column(name = "blocked_until")
  private LocalDateTime blockedUntil;

  @Column(name = "created_at", nullable = false, updatable = false)
  private LocalDateTime createdAt;

  protected Customer() {
    // required by JPA
  }

  public Customer(String fullName, String phoneNumber, String email, String passwordHash) {
    this.fullName = DomainGuards.requireText(fullName, "fullName");
    this.phoneNumber = DomainGuards.requireText(phoneNumber, "phoneNumber");
    this.email = DomainGuards.requireText(email, "email");
    this.passwordHash = DomainGuards.requireText(passwordHash, "passwordHash");
    this.verificationLevel = VerificationLevel.BASIC;
    this.status = AccountStatus.ACTIVE;
    this.createdAt = LocalDateTime.now();
  }

  /** Class diagram: User.updateProfile(). */
  public void updateProfile(String fullName, String phoneNumber, String email) {
    this.fullName = DomainGuards.requireText(fullName, "fullName");
    this.phoneNumber = DomainGuards.requireText(phoneNumber, "phoneNumber");
    this.email = DomainGuards.requireText(email, "email");
  }

  /** FR-2: raises the customer from BASIC to VERIFIED. There is no downgrade. */
  public void upgradeToVerified() {
    if (status == AccountStatus.BLOCKED) {
      throw new InvalidAccountStateException("A blocked customer cannot be upgraded");
    }
    if (verificationLevel == VerificationLevel.VERIFIED) {
      throw new InvalidAccountStateException("Customer is already VERIFIED");
    }
    this.verificationLevel = VerificationLevel.VERIFIED;
  }

  public void block() {
    if (status == AccountStatus.BLOCKED) {
      throw new InvalidAccountStateException("Customer is already blocked");
    }
    this.status = AccountStatus.BLOCKED;
  }

  public void unblock() {
    if (status == AccountStatus.ACTIVE && blockedUntil == null) {
      throw new InvalidAccountStateException("Customer is not blocked");
    }
    this.status = AccountStatus.ACTIVE;
    this.blockedUntil = null;
  }

  /** Temporary block, used by the velocity rule. Leaves the manual status untouched. */
  public void blockUntil(LocalDateTime until) {
    if (until == null) {
      throw new IllegalArgumentException("until must not be null");
    }
    this.blockedUntil = until;
  }

  /** Blocked manually (status) or temporarily (blockedUntil still in the future). */
  public boolean isBlockedAt(LocalDateTime now) {
    return status == AccountStatus.BLOCKED || (blockedUntil != null && blockedUntil.isAfter(now));
  }

  public Long getId() {
    return id;
  }

  public String getFullName() {
    return fullName;
  }

  public String getPhoneNumber() {
    return phoneNumber;
  }

  public String getEmail() {
    return email;
  }

  public String getPasswordHash() {
    return passwordHash;
  }

  public VerificationLevel getVerificationLevel() {
    return verificationLevel;
  }

  public AccountStatus getStatus() {
    return status;
  }

  public LocalDateTime getCreatedAt() {
    return createdAt;
  }

  public LocalDateTime getBlockedUntil() {
    return blockedUntil;
  }
}
