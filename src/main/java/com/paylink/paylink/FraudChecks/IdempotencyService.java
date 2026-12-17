package com.paylink.paylink.FraudChecks;

import com.paylink.paylink.AccountsAndWallet.Accounts.domain.Customer;
import com.paylink.paylink.Payment.Payment;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class IdempotencyService {

  private final Map<String, IdempotencyRecord> records = new ConcurrentHashMap<>();

  public Payment checkDuplicate(String key, Customer customer) {
    IdempotencyRecord record = records.get(key);
    if (record == null || !record.getUser().equals(customer)) {
      return null;
    }
    return record.getPayment();
  }

  public void save(String key, Customer customer, Payment payment) {
    records.putIfAbsent(key, new IdempotencyRecord(key, customer, payment));
  }
}
