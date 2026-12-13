package com.paylink.paylink.FraudChecks;

import com.paylink.paylink.AccountsAndWallet.User;
import java.math.BigDecimal;

public class DailyLimitChecker extends FraudChecker {

  @Override
  protected boolean isAllowed(User user, BigDecimal amount) {
    throw new UnsupportedOperationException("not implemented yet");
  }
}
