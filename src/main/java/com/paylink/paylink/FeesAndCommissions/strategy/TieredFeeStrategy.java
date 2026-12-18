package com.paylink.paylink.FeesAndCommissions.strategy;

import java.math.BigDecimal;
import java.util.Objects;

/** Applies one fee up to and including a threshold, and another fee above it. */
public class TieredFeeStrategy implements FeeStrategy {
  private final BigDecimal threshold;
  private final BigDecimal feeAtOrBelowThreshold;
  private final BigDecimal feeAboveThreshold;

  public TieredFeeStrategy(
      BigDecimal threshold,
      BigDecimal feeAtOrBelowThreshold,
      BigDecimal feeAboveThreshold) {
    this.threshold = Objects.requireNonNull(threshold, "threshold must not be null");
    this.feeAtOrBelowThreshold =
        Objects.requireNonNull(feeAtOrBelowThreshold, "feeAtOrBelowThreshold must not be null");
    this.feeAboveThreshold =
        Objects.requireNonNull(feeAboveThreshold, "feeAboveThreshold must not be null");

    if (threshold.signum() < 0
        || feeAtOrBelowThreshold.signum() < 0
        || feeAboveThreshold.signum() < 0) {
      throw new IllegalArgumentException("threshold and fees must not be negative");
    }
  }

  @Override
  public BigDecimal calculate(BigDecimal amount) {
    if (amount.compareTo(threshold) <= 0) {
      return feeAtOrBelowThreshold;
    }
    return feeAboveThreshold;
  }
}
