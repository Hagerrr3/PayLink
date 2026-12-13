package com.paylink.paylink.Payment.State;

import com.paylink.paylink.Payment.Payment;
import com.paylink.paylink.Payment.PaymentState;

public class SubmittedState implements PaymentState {
  @Override
  public void handle(Payment payment) {}
    
   @Override
    public boolean canMoveTo(PaymentState next) {
        return next instanceof CompletedState
                || next instanceof FailedState
                || next instanceof UnknownState;
    }
}
