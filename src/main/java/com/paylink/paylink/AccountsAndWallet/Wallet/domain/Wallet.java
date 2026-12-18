package com.paylink.paylink.AccountsAndWallet.Wallet.domain;

import com.paylink.paylink.AccountsAndWallet.Wallet.exception.InsufficientFundsException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * ERD entity "Wallet": belongs to exactly one customer or one agent. The ledger is the source of
 * truth; the two balances are a cache that is only changed together with a ledger entry (see the
 * wallet ADR).
 */
@Entity
@Table(name = "wallets")
public class Wallet {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  @Column(name = "wallet_id")
  private Long id;

  @Column(name = "customer_id")
  private Long customerId;

  @Column(name = "agent_id")
  private Long agentId;

  @Column(name = "available_balance", nullable = false, precision = 19, scale = 2)
  private BigDecimal availableBalance;

  @Column(name = "held_balance", nullable = false, precision = 19, scale = 2)
  private BigDecimal heldBalance;

  @Enumerated(EnumType.STRING)
  @Column(name = "status", nullable = false)
  private WalletStatus status;

  @Column(name = "created_at", nullable = false, updatable = false)
  private LocalDateTime createdAt;

  protected Wallet() {
    // required by JPA
  }

  private Wallet(Long customerId, Long agentId) {
    this.customerId = customerId;
    this.agentId = agentId;
    this.availableBalance = BigDecimal.ZERO.setScale(2);
    this.heldBalance = BigDecimal.ZERO.setScale(2);
    this.status = WalletStatus.ACTIVE;
    this.createdAt = LocalDateTime.now();
  }

  public static Wallet forCustomer(Long customerId) {
    if (customerId == null) {
      throw new IllegalArgumentException("customerId must not be null");
    }
    return new Wallet(customerId, null);
  }

  public static Wallet forAgent(Long agentId) {
    if (agentId == null) {
      throw new IllegalArgumentException("agentId must not be null");
    }
    return new Wallet(null, agentId);
  }

  /** Class diagram: Wallet.deposit(amount). Adds money to the available balance. */
  public void deposit(BigDecimal amount) {
    requireValidAmount(amount);
    this.availableBalance = this.availableBalance.add(amount).setScale(2);
  }

  /**
   * Class diagram: Wallet.placeHold(amount). Reserves money for a payment: available goes down,
   * held goes up.
   */
  public Hold placeHold(Long paymentId, BigDecimal amount) {
    requireValidAmount(amount);
    if (availableBalance.compareTo(amount) < 0) {
      throw new InsufficientFundsException(
          "Available balance " + availableBalance + " is below the amount to hold " + amount);
    }
    this.availableBalance = this.availableBalance.subtract(amount).setScale(2);
    this.heldBalance = this.heldBalance.add(amount).setScale(2);
    return new Hold(id, paymentId, amount.setScale(2));
  }

  /**
   * Class diagram: Wallet.captureHold(hold). The held money leaves the wallet as a final charge.
   */
  public void captureHold(Hold hold) {
    hold.capture();
    this.heldBalance = this.heldBalance.subtract(hold.getAmount());
  }

  /** Class diagram: Wallet.releaseHold(hold). The held money returns to the available balance. */
  public void releaseHold(Hold hold) {
    hold.release();
    this.heldBalance = this.heldBalance.subtract(hold.getAmount());
    this.availableBalance = this.availableBalance.add(hold.getAmount());
  }

  private static void requireValidAmount(BigDecimal amount) {
    if (amount == null || amount.signum() <= 0) {
      throw new IllegalArgumentException("amount must be greater than zero");
    }
    if (amount.stripTrailingZeros().scale() > 2) {
      throw new IllegalArgumentException("amount must have at most 2 decimal places");
    }
  }

  public Long getId() {
    return id;
  }

  public Long getCustomerId() {
    return customerId;
  }

  public Long getAgentId() {
    return agentId;
  }

  public BigDecimal getAvailableBalance() {
    return availableBalance;
  }

  public BigDecimal getHeldBalance() {
    return heldBalance;
  }

  public WalletStatus getStatus() {
    return status;
  }

  public LocalDateTime getCreatedAt() {
    return createdAt;
  }
}
