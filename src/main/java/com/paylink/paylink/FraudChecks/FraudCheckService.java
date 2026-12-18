package com.paylink.paylink.FraudChecks;

import com.paylink.paylink.AccountsAndWallet.Accounts.domain.Customer;
import java.math.BigDecimal;

@org.springframework.stereotype.Service
public class FraudCheckService {

  private final FraudChecker firstChecker;

  public FraudCheckService(
      AccountBlockChecker accountBlockChecker,
      VelocityChecker velocityChecker,
      DailyLimitChecker dailyLimitChecker) {
    accountBlockChecker.setNext(velocityChecker).setNext(dailyLimitChecker);
    this.firstChecker = accountBlockChecker;
  }

  public boolean validate(Customer customer, BigDecimal amount) {
    return firstChecker.check(customer, amount);
  }
}
