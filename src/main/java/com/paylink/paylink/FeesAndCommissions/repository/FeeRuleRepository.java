package com.paylink.paylink.FeesAndCommissions.repository;

import com.paylink.paylink.FeesAndCommissions.model.FeeRule;
import com.paylink.paylink.FeesAndCommissions.model.FeeRuleStatus;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FeeRuleRepository extends JpaRepository<FeeRule, Long> {

  Optional<FeeRule> findByServiceIdAndStatus(Long serviceId, FeeRuleStatus status);
}
