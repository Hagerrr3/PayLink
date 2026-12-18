package com.paylink.paylink.AccountsAndWallet.Accounts.repository;

import com.paylink.paylink.AccountsAndWallet.Accounts.domain.Agent;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AgentRepository extends JpaRepository<Agent, Long> {

  boolean existsByPhoneNumber(String phoneNumber);

  Optional<Agent> findByPhoneNumber(String phoneNumber);
}
