package com.paylink.paylink.FeesAndCommissions;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.paylink.paylink.FeesAndCommissions.service.CommissionRateProvider;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;

@ExtendWith(MockitoExtension.class)
class CommissionRateProviderTest {

  @Mock private JdbcTemplate jdbcTemplate;

  @InjectMocks private CommissionRateProvider commissionRateProvider;

  private static final String CONFIG_KEY = "commission.rate";

  @Test
  void shouldReturnCommissionRate() {

    // Arrange
    when(jdbcTemplate.queryForObject(anyString(), eq(String.class), eq(CONFIG_KEY)))
        .thenReturn("0.40");

    // Act
    BigDecimal result = commissionRateProvider.getCommissionRate();

    // Assert
    assertEquals(0, result.compareTo(new BigDecimal("0.40")));

    verify(jdbcTemplate).queryForObject(anyString(), eq(String.class), eq(CONFIG_KEY));
  }

  @Test
  void shouldRejectCommissionRateGreaterThanOne() {

    // Arrange
    when(jdbcTemplate.queryForObject(anyString(), eq(String.class), eq(CONFIG_KEY)))
        .thenReturn("1.20");

    // Act & Assert
    assertThrows(IllegalStateException.class, () -> commissionRateProvider.getCommissionRate());
  }

  @Test
  void shouldRejectNegativeCommissionRate() {

    // Arrange
    when(jdbcTemplate.queryForObject(anyString(), eq(String.class), eq(CONFIG_KEY)))
        .thenReturn("-0.10");

    // Act & Assert
    assertThrows(IllegalStateException.class, () -> commissionRateProvider.getCommissionRate());
  }

  @Test
  void shouldFailWhenCommissionRateConfigurationIsMissing() {

    // Arrange
    when(jdbcTemplate.queryForObject(anyString(), eq(String.class), eq(CONFIG_KEY)))
        .thenThrow(new EmptyResultDataAccessException(1));

    // Act & Assert
    assertThrows(
        EmptyResultDataAccessException.class, () -> commissionRateProvider.getCommissionRate());
  }
}
