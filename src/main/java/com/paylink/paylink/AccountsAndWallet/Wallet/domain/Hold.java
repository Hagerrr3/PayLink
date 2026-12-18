package com.paylink.paylink.AccountsAndWallet.Wallet.domain;

import com.paylink.paylink.AccountsAndWallet.Accounts.exception.InvalidAccountStateException;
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
 * ERD entity "PaymentHold": money reserved for one payment (FR-12). Only a Wallet creates, captures
 * or releases a hold, so the balances and the hold never disagree.
 */
@Entity
@Table(name = "payment_holds")
public class Hold {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  @Column(name = "hold_id")
  private Long id;

  @Column(name = "payment_id", nullable = false)
  private Long paymentId;

  @Column(name = "wallet_id", nullable = false)
  private Long walletId;

  @Column(name = "amount", nullable = false, precision = 19, scale = 2)
  private BigDecimal amount;

  @Enumerated(EnumType.STRING)
  @Column(name = "status", nullable = false)
  private HoldStatus status;

  @Column(name = "created_at", nullable = false, updatable = false)
  private LocalDateTime createdAt;

  @Column(name = "released_at")
  private LocalDateTime releasedAt;

  protected Hold() {
    // required by JPA
  }

  Hold(Long walletId, Long paymentId, BigDecimal amount) {
    this.walletId = walletId;
    this.paymentId = paymentId;
    this.amount = amount;
    this.status = HoldStatus.HELD;
    this.createdAt = LocalDateTime.now();
  }

  /** Class diagram: Hold.capture(). The held money becomes a final charge. */
  void capture() {
    requireHeld();
    this.status = HoldStatus.CONVERTED;
  }

  /** Class diagram: Hold.release(). The held money goes back to the wallet. */
  void release() {
    requireHeld();
    this.status = HoldStatus.RELEASED;
    this.releasedAt = LocalDateTime.now();
  }

  private void requireHeld() {
    if (status != HoldStatus.HELD) {
      throw new InvalidAccountStateException("Hold is already " + status);
    }
  }

  public Long getId() {
    return id;
  }

  public Long getPaymentId() {
    return paymentId;
  }

  public Long getWalletId() {
    return walletId;
  }

  public BigDecimal getAmount() {
    return amount;
  }

  public HoldStatus getStatus() {
    return status;
  }

  public LocalDateTime getCreatedAt() {
    return createdAt;
  }

  public LocalDateTime getReleasedAt() {
    return releasedAt;
  }
}
