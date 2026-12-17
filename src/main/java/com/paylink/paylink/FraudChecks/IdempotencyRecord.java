package com.paylink.paylink.FraudChecks;

import com.paylink.paylink.AccountsAndWallet.User;
import com.paylink.paylink.Payment.Payment;

public class IdempotencyRecord {
  private String key;
  private User user;
  private Payment payment;

  public IdempotencyRecord(String key, User user, Payment payment) {
    this.key = key;
    this.user = user;
    this.payment = payment;
  }

  public String getKey() {
    return key;
  }

  public User getUser() {
    return user;
  }

  public Payment getPayment() {
    return payment;
  }
}
