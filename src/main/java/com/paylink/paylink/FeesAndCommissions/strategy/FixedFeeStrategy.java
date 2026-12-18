package com.paylink.paylink.FeesAndCommissions.strategy;

import java.math.BigDecimal;
import java.util.Objects;

/** Returns the same fee regardless of the bill amount. */
public class FixedFeeStrategy implements FeeStrategy {
  private final BigDecimal fixedFee;

  public FixedFeeStrategy(BigDecimal fixedFee) {
    this.fixedFee = Objects.requireNonNull(fixedFee, "fixedFee must not be null");
    if (fixedFee.signum() < 0) {
      throw new IllegalArgumentException("fixedFee must not be negative");
    }
  }

  @Override
  public BigDecimal calculate(BigDecimal amount) {
    return fixedFee;
  }
}
