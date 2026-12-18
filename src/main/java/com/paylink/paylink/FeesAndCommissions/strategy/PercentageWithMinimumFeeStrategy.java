package com.paylink.paylink.FeesAndCommissions.strategy;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

/** Calculates a percentage of the amount, but never less than the configured minimum. */
public class PercentageWithMinimumFeeStrategy implements FeeStrategy {
  private final BigDecimal percentage;
  private final BigDecimal minimumFee;

  public PercentageWithMinimumFeeStrategy(BigDecimal percentage, BigDecimal minimumFee) {
    this.percentage = Objects.requireNonNull(percentage, "percentage must not be null");
    this.minimumFee = Objects.requireNonNull(minimumFee, "minimumFee must not be null");

    if (percentage.signum() < 0 || minimumFee.signum() < 0) {
      throw new IllegalArgumentException("percentage and minimumFee must not be negative");
    }
  }

  @Override
  public BigDecimal calculate(BigDecimal amount) {
    BigDecimal calculatedFee = amount.multiply(percentage).setScale(2, RoundingMode.HALF_UP);
    return calculatedFee.max(minimumFee).setScale(2, RoundingMode.HALF_UP);
  }
}
