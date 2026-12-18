package com.paylink.paylink.FeesAndCommissions;

import static org.assertj.core.api.Assertions.assertThat;

import com.paylink.paylink.FeesAndCommissions.model.DiscountType;
import com.paylink.paylink.FeesAndCommissions.model.FeePromotion;
import com.paylink.paylink.FeesAndCommissions.service.FeeCalculationService;
import com.paylink.paylink.TestcontainersConfiguration;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({TestcontainersConfiguration.class, FeeCalculationService.class})
class FeeCalculationIntegrationTest {

  @Autowired private FeeCalculationService feeCalculationService;

  @Autowired private JdbcTemplate jdbcTemplate;

  @Autowired
  private com.paylink.paylink.FeesAndCommissions.repository.PromotionRepository promotionRepository;

  @Test
  void shouldCalculateFeeUsingDatabasePromotion() {
    Long serviceId =
        jdbcTemplate.queryForObject(
            "SELECT service_id FROM services WHERE service_name = ?",
            Long.class,
            "Electricity Bill");

    Long billerId =
        jdbcTemplate.queryForObject(
            "SELECT biller_id FROM billers ORDER BY biller_id LIMIT 1", Long.class);

    LocalDateTime now = LocalDateTime.of(2026, 12, 18, 12, 0);

    FeePromotion promotion =
        new FeePromotion(
            billerId,
            "Integration test discount",
            DiscountType.PERCENT_OFF,
            new BigDecimal("0.25"),
            now.minusDays(1),
            now.plusDays(1),
            "ACTIVE");

    promotionRepository.saveAndFlush(promotion);

    BigDecimal result =
        feeCalculationService.calculateFee(serviceId, new BigDecimal("100.00"), billerId, now);

    assertThat(result).isEqualByComparingTo("1.88");
  }
}
