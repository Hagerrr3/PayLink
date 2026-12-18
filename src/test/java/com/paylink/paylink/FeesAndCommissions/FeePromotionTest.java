package com.paylink.paylink.FeesAndCommissions;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.paylink.paylink.FeesAndCommissions.model.DiscountType;
import com.paylink.paylink.FeesAndCommissions.model.FeePromotion;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;

class FeePromotionTest {

  @Test
  void fullWaiverShouldReturnZeroFee() {
    FeePromotion promotion =
        new FeePromotion(
            1L,
            "Free service",
            DiscountType.FULL_WAIVER,
            BigDecimal.ONE,
            LocalDateTime.of(2026, 12, 1, 0, 0),
            LocalDateTime.of(2026, 12, 31, 23, 59),
            "ACTIVE");

    assertEquals(BigDecimal.ZERO, promotion.applyDiscount(new BigDecimal("2.50")));
  }

  @Test
  void percentageDiscountShouldReduceFee() {
    FeePromotion promotion =
        new FeePromotion(
            1L,
            "25 percent discount",
            DiscountType.PERCENT_OFF,
            new BigDecimal("0.25"),
            LocalDateTime.of(2026, 12, 1, 0, 0),
            LocalDateTime.of(2026, 12, 31, 23, 59),
            "ACTIVE");

    assertEquals(new BigDecimal("1.8750"), promotion.applyDiscount(new BigDecimal("2.50")));
  }

  @Test
  void shouldRejectInvalidDiscountValue() {
    assertThrows(
        IllegalArgumentException.class,
        () ->
            new FeePromotion(
                1L,
                "Invalid promotion",
                DiscountType.PERCENT_OFF,
                new BigDecimal("1.5"),
                LocalDateTime.of(2026, 12, 1, 0, 0),
                LocalDateTime.of(2026, 12, 31, 23, 59),
                "ACTIVE"));
  }

  @Test
  void shouldRejectInvalidBillerId() {
    assertThrows(
        IllegalArgumentException.class,
        () ->
            new FeePromotion(
                0L,
                "Invalid promotion",
                DiscountType.FULL_WAIVER,
                BigDecimal.ONE,
                LocalDateTime.of(2026, 12, 1, 0, 0),
                LocalDateTime.of(2026, 12, 31, 23, 59),
                "ACTIVE"));
  }

  @Test
  void shouldRejectEndDateBeforeStartDate() {
    assertThrows(
        IllegalArgumentException.class,
        () ->
            new FeePromotion(
                1L,
                "Invalid dates",
                DiscountType.FULL_WAIVER,
                BigDecimal.ONE,
                LocalDateTime.of(2026, 12, 31, 0, 0),
                LocalDateTime.of(2026, 12, 1, 0, 0),
                "ACTIVE"));
  }
}
