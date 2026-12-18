package com.paylink.paylink.FeesAndCommissions.service;

import java.math.BigDecimal;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
public class CommissionRateProvider {

  private static final String COMMISSION_RATE_KEY = "commission.rate";

  private final JdbcTemplate jdbcTemplate;

  public CommissionRateProvider(JdbcTemplate jdbcTemplate) {
    this.jdbcTemplate = jdbcTemplate;
  }

  public BigDecimal getCommissionRate() {

    String rateValue =
        jdbcTemplate.queryForObject(
            "SELECT config_value FROM config_settings WHERE config_key = ?",
            String.class,
            COMMISSION_RATE_KEY);

    BigDecimal rate = new BigDecimal(rateValue);

    if (rate.compareTo(BigDecimal.ZERO) < 0 || rate.compareTo(BigDecimal.ONE) > 0) {
      throw new IllegalStateException("Invalid commission rate configuration");
    }

    return rate;
  }
}
