package com.paylink.paylink.Payment.State;

import com.paylink.paylink.Payment.Payment;
import com.paylink.paylink.Payment.PaymentState;

public class UnknownState implements PaymentState {
  @Override
  public void complete(Payment payment) {
    payment.changeState(new CompletedState());
  }

  @Override
  public void fail(Payment payment) {
    payment.changeState(new FailedState());
  }
}
