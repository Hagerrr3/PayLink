package com.paylink.paylink.Payment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.mockito.Mockito.mock;

import com.paylink.paylink.AccountsAndWallet.User;
import com.paylink.paylink.AccountsAndWallet.Wallet;
import com.paylink.paylink.BillerCatalog.Service;
import com.paylink.paylink.Payment.State.FundsHeldState;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

public class PaymentTest {
  private BillPayment newPayment() {
    return new BillPayment(
        1L,
        new BigDecimal("350.00"),
        new BigDecimal("2.50"),
        mock(User.class),
        mock(Wallet.class),
        "METER-1",
        mock(Service.class));
  }

  @Test
  void totalAmountIsAmountPlusFee() {
    assertEquals(0, new BigDecimal("352.50").compareTo(newPayment().getTotalAmount()));
  }

  @Test
  void changeStateReplacesTheCurrentState() {
    Payment payment = newPayment();
    payment.changeState(new FundsHeldState());
    assertInstanceOf(FundsHeldState.class, payment.getCurrentState());
  }
}
