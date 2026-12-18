package com.paylink.paylink.FraudChecks;

import com.paylink.paylink.AccountsAndWallet.Accounts.domain.Customer;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import org.springframework.stereotype.Component;

@Component
public class AccountBlockChecker extends FraudChecker {
  @Override
  protected boolean isAllowed(Customer customer, BigDecimal amount) {
    LocalDateTime blockedUntil = customer.getBlockedUntil();
    return blockedUntil == null || !blockedUntil.isAfter(LocalDateTime.now());
  }
}
