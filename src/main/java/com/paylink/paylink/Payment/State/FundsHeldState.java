package com.paylink.paylink.Payment.State;

import com.paylink.paylink.Payment.Payment;
import com.paylink.paylink.Payment.PaymentState;

public class FundsHeldState implements PaymentState {
  @Override
  public void handle(Payment payment) {}
    
   @Override
    public boolean canMoveTo(PaymentState next) {
        return next instanceof SubmittedState;
    }
}
