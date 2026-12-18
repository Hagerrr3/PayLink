package com.paylink.paylink.FraudChecks;

import com.paylink.paylink.AccountsAndWallet.Accounts.domain.Customer;
import com.paylink.paylink.Payment.Payment;

public class IdempotencyRecord {
  private String key;
  private Customer customer;
  private Payment payment;

  public IdempotencyRecord(String key, Customer customer, Payment payment) {
    this.key = key;
    this.customer = customer;
    this.payment = payment;
  }

  public String getKey() {
    return key;
  }

  public Customer getUser() {
    return customer;
  }

  public Payment getPayment() {
    return payment;
  }
}
