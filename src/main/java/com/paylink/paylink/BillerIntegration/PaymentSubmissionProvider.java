package com.paylink.paylink.BillerIntegration;

import java.math.BigDecimal;

public interface PaymentSubmissionProvider {
  SubmissionResult submit(Long paymentId, BigDecimal amount);
}
