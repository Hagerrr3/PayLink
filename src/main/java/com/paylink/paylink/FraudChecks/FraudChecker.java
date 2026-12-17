package com.paylink.paylink.FraudChecks;

import com.paylink.paylink.AccountsAndWallet.Accounts.domain.Customer;
import java.math.BigDecimal;

public abstract class FraudChecker {

  private FraudChecker next;

  public FraudChecker setNext(FraudChecker next) {
    this.next = next;
    return next;
  }

  public boolean check(Customer customer, BigDecimal amount) {
    if (!isAllowed(customer, amount)) {
      return false;
    }
    if (next == null) {
      return true;
    }
    return next.check(customer, amount);
  }

  protected abstract boolean isAllowed(Customer customer, BigDecimal amount);
}
