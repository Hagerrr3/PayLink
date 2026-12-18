package com.paylink.paylink.FeesAndCommissions.repository;

import com.paylink.paylink.FeesAndCommissions.domain.Commission;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CommissionRepository extends JpaRepository<Commission, Long> {

  boolean existsByPaymentId(Long paymentId);

  Optional<Commission> findByPaymentId(Long paymentId);
}
