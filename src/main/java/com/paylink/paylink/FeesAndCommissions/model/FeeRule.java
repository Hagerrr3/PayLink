package com.paylink.paylink.FeesAndCommissions.model;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "fee_rules")
public class FeeRule {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  @Column(name = "fee_rule_id")
  private Long id;

  @Column(name = "service_id", nullable = false)
  private Long serviceId;

  @Enumerated(EnumType.STRING)
  @Column(name = "fee_type", nullable = false)
  private FeeType feeType;

  @Column(name = "fixed_amount", precision = 19, scale = 2)
  private BigDecimal fixedAmount;

  @Column(precision = 7, scale = 4)
  private BigDecimal percentage;

  @Column(name = "minimum_fee", precision = 19, scale = 2)
  private BigDecimal minimumFee;

  @Column(name = "threshold_amount", precision = 19, scale = 2)
  private BigDecimal thresholdAmount;

  @Column(name = "upper_fixed_amount", precision = 19, scale = 2)
  private BigDecimal upperFixedAmount;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private FeeRuleStatus status;

  protected FeeRule() {}

  public FeeRule(
      Long serviceId,
      FeeType feeType,
      BigDecimal fixedAmount,
      BigDecimal percentage,
      BigDecimal minimumFee,
      BigDecimal thresholdAmount,
      BigDecimal upperFixedAmount) {

    this.serviceId = serviceId;
    this.feeType = feeType;
    this.fixedAmount = fixedAmount;
    this.percentage = percentage;
    this.minimumFee = minimumFee;
    this.thresholdAmount = thresholdAmount;
    this.upperFixedAmount = upperFixedAmount;
    this.status = FeeRuleStatus.ACTIVE;
  }

  public Long getId() {
    return id;
  }

  public Long getServiceId() {
    return serviceId;
  }

  public FeeType getFeeType() {
    return feeType;
  }

  public BigDecimal getFixedAmount() {
    return fixedAmount;
  }

  public BigDecimal getPercentage() {
    return percentage;
  }

  public BigDecimal getMinimumFee() {
    return minimumFee;
  }

  public BigDecimal getThresholdAmount() {
    return thresholdAmount;
  }

  public BigDecimal getUpperFixedAmount() {
    return upperFixedAmount;
  }

  public FeeRuleStatus getStatus() {
    return status;
  }
}
