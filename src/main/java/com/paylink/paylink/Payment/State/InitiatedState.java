package com.paylink.paylink.Payment.State;

import com.paylink.paylink.Payment.Payment;
import com.paylink.paylink.Payment.PaymentState;

public class InitiatedState implements PaymentState {
  @Override
  public void holdFunds(Payment payment) {
    payment.changeState(new FundsHeldState());
  }

  @Override
  public void reject(Payment payment) {
    payment.changeState(new RejectedState());
  }
}
