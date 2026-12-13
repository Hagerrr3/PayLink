package com.paylink.paylink.BillerIntegration;

import com.paylink.paylink.Payment.Payment;

public interface PaymentSubmissionProvider {
    SubmissionResult submit(Payment payment);
}