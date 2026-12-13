package com.paylink.paylink.FraudChecks;

import com.paylink.paylink.AccountsAndWallet.User;
import java.math.BigDecimal;

public class FraudCheckService {

  private final FraudChecker firstChecker;

  public FraudCheckService(
      AccountBlockChecker accountBlockChecker,
      VelocityChecker velocityChecker,
      DailyLimitChecker dailyLimitChecker) {
    accountBlockChecker.setNext(velocityChecker).setNext(dailyLimitChecker);
    this.firstChecker = accountBlockChecker;
  }

  public boolean validate(User user, BigDecimal amount) {
    return firstChecker.check(user, amount);
  }
}
