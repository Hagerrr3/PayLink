package com.paylink.paylink.FeesAndCommissions.service;

import com.paylink.paylink.FeesAndCommissions.exception.InvalidFeeRequestException;
import com.paylink.paylink.FeesAndCommissions.model.FeePromotion;
import com.paylink.paylink.FeesAndCommissions.model.ServiceType;
import com.paylink.paylink.FeesAndCommissions.strategy.FeeStrategy;
import com.paylink.paylink.FeesAndCommissions.strategy.FixedFeeStrategy;
import com.paylink.paylink.FeesAndCommissions.strategy.PercentageWithMinimumFeeStrategy;
import com.paylink.paylink.FeesAndCommissions.strategy.TieredFeeStrategy;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;

/**
 * Entry point for fee calculation.
 *
 * A promotion is checked before the normal fee strategy. A matching promotion
 * makes the service fee zero for the selected biller and active time window.
 */
public class FeeCalculationService {
  private static final BigDecimal ELECTRICITY_AND_WATER_FEE = new BigDecimal("2.50");
  private static final BigDecimal MOBILE_PERCENTAGE = new BigDecimal("0.015");
  private static final BigDecimal MOBILE_MINIMUM_FEE = new BigDecimal("1.00");
  private static final BigDecimal INTERNET_THRESHOLD = new BigDecimal("200.00");
  private static final BigDecimal INTERNET_FEE_UP_TO_THRESHOLD = new BigDecimal("2.00");
  private static final BigDecimal INTERNET_FEE_ABOVE_THRESHOLD = new BigDecimal("4.00");

  private final Map<ServiceType, FeeStrategy> strategies = new EnumMap<>(ServiceType.class);

  public FeeCalculationService() {
    FeeStrategy fixedFeeStrategy = new FixedFeeStrategy(ELECTRICITY_AND_WATER_FEE);

    strategies.put(ServiceType.ELECTRICITY, fixedFeeStrategy);
    strategies.put(ServiceType.WATER, fixedFeeStrategy);
    strategies.put(
        ServiceType.MOBILE_TOP_UP,
        new PercentageWithMinimumFeeStrategy(MOBILE_PERCENTAGE, MOBILE_MINIMUM_FEE));
    strategies.put(
        ServiceType.INTERNET,
        new TieredFeeStrategy(
            INTERNET_THRESHOLD,
            INTERNET_FEE_UP_TO_THRESHOLD,
            INTERNET_FEE_ABOVE_THRESHOLD));
  }

  public BigDecimal calculateFee(ServiceType serviceType, BigDecimal amount) {
    return calculateFee(serviceType, amount, null, null, LocalDateTime.now());
  }

  public BigDecimal calculateFee(
      ServiceType serviceType,
      BigDecimal amount,
      Long billerId,
      FeePromotion promotion,
      LocalDateTime calculationTime) {

    validateRequest(serviceType, amount, calculationTime);

    if (promotion != null && promotion.appliesTo(billerId, calculationTime)) {
      return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
    }

    FeeStrategy strategy = strategies.get(serviceType);
    if (strategy == null) {
      throw new InvalidFeeRequestException("No fee strategy configured for service: " + serviceType);
    }

    return strategy.calculate(amount).setScale(2, RoundingMode.HALF_UP);
  }

  private void validateRequest(
      ServiceType serviceType, BigDecimal amount, LocalDateTime calculationTime) {
    if (serviceType == null) {
      throw new InvalidFeeRequestException("serviceType must not be null");
    }
    if (amount == null) {
      throw new InvalidFeeRequestException("amount must not be null");
    }
    if (amount.signum() <= 0) {
      throw new InvalidFeeRequestException("amount must be greater than zero");
    }
    Objects.requireNonNull(calculationTime, "calculationTime must not be null");
  }
}
