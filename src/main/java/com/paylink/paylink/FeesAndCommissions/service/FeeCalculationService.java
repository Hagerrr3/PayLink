package com.paylink.paylink.FeesAndCommissions.service;

import com.paylink.paylink.FeesAndCommissions.exception.InvalidFeeRequestException;
import com.paylink.paylink.FeesAndCommissions.model.FeePromotion;
import com.paylink.paylink.FeesAndCommissions.model.FeeRule;
import com.paylink.paylink.FeesAndCommissions.model.FeeRuleStatus;
import com.paylink.paylink.FeesAndCommissions.model.FeeType;
import com.paylink.paylink.FeesAndCommissions.repository.FeeRuleRepository;
import com.paylink.paylink.FeesAndCommissions.repository.PromotionRepository;
import com.paylink.paylink.FeesAndCommissions.strategy.FeeStrategy;
import com.paylink.paylink.FeesAndCommissions.strategy.FixedFeeStrategy;
import com.paylink.paylink.FeesAndCommissions.strategy.PercentageWithMinimumFeeStrategy;
import com.paylink.paylink.FeesAndCommissions.strategy.TieredFeeStrategy;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.Objects;
import org.springframework.stereotype.Service;

@Service
public class FeeCalculationService {

  private final FeeRuleRepository feeRuleRepository;
  private final PromotionRepository promotionRepository;

  public FeeCalculationService(
      FeeRuleRepository feeRuleRepository, PromotionRepository promotionRepository) {
    this.feeRuleRepository = feeRuleRepository;
    this.promotionRepository = promotionRepository;
  }

  public BigDecimal calculateFee(
      Long serviceId, BigDecimal amount, Long billerId, LocalDateTime calculationTime) {

    validateRequest(serviceId, amount, calculationTime);

    FeeRule feeRule =
        feeRuleRepository
            .findByServiceIdAndStatus(serviceId, FeeRuleStatus.ACTIVE)
            .orElseThrow(
                () ->
                    new InvalidFeeRequestException(
                        "No active fee rule found for service: " + serviceId));

    FeeStrategy strategy = createStrategy(feeRule);

    BigDecimal fee = strategy.calculate(amount);

    if (billerId != null) {
      FeePromotion promotion =
          promotionRepository
              .findFirstByBillerIdAndStatusAndStartsAtLessThanEqualAndEndsAtGreaterThanEqualOrderByStartsAtDesc(
                  billerId, "ACTIVE", calculationTime, calculationTime)
              .orElse(null);

      if (promotion != null) {
        fee = promotion.applyDiscount(fee);
      }
    }

    return fee.setScale(2, RoundingMode.HALF_UP);
  }

  private FeeStrategy createStrategy(FeeRule feeRule) {
    FeeType feeType = feeRule.getFeeType();

    if (feeType == FeeType.FIXED) {
      return new FixedFeeStrategy(feeRule.getFixedAmount());
    }

    if (feeType == FeeType.PERCENTAGE) {
      return new PercentageWithMinimumFeeStrategy(feeRule.getPercentage(), feeRule.getMinimumFee());
    }

    if (feeType == FeeType.TIERED) {
      return new TieredFeeStrategy(
          feeRule.getThresholdAmount(), feeRule.getFixedAmount(), feeRule.getUpperFixedAmount());
    }

    throw new InvalidFeeRequestException("Unsupported fee type: " + feeType);
  }

  private void validateRequest(Long serviceId, BigDecimal amount, LocalDateTime calculationTime) {

    if (serviceId == null || serviceId <= 0) {
      throw new InvalidFeeRequestException("serviceId must be positive");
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
