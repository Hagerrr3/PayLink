package com.paylink.paylink.FeesAndCommissions.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Objects;

@Entity
@Table(name = "promotions")
public class FeePromotion {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  @Column(name = "promotion_id")
  private Long id;

  @Column(name = "biller_id", nullable = false)
  private Long billerId;

  @Column(name = "promotion_name", nullable = false, length = 100)
  private String promotionName;

  @Enumerated(EnumType.STRING)
  @Column(name = "discount_type", nullable = false)
  private DiscountType discountType;

  @Column(name = "discount_value", nullable = false, precision = 19, scale = 4)
  private BigDecimal discountValue;

  @Column(name = "effective_from", nullable = false)
  private LocalDateTime startsAt;

  @Column(name = "effective_to", nullable = false)
  private LocalDateTime endsAt;

  @Column(nullable = false)
  private String status = "ACTIVE";

  protected FeePromotion() {}

  public FeePromotion(
      Long billerId,
      String promotionName,
      DiscountType discountType,
      BigDecimal discountValue,
      LocalDateTime startsAt,
      LocalDateTime endsAt,
      String status) {

    this.billerId = Objects.requireNonNull(billerId, "billerId must not be null");
    this.promotionName = Objects.requireNonNull(promotionName, "promotionName must not be null");
    this.discountType = Objects.requireNonNull(discountType, "discountType must not be null");
    this.discountValue = Objects.requireNonNull(discountValue, "discountValue must not be null");
    this.startsAt = Objects.requireNonNull(startsAt, "startsAt must not be null");
    this.endsAt = Objects.requireNonNull(endsAt, "endsAt must not be null");
    this.status = Objects.requireNonNull(status, "status must not be null");

    if (billerId <= 0) {
      throw new IllegalArgumentException("billerId must be positive");
    }

    if (promotionName.isBlank()) {
      throw new IllegalArgumentException("promotionName must not be blank");
    }

    if (discountValue.compareTo(BigDecimal.ZERO) < 0
        || discountValue.compareTo(BigDecimal.ONE) > 0) {
      throw new IllegalArgumentException("discountValue must be between 0 and 1");
    }

    if (endsAt.isBefore(startsAt)) {
      throw new IllegalArgumentException("endsAt must not be before startsAt");
    }
  }

  public boolean appliesTo(Long requestedBillerId, LocalDateTime calculationTime) {
    return "ACTIVE".equals(status)
        && requestedBillerId != null
        && calculationTime != null
        && billerId.equals(requestedBillerId)
        && !calculationTime.isBefore(startsAt)
        && !calculationTime.isAfter(endsAt);
  }

  public BigDecimal applyDiscount(BigDecimal fee) {
    if (discountType == DiscountType.FULL_WAIVER) {
      return BigDecimal.ZERO;
    }

    return fee.multiply(BigDecimal.ONE.subtract(discountValue));
  }

  public Long getId() {
    return id;
  }

  public Long getBillerId() {
    return billerId;
  }

  public String getPromotionName() {
    return promotionName;
  }

  public DiscountType getDiscountType() {
    return discountType;
  }

  public BigDecimal getDiscountValue() {
    return discountValue;
  }

  public LocalDateTime getStartsAt() {
    return startsAt;
  }

  public LocalDateTime getEndsAt() {
    return endsAt;
  }

  public String getStatus() {
    return status;
  }
}
