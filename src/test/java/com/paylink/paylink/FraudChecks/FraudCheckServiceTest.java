package com.paylink.paylink.FraudChecks;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

import com.paylink.paylink.AccountsAndWallet.Accounts.domain.Customer;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

public class FraudCheckServiceTest {

  private final Customer customer = mock(Customer.class);
  private final BigDecimal amount = new BigDecimal("100.00");

  private AccountBlockChecker blockChecker(boolean allowed, List<String> calls) {
    return new AccountBlockChecker() {
      @Override
      protected boolean isAllowed(Customer customer, BigDecimal amount) {
        calls.add("block");
        return allowed;
      }
    };
  }

  private VelocityChecker velocityChecker(boolean allowed, List<String> calls) {
    return new VelocityChecker() {
      @Override
      protected boolean isAllowed(Customer customer, BigDecimal amount) {
        calls.add("velocity");
        return allowed;
      }
    };
  }

  private DailyLimitChecker dailyChecker(boolean allowed, List<String> calls) {
    return new DailyLimitChecker() {
      @Override
      protected boolean isAllowed(Customer customer, BigDecimal amount) {
        calls.add("daily");
        return allowed;
      }
    };
  }

  // Requirements: US-9 (FR-9) payment proceeds when fraud checks pass
  @Test
  void serviceAllowsWhenAllThreeCheckersAllow() {
    List<String> calls = new ArrayList<>();
    FraudCheckService service =
        new FraudCheckService(
            blockChecker(true, calls), velocityChecker(true, calls), dailyChecker(true, calls));

    assertTrue(service.validate(customer, amount));
  }

  // Requirements: US-26 (FR-21) a blocked account's payment is Rejected
  @Test
  void serviceRejectsABlockedAccountWithoutAskingTheOthers() {
    List<String> calls = new ArrayList<>();
    FraudCheckService service =
        new FraudCheckService(
            blockChecker(false, calls), velocityChecker(true, calls), dailyChecker(true, calls));

    assertFalse(service.validate(customer, amount));
    assertEquals(List.of("block"), calls);
  }

  // Requirements: US-23 (FR-19) velocity rule, D-6 all attempts count
  @Test
  void serviceRejectsWhenVelocityRejects() {
    List<String> calls = new ArrayList<>();
    FraudCheckService service =
        new FraudCheckService(
            blockChecker(true, calls), velocityChecker(false, calls), dailyChecker(true, calls));

    assertFalse(service.validate(customer, amount));
    assertEquals(List.of("block", "velocity"), calls);
  }

  // Requirements: US-22 (FR-18) daily limit, D-4 held payments count
  @Test
  void serviceRejectsWhenTheDailyLimitRejects() {
    List<String> calls = new ArrayList<>();
    FraudCheckService service =
        new FraudCheckService(
            blockChecker(true, calls), velocityChecker(true, calls), dailyChecker(false, calls));

    assertFalse(service.validate(customer, amount));
    assertEquals(List.of("block", "velocity", "daily"), calls);
  }
}
