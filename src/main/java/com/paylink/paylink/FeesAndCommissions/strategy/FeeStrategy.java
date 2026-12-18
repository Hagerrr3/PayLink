package com.paylink.paylink.FeesAndCommissions.strategy;

import java.math.BigDecimal;

/** Calculates a fee for a particular service type. */
public interface FeeStrategy {
  BigDecimal calculate(BigDecimal amount);
}
