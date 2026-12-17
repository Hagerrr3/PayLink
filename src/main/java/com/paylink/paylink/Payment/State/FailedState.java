package com.paylink.paylink.Payment.State;

import com.paylink.paylink.Payment.Payment;
import com.paylink.paylink.Payment.PaymentState;

public class FailedState implements PaymentState {
  @Override
  public void refund(Payment payment) {
    payment.changeState(new RefundedState());
  }
}
