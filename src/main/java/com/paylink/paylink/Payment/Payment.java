package com.paylink.paylink.Payment;

import com.paylink.paylink.AccountsAndWallet.Accounts.domain.Customer;
import com.paylink.paylink.AccountsAndWallet.Wallet.domain.Wallet;
// import com.paylink.paylink.BillerCatalog.Service;
import com.paylink.paylink.Payment.State.InitiatedState;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public abstract class Payment {
  private Long id;
  private BigDecimal amount;
  private BigDecimal fee;
  private BigDecimal totalAmount;
  private LocalDateTime createdAt;

  private PaymentState currentState;
  //     private Hold hold;
  private Customer initiatedBy;
  //     private AgentRole processedBy;
  private Wallet wallet;

  public Payment(Long id, BigDecimal amount, BigDecimal fee, Customer initiatedBy, Wallet wallet) {
    this.id = id;
    this.amount = amount;
    this.fee = fee;
    this.totalAmount = amount.add(fee);
    this.createdAt = LocalDateTime.now();
    this.initiatedBy = initiatedBy;
    this.wallet = wallet;
    this.currentState = new InitiatedState();
  }

  public void holdFunds() {
    currentState.holdFunds(this);
  }

  public void reject() {
    currentState.reject(this);
  }

  public void submit() {
    currentState.submit(this);
  }

  public void complete() {
    currentState.complete(this);
  }

  public void fail() {
    currentState.fail(this);
  }

  public void markUnknown() {
    currentState.markUnknown(this);
  }

  public void refund() {
    currentState.refund(this);
  }

  public void changeState(PaymentState state) {
    this.currentState = state;
  }

  public Long getId() {
    return id;
  }

  public BigDecimal getAmount() {
    return amount;
  }

  public BigDecimal getFee() {
    return fee;
  }

  public BigDecimal getTotalAmount() {
    return totalAmount;
  }

  public LocalDateTime getCreatedAt() {
    return createdAt;
  }

  public PaymentState getCurrentState() {
    return currentState;
  }

  //     // public Hold getHold() { return hold; }
  //     // public void setHold(Hold hold) { this.hold = hold; }
  public Customer getInitiatedBy() {
    return initiatedBy;
  }

  //     // public AgentRole getProcessedBy() { return processedBy; }
  //     // public void setProcessedBy(AgentRole processedBy) { this.processedBy = processedBy; }
  public Wallet getWallet() {
    return wallet;
  }
}
