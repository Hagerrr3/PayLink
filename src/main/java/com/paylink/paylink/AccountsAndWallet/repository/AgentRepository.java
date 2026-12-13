package com.paylink.paylink.AccountsAndWallet.repository;

import com.paylink.paylink.AccountsAndWallet.domain.Agent;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AgentRepository extends JpaRepository<Agent, Long> {
    boolean existsByPhoneNumber(String phoneNumber);
}
