package com.paylink.paylink.Payment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;

import com.paylink.paylink.AccountsAndWallet.Accounts.domain.Customer;
import com.paylink.paylink.AccountsAndWallet.Wallet.domain.Wallet;
import com.paylink.paylink.BillerCatalog.Service;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

public class PaymentTest {

  private BillPayment newPayment() {
    return new BillPayment(
        1L,
        new BigDecimal("350.00"),
        new BigDecimal("2.50"),
        mock(Customer.class),
        mock(Wallet.class),
        "METER-1",
        mock(Service.class));
  }

  // Requirements: US-8 (FR-8) amount + fee = total, US-9 (FR-9) total is held
  @Test
  void totalAmountIsAmountPlusFee() {
    assertEquals(0, new BigDecimal("352.50").compareTo(newPayment().getTotalAmount()));
  }
}
