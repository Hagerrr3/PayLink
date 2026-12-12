package com.paylink.paylink.Payment;

public interface PaymentState 
{
    void handle(Payment payment);

    //boolean canMoveTo(PaymentState next);
}
