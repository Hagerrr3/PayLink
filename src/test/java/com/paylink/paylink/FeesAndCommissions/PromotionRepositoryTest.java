package com.paylink.paylink.FeesAndCommissions;

import static org.assertj.core.api.Assertions.assertThat;

import com.paylink.paylink.FeesAndCommissions.model.DiscountType;
import com.paylink.paylink.FeesAndCommissions.model.FeePromotion;
import com.paylink.paylink.FeesAndCommissions.repository.PromotionRepository;
import com.paylink.paylink.TestcontainersConfiguration;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(TestcontainersConfiguration.class)
class PromotionRepositoryTest {

  @Autowired private PromotionRepository promotionRepository;

  @Test
  void shouldSaveAndFindActivePromotionForBiller() {
    LocalDateTime start = LocalDateTime.of(2026, 12, 1, 0, 0);
    LocalDateTime end = LocalDateTime.of(2026, 12, 31, 23, 59);
    LocalDateTime now = LocalDateTime.of(2026, 12, 18, 12, 0);

    FeePromotion promotion =
        new FeePromotion(
            1L,
            "December discount",
            DiscountType.PERCENT_OFF,
            new BigDecimal("0.25"),
            start,
            end,
            "ACTIVE");

    FeePromotion saved = promotionRepository.saveAndFlush(promotion);

    var result =
        promotionRepository
            .findFirstByBillerIdAndStatusAndStartsAtLessThanEqualAndEndsAtGreaterThanEqualOrderByStartsAtDesc(
                1L, "ACTIVE", now, now);

    assertThat(saved.getId()).isNotNull();
    assertThat(result).isPresent();
    assertThat(result.get().getPromotionName()).isEqualTo("December discount");
    assertThat(result.get().getDiscountValue()).isEqualByComparingTo("0.25");
  }

  @Test
  void shouldNotFindPromotionOutsideEffectivePeriod() {
    FeePromotion promotion =
        new FeePromotion(
            1L,
            "Expired promotion",
            DiscountType.FULL_WAIVER,
            BigDecimal.ONE,
            LocalDateTime.of(2026, 12, 1, 0, 0),
            LocalDateTime.of(2026, 12, 10, 0, 0),
            "ACTIVE");

    promotionRepository.saveAndFlush(promotion);

    var result =
        promotionRepository
            .findFirstByBillerIdAndStatusAndStartsAtLessThanEqualAndEndsAtGreaterThanEqualOrderByStartsAtDesc(
                1L,
                "ACTIVE",
                LocalDateTime.of(2026, 12, 18, 12, 0),
                LocalDateTime.of(2026, 12, 18, 12, 0));

    assertThat(result).isEmpty();
  }
}
