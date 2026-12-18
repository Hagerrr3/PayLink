package com.paylink.paylink.FeesAndCommissions.repository;

import com.paylink.paylink.FeesAndCommissions.model.FeePromotion;
import java.time.LocalDateTime;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PromotionRepository extends JpaRepository<FeePromotion, Long> {

  Optional<FeePromotion>
      findFirstByBillerIdAndStatusAndStartsAtLessThanEqualAndEndsAtGreaterThanEqualOrderByStartsAtDesc(
          Long billerId, String status, LocalDateTime time1, LocalDateTime time2);
}
