package com.paylink.paylink.BillerIntegration;

import java.math.BigDecimal;

public interface BillInquiryProvider {
    BigDecimal inquire(String reference);
}