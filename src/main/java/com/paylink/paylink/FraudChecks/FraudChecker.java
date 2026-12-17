package com.paylink.paylink.FraudChecks;

import com.paylink.paylink.AccountsAndWallet.User;
import java.math.BigDecimal;

public abstract class FraudChecker {

  private FraudChecker next;

  public FraudChecker setNext(FraudChecker next) {
    this.next = next;
    return next;
  }

  public boolean check(User user, BigDecimal amount) {
    if (!isAllowed(user, amount)) {
      return false;
    }
    if (next == null) {
      return true;
    }
    return next.check(user, amount);
  }

  protected abstract boolean isAllowed(User user, BigDecimal amount);
}
