package com.paylink.paylink.FraudChecks;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.mock;

import com.paylink.paylink.AccountsAndWallet.Accounts.domain.Customer;
import com.paylink.paylink.Payment.Payment;
import org.junit.jupiter.api.Test;

public class IdempotencyServiceTest {

  private final IdempotencyService service = new IdempotencyService();
  private final Customer customer = mock(Customer.class);

  // Requirements: US-9 (FR-9) a first request is processed normally, US-10 (FR-10)
  @Test
  void aNewKeyIsNotADuplicate() {
    assertNull(service.checkDuplicate("key-1", customer));
  }

  // Requirements: US-10 (FR-10) the same key returns the original result
  @Test
  void aSavedKeyReturnsTheOriginalPayment() {
    Payment original = mock(Payment.class);
    service.save("key-1", customer, original);

    assertSame(original, service.checkDuplicate("key-1", customer));
  }

  // Requirements: US-10 (FR-10) a different key is a different payment
  @Test
  void aDifferentKeyIsNotADuplicate() {
    service.save("key-1", customer, mock(Payment.class));

    assertNull(service.checkDuplicate("key-2", customer));
  }

  // Requirements: D-9 the key is unique per customer
  @Test
  void theSameKeyFromAnotherUserIsNotADuplicate() {
    service.save("key-1", customer, mock(Payment.class));
    Customer otherUser = mock(Customer.class);

    assertNull(service.checkDuplicate("key-1", otherUser));
  }

  // Requirements: US-10 (FR-10), D-3 no second payment is created for the same key
  @Test
  void theFirstPaymentWinsWhenTheSameKeyIsSavedTwice() {
    Payment first = mock(Payment.class);
    Payment second = mock(Payment.class);
    service.save("key-1", customer, first);
    service.save("key-1", customer, second);

    assertSame(first, service.checkDuplicate("key-1", customer));
  }
}
