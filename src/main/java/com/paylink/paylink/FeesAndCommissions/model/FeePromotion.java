package com.paylink.paylink.FeesAndCommissions.model;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * A zero-fee promotion for one biller during an inclusive time window.
 *
 * The biller is identified by its catalog ID; this avoids relying on mutable biller names.
 */
public class FeePromotion {
  private final Long billerId;
  private final LocalDateTime startsAt;
  private final LocalDateTime endsAt;
  private final boolean active;

  public FeePromotion(Long billerId, LocalDateTime startsAt, LocalDateTime endsAt, boolean active) {
    this.billerId = Objects.requireNonNull(billerId, "billerId must not be null");
    this.startsAt = Objects.requireNonNull(startsAt, "startsAt must not be null");
    this.endsAt = Objects.requireNonNull(endsAt, "endsAt must not be null");
    this.active = active;

    if (billerId <= 0) {
      throw new IllegalArgumentException("billerId must be positive");
    }
    if (endsAt.isBefore(startsAt)) {
      throw new IllegalArgumentException("endsAt must not be before startsAt");
    }
  }

  public boolean appliesTo(Long requestedBillerId, LocalDateTime calculationTime) {
    if (!active || requestedBillerId == null || calculationTime == null) {
      return false;
    }

    return billerId.equals(requestedBillerId)
        && !calculationTime.isBefore(startsAt)
        && !calculationTime.isAfter(endsAt);
  }

  public Long getBillerId() {
    return billerId;
  }

  public LocalDateTime getStartsAt() {
    return startsAt;
  }

  public LocalDateTime getEndsAt() {
    return endsAt;
  }

  public boolean isActive() {
    return active;
  }
}
