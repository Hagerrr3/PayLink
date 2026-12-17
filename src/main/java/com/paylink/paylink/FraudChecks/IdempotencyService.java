package com.paylink.paylink.FraudChecks;

import com.paylink.paylink.AccountsAndWallet.User;
import com.paylink.paylink.Payment.Payment;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class IdempotencyService {

  private final Map<String, IdempotencyRecord> records = new ConcurrentHashMap<>();

  public Payment checkDuplicate(String key, User user) {
    IdempotencyRecord record = records.get(key);
    if (record == null || !record.getUser().equals(user)) {
      return null;
    }
    return record.getPayment();
  }

  public void save(String key, User user, Payment payment) {
    records.putIfAbsent(key, new IdempotencyRecord(key, user, payment));
  }
}
