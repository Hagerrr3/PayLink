package com.paylink.paylink.AccountsAndWallet.Accounts.repository;

import com.paylink.paylink.AccountsAndWallet.Accounts.domain.Agent;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AgentRepository extends JpaRepository<Agent, Long> {
  boolean existsByPhoneNumber(String phoneNumber);
}
