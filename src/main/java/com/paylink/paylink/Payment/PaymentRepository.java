package com.paylink.paylink.Payment;

import jakarta.persistence.LockModeType;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PaymentRepository extends JpaRepository<PaymentRecord, Long> {

  Optional<PaymentRecord> findByCustomerIdAndIdempotencyKey(Long customerId, String key);

  List<PaymentRecord> findByStatusAndRetryCountLessThan(String status, int maxRetries);

  // US-23: how many payment attempts a customer made since a moment (velocity rule).
  long countByCustomerIdAndCreatedAtAfter(Long customerId, LocalDateTime since);

  // US-22, D-4: total of the customer's payments since a moment, for the given statuses.
  @Query(
      "select coalesce(sum(p.amount), 0) from PaymentRecord p "
          + "where p.customerId = :customerId and p.createdAt >= :since "
          + "and p.status in :statuses")
  BigDecimal sumAmountSince(
      @Param("customerId") Long customerId,
      @Param("since") LocalDateTime since,
      @Param("statuses") Collection<String> statuses);

  // Row lock: two duplicate callbacks, or a callback and a re-query, cannot both act on one
  // payment.
  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select p from PaymentRecord p where p.id = :id")
  Optional<PaymentRecord> findByIdForUpdate(@Param("id") Long id);
}
