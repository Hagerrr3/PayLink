package com.paylink.paylink.FeesAndCommissions;

import static org.assertj.core.api.Assertions.assertThat;

import com.paylink.paylink.FeesAndCommissions.model.FeeRule;
import com.paylink.paylink.FeesAndCommissions.model.FeeRuleStatus;
import com.paylink.paylink.FeesAndCommissions.model.FeeType;
import com.paylink.paylink.FeesAndCommissions.repository.FeeRuleRepository;
import com.paylink.paylink.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(TestcontainersConfiguration.class)
class FeeRuleRepositoryTest {

  @Autowired FeeRuleRepository repository;

  @Autowired JdbcTemplate jdbcTemplate;

  private FeeRule findRule(String serviceName) {
    Long serviceId =
        jdbcTemplate.queryForObject(
            "SELECT service_id FROM services WHERE service_name = ?", Long.class, serviceName);

    return repository.findByServiceIdAndStatus(serviceId, FeeRuleStatus.ACTIVE).orElseThrow();
  }

  @Test
  void findsFixedFeeRulesForElectricityAndWater() {
    FeeRule electricity = findRule("Electricity Bill");
    FeeRule water = findRule("Water Bill");

    assertThat(electricity.getFeeType()).isEqualTo(FeeType.FIXED);
    assertThat(electricity.getFixedAmount()).isEqualByComparingTo("2.50");

    assertThat(water.getFeeType()).isEqualTo(FeeType.FIXED);
    assertThat(water.getFixedAmount()).isEqualByComparingTo("2.50");
  }

  @Test
  void findsPercentageFeeRuleForMobileTopUp() {
    FeeRule mobile = findRule("Mobile Top-Up");

    assertThat(mobile.getFeeType()).isEqualTo(FeeType.PERCENTAGE);
    assertThat(mobile.getPercentage()).isEqualByComparingTo("0.0150");
    assertThat(mobile.getMinimumFee()).isEqualByComparingTo("1.00");
  }

  @Test
  void findsTieredFeeRuleForInternet() {
    FeeRule internet = findRule("Internet Bill");

    assertThat(internet.getFeeType()).isEqualTo(FeeType.TIERED);
    assertThat(internet.getFixedAmount()).isEqualByComparingTo("2.00");
    assertThat(internet.getThresholdAmount()).isEqualByComparingTo("200.00");
    assertThat(internet.getUpperFixedAmount()).isEqualByComparingTo("4.00");
  }

  @Test
  void returnsEmptyWhenNoActiveRuleExists() {
    assertThat(repository.findByServiceIdAndStatus(-1L, FeeRuleStatus.ACTIVE)).isEmpty();
  }
}
