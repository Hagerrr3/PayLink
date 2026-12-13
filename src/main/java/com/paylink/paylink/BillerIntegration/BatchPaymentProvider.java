package com.paylink.paylink.BillerIntegration;

public interface BatchPaymentProvider {
    void submitBatch(String file);
}