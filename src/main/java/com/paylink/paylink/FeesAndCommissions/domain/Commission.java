package com.paylink.paylink.FeesAndCommissions.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "commissions")
public class Commission {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  @Column(name = "commission_id")
  private Long id;

  @Column(name = "agent_id", nullable = false)
  private Long agentId;

  @Column(name = "payment_id", nullable = false, unique = true)
  private Long paymentId;

  @Column(name = "commission_amount", nullable = false, precision = 19, scale = 2)
  private BigDecimal commissionAmount;

  @Column(name = "commission_rate", nullable = false, precision = 7, scale = 4)
  private BigDecimal commissionRate;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private CommissionStatus status;

  @Column(name = "created_at", nullable = false)
  private LocalDateTime createdAt;

  protected Commission() {}

  public Commission(
      Long agentId, Long paymentId, BigDecimal commissionAmount, BigDecimal commissionRate) {

    this.agentId = agentId;
    this.paymentId = paymentId;
    this.commissionAmount = commissionAmount;
    this.commissionRate = commissionRate;
    this.status = CommissionStatus.CREDITED;
    this.createdAt = LocalDateTime.now();
  }

  public Long getId() {
    return id;
  }

  public Long getAgentId() {
    return agentId;
  }

  public Long getPaymentId() {
    return paymentId;
  }

  public BigDecimal getCommissionAmount() {
    return commissionAmount;
  }

  public BigDecimal getCommissionRate() {
    return commissionRate;
  }

  public CommissionStatus getStatus() {
    return status;
  }

  public LocalDateTime getCreatedAt() {
    return createdAt;
  }
}
