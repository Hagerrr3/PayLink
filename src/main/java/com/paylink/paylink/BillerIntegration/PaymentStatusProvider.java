package com.paylink.paylink.BillerIntegration;

public interface PaymentStatusProvider {
  SubmissionResult queryStatus(Long paymentId);
}
