package com.paylink.paylink.FeesAndCommissions;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.paylink.paylink.FeesAndCommissions.exception.InvalidFeeRequestException;
import com.paylink.paylink.FeesAndCommissions.model.DiscountType;
import com.paylink.paylink.FeesAndCommissions.model.FeePromotion;
import com.paylink.paylink.FeesAndCommissions.model.FeeRule;
import com.paylink.paylink.FeesAndCommissions.model.FeeRuleStatus;
import com.paylink.paylink.FeesAndCommissions.model.FeeType;
import com.paylink.paylink.FeesAndCommissions.repository.FeeRuleRepository;
import com.paylink.paylink.FeesAndCommissions.repository.PromotionRepository;
import com.paylink.paylink.FeesAndCommissions.service.FeeCalculationService;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class FeeCalculationServiceTest {

  private FeeRuleRepository feeRuleRepository;
  private PromotionRepository promotionRepository;
  private FeeCalculationService feeCalculationService;

  private static final LocalDateTime CALCULATION_TIME = LocalDateTime.of(2026, 12, 18, 12, 0);

  @BeforeEach
  void setUp() {
    feeRuleRepository = mock(FeeRuleRepository.class);
    promotionRepository = mock(PromotionRepository.class);
    feeCalculationService = new FeeCalculationService(feeRuleRepository, promotionRepository);

    when(promotionRepository
            .findFirstByBillerIdAndStatusAndStartsAtLessThanEqualAndEndsAtGreaterThanEqualOrderByStartsAtDesc(
                org.mockito.ArgumentMatchers.anyLong(),
                org.mockito.ArgumentMatchers.eq("ACTIVE"),
                org.mockito.ArgumentMatchers.any(LocalDateTime.class),
                org.mockito.ArgumentMatchers.any(LocalDateTime.class)))
        .thenReturn(Optional.empty());
  }

  private void mockFeeRule(
      Long serviceId,
      FeeType feeType,
      BigDecimal fixedAmount,
      BigDecimal percentage,
      BigDecimal minimumFee,
      BigDecimal thresholdAmount,
      BigDecimal upperFixedAmount) {

    FeeRule feeRule =
        new FeeRule(
            serviceId,
            feeType,
            fixedAmount,
            percentage,
            minimumFee,
            thresholdAmount,
            upperFixedAmount);

    when(feeRuleRepository.findByServiceIdAndStatus(serviceId, FeeRuleStatus.ACTIVE))
        .thenReturn(Optional.of(feeRule));
  }

  private void mockFixedFee(Long serviceId) {
    mockFeeRule(serviceId, FeeType.FIXED, new BigDecimal("2.50"), null, null, null, null);
  }

  private FeePromotion createPromotion(
      Long billerId,
      DiscountType discountType,
      BigDecimal discountValue,
      LocalDateTime start,
      LocalDateTime end) {

    return new FeePromotion(
        billerId, "Test promotion", discountType, discountValue, start, end, "ACTIVE");
  }

  private void mockPromotion(Long billerId, FeePromotion promotion) {
    when(promotionRepository
            .findFirstByBillerIdAndStatusAndStartsAtLessThanEqualAndEndsAtGreaterThanEqualOrderByStartsAtDesc(
                billerId, "ACTIVE", CALCULATION_TIME, CALCULATION_TIME))
        .thenReturn(Optional.of(promotion));
  }

  @Test
  void shouldCalculateFixedFeeForElectricity() {
    mockFixedFee(1L);

    BigDecimal result =
        feeCalculationService.calculateFee(1L, new BigDecimal("100.00"), null, CALCULATION_TIME);

    assertEquals(new BigDecimal("2.50"), result);
  }

  @Test
  void shouldRejectServiceWithoutActiveFeeRule() {
    when(feeRuleRepository.findByServiceIdAndStatus(99L, FeeRuleStatus.ACTIVE))
        .thenReturn(Optional.empty());

    assertThrows(
        InvalidFeeRequestException.class,
        () ->
            feeCalculationService.calculateFee(
                99L, new BigDecimal("100.00"), null, CALCULATION_TIME));
  }

  @Test
  void shouldCalculateFixedFeeForWater() {
    mockFixedFee(2L);

    BigDecimal result =
        feeCalculationService.calculateFee(2L, new BigDecimal("500.00"), null, CALCULATION_TIME);

    assertEquals(new BigDecimal("2.50"), result);
  }

  @Test
  void shouldCalculatePercentageFeeForMobileTopUp() {
    mockFeeRule(
        3L, FeeType.PERCENTAGE, null, new BigDecimal("0.015"), new BigDecimal("1.00"), null, null);

    BigDecimal result =
        feeCalculationService.calculateFee(3L, new BigDecimal("100.00"), null, CALCULATION_TIME);

    assertEquals(new BigDecimal("1.50"), result);
  }

  @Test
  void shouldApplyMinimumFeeForSmallMobileTopUp() {
    mockFeeRule(
        3L, FeeType.PERCENTAGE, null, new BigDecimal("0.015"), new BigDecimal("1.00"), null, null);

    BigDecimal result =
        feeCalculationService.calculateFee(3L, new BigDecimal("10.00"), null, CALCULATION_TIME);

    assertEquals(new BigDecimal("1.00"), result);
  }

  @Test
  void shouldRoundPercentageFeeToTwoDecimalPlaces() {
    mockFeeRule(
        3L, FeeType.PERCENTAGE, null, new BigDecimal("0.015"), new BigDecimal("1.00"), null, null);

    BigDecimal result =
        feeCalculationService.calculateFee(3L, new BigDecimal("101.00"), null, CALCULATION_TIME);

    assertEquals(new BigDecimal("1.52"), result);
  }

  @Test
  void shouldApplyLowerTierFeeAtThreshold() {
    mockFeeRule(
        4L,
        FeeType.TIERED,
        new BigDecimal("2.00"),
        null,
        null,
        new BigDecimal("200.00"),
        new BigDecimal("4.00"));

    BigDecimal result =
        feeCalculationService.calculateFee(4L, new BigDecimal("200.00"), null, CALCULATION_TIME);

    assertEquals(new BigDecimal("2.00"), result);
  }

  @Test
  void shouldApplyHigherTierFeeAboveThreshold() {
    mockFeeRule(
        4L,
        FeeType.TIERED,
        new BigDecimal("2.00"),
        null,
        null,
        new BigDecimal("200.00"),
        new BigDecimal("4.00"));

    BigDecimal result =
        feeCalculationService.calculateFee(4L, new BigDecimal("200.01"), null, CALCULATION_TIME);

    assertEquals(new BigDecimal("4.00"), result);
  }

  @Test
  void shouldApplyFullWaiverPromotionForMatchingBiller() {
    mockFixedFee(1L);

    LocalDateTime start = LocalDateTime.of(2026, 12, 1, 0, 0);
    LocalDateTime end = LocalDateTime.of(2026, 12, 31, 23, 59);

    FeePromotion promotion =
        createPromotion(1L, DiscountType.FULL_WAIVER, BigDecimal.ONE, start, end);

    mockPromotion(1L, promotion);

    BigDecimal result =
        feeCalculationService.calculateFee(1L, new BigDecimal("100.00"), 1L, CALCULATION_TIME);

    assertEquals(new BigDecimal("0.00"), result);
  }

  @Test
  void shouldApplyPercentageDiscountPromotion() {
    mockFixedFee(1L);

    FeePromotion promotion =
        createPromotion(
            1L,
            DiscountType.PERCENT_OFF,
            new BigDecimal("0.25"),
            LocalDateTime.of(2026, 12, 1, 0, 0),
            LocalDateTime.of(2026, 12, 31, 23, 59));

    mockPromotion(1L, promotion);

    BigDecimal result =
        feeCalculationService.calculateFee(1L, new BigDecimal("100.00"), 1L, CALCULATION_TIME);

    assertEquals(new BigDecimal("1.88"), result);
  }

  @Test
  void shouldNotApplyPromotionForDifferentBiller() {
    mockFixedFee(1L);

    BigDecimal result =
        feeCalculationService.calculateFee(1L, new BigDecimal("100.00"), 2L, CALCULATION_TIME);

    assertEquals(new BigDecimal("2.50"), result);
  }

  @Test
  void shouldNotApplyPromotionBeforeStartDate() {
    mockFixedFee(1L);

    LocalDateTime calculationTime = LocalDateTime.of(2026, 12, 9, 12, 0);

    BigDecimal result =
        feeCalculationService.calculateFee(1L, new BigDecimal("100.00"), 1L, calculationTime);

    assertEquals(new BigDecimal("2.50"), result);
  }

  @Test
  void shouldNotApplyPromotionAfterEndDate() {
    mockFixedFee(1L);

    LocalDateTime calculationTime = LocalDateTime.of(2026, 12, 11, 12, 0);

    BigDecimal result =
        feeCalculationService.calculateFee(1L, new BigDecimal("100.00"), 1L, calculationTime);

    assertEquals(new BigDecimal("2.50"), result);
  }

  @Test
  void shouldRejectNullServiceId() {
    assertThrows(
        InvalidFeeRequestException.class,
        () ->
            feeCalculationService.calculateFee(
                null, new BigDecimal("100.00"), null, CALCULATION_TIME));
  }

  @Test
  void shouldRejectNullAmount() {
    assertThrows(
        InvalidFeeRequestException.class,
        () -> feeCalculationService.calculateFee(1L, null, null, CALCULATION_TIME));
  }

  @Test
  void shouldRejectZeroAmount() {
    assertThrows(
        InvalidFeeRequestException.class,
        () -> feeCalculationService.calculateFee(1L, BigDecimal.ZERO, null, CALCULATION_TIME));
  }

  @Test
  void shouldRejectNegativeAmount() {
    assertThrows(
        InvalidFeeRequestException.class,
        () ->
            feeCalculationService.calculateFee(
                1L, new BigDecimal("-10.00"), null, CALCULATION_TIME));
  }

  @Test
  void shouldRejectNullCalculationTime() {
    assertThrows(
        NullPointerException.class,
        () -> feeCalculationService.calculateFee(1L, new BigDecimal("100.00"), null, null));
  }
}
