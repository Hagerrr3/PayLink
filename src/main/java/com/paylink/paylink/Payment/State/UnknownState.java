package com.paylink.paylink.Payment.State;

import com.paylink.paylink.Payment.Payment;
import com.paylink.paylink.Payment.PaymentState;

public class UnknownState implements PaymentState{
    @Override
    public void handle(Payment payment) { }
}
