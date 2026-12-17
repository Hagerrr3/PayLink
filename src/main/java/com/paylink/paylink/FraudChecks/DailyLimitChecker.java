package com.paylink.paylink.FraudChecks;

import com.paylink.paylink.AccountsAndWallet.Accounts.domain.Customer;
import java.math.BigDecimal;

public class DailyLimitChecker extends FraudChecker {

  @Override
  protected boolean isAllowed(Customer customer, BigDecimal amount) {
    throw new UnsupportedOperationException("not implemented yet");
  }
}
