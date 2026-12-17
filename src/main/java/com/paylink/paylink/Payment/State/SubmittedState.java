package com.paylink.paylink.Payment.State;

import com.paylink.paylink.Payment.Payment;
import com.paylink.paylink.Payment.PaymentState;

public class SubmittedState implements PaymentState {
  @Override
  public void complete(Payment p) {
    p.changeState(new CompletedState());
  }

  @Override
  public void fail(Payment p) {
    p.changeState(new FailedState());
  }

  @Override
  public void markUnknown(Payment p) {
    p.changeState(new UnknownState());
  }
}
