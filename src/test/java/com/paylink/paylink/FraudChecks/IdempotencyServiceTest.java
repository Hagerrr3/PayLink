package com.paylink.paylink.FraudChecks;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.mock;

import com.paylink.paylink.AccountsAndWallet.User;
import com.paylink.paylink.Payment.Payment;
import org.junit.jupiter.api.Test;

public class IdempotencyServiceTest {

  private final IdempotencyService service = new IdempotencyService();
  private final User user = mock(User.class);

  @Test
  void aNewKeyIsNotADuplicate() {
    assertNull(service.checkDuplicate("key-1", user));
  }

  @Test
  void aSavedKeyReturnsTheOriginalPayment() {
    Payment original = mock(Payment.class);
    service.save("key-1", user, original);

    assertSame(original, service.checkDuplicate("key-1", user));
  }

  @Test
  void aDifferentKeyIsNotADuplicate() {
    service.save("key-1", user, mock(Payment.class));

    assertNull(service.checkDuplicate("key-2", user));
  }

  @Test
  void theSameKeyFromAnotherUserIsNotADuplicate() {
    service.save("key-1", user, mock(Payment.class));
    User otherUser = mock(User.class);

    assertNull(service.checkDuplicate("key-1", otherUser));
  }

  @Test
  void theFirstPaymentWinsWhenTheSameKeyIsSavedTwice() {
    Payment first = mock(Payment.class);
    Payment second = mock(Payment.class);
    service.save("key-1", user, first);
    service.save("key-1", user, second);

    assertSame(first, service.checkDuplicate("key-1", user));
  }
}
