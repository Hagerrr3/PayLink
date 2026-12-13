package com.paylink.paylink.FraudChecks;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

import com.paylink.paylink.AccountsAndWallet.User;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

public class FraudCheckServiceTest {

  private final User user = mock(User.class);
  private final BigDecimal amount = new BigDecimal("100.00");

  // Fake checkers: they answer yes or no and write their name in the list when asked.

  private FraudChecker checker(String name, boolean allowed, List<String> calls) {
    return new FraudChecker() {
      @Override
      protected boolean isAllowed(User user, BigDecimal amount) {
        calls.add(name);
        return allowed;
      }
    };
  }

  private AccountBlockChecker blockChecker(boolean allowed, List<String> calls) {
    return new AccountBlockChecker() {
      @Override
      protected boolean isAllowed(User user, BigDecimal amount) {
        calls.add("block");
        return allowed;
      }
    };
  }

  private VelocityChecker velocityChecker(boolean allowed, List<String> calls) {
    return new VelocityChecker() {
      @Override
      protected boolean isAllowed(User user, BigDecimal amount) {
        calls.add("velocity");
        return allowed;
      }
    };
  }

  private DailyLimitChecker dailyChecker(boolean allowed, List<String> calls) {
    return new DailyLimitChecker() {
      @Override
      protected boolean isAllowed(User user, BigDecimal amount) {
        calls.add("daily");
        return allowed;
      }
    };
  }

  // ---- The chain itself (FraudChecker) ----

  @Test
  void chainPassesWhenEveryCheckerAllows() {
    List<String> calls = new ArrayList<>();
    FraudChecker first = checker("A", true, calls);
    first.setNext(checker("B", true, calls)).setNext(checker("C", true, calls));

    assertTrue(first.check(user, amount));
    assertEquals(List.of("A", "B", "C"), calls);
  }

  @Test
  void chainStopsAtTheFirstRejection() {
    List<String> calls = new ArrayList<>();
    FraudChecker first = checker("A", true, calls);
    first.setNext(checker("B", false, calls)).setNext(checker("C", true, calls));

    assertFalse(first.check(user, amount));
    assertEquals(List.of("A", "B"), calls);
  }

  @Test
  void chainRejectsWhenTheLastCheckerRejects() {
    List<String> calls = new ArrayList<>();
    FraudChecker first = checker("A", true, calls);
    first.setNext(checker("B", true, calls)).setNext(checker("C", false, calls));

    assertFalse(first.check(user, amount));
    assertEquals(List.of("A", "B", "C"), calls);
  }

  @Test
  void aSingleCheckerWithoutNextDecidesAlone() {
    List<String> calls = new ArrayList<>();
    assertTrue(checker("A", true, calls).check(user, amount));
    assertFalse(checker("A", false, calls).check(user, amount));
  }

  // ---- The service (FraudCheckService) ----

  @Test
  void serviceAllowsWhenAllThreeCheckersAllow() {
    List<String> calls = new ArrayList<>();
    FraudCheckService service =
        new FraudCheckService(
            blockChecker(true, calls), velocityChecker(true, calls), dailyChecker(true, calls));

    assertTrue(service.validate(user, amount));
  }

  @Test
  void serviceAsksTheCheckersInOrder() {
    List<String> calls = new ArrayList<>();
    FraudCheckService service =
        new FraudCheckService(
            blockChecker(true, calls), velocityChecker(true, calls), dailyChecker(true, calls));

    service.validate(user, amount);

    assertEquals(List.of("block", "velocity", "daily"), calls);
  }

  @Test
  void serviceRejectsABlockedAccountWithoutAskingTheOthers() {
    List<String> calls = new ArrayList<>();
    FraudCheckService service =
        new FraudCheckService(
            blockChecker(false, calls), velocityChecker(true, calls), dailyChecker(true, calls));

    assertFalse(service.validate(user, amount));
    assertEquals(List.of("block"), calls);
  }

  @Test
  void serviceRejectsWhenVelocityRejects() {
    List<String> calls = new ArrayList<>();
    FraudCheckService service =
        new FraudCheckService(
            blockChecker(true, calls), velocityChecker(false, calls), dailyChecker(true, calls));

    assertFalse(service.validate(user, amount));
    assertEquals(List.of("block", "velocity"), calls);
  }

  @Test
  void serviceRejectsWhenTheDailyLimitRejects() {
    List<String> calls = new ArrayList<>();
    FraudCheckService service =
        new FraudCheckService(
            blockChecker(true, calls), velocityChecker(true, calls), dailyChecker(false, calls));

    assertFalse(service.validate(user, amount));
    assertEquals(List.of("block", "velocity", "daily"), calls);
  }
}
