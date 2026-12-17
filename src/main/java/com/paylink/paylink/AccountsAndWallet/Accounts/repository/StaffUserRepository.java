package com.paylink.paylink.AccountsAndWallet.Accounts.repository;

import com.paylink.paylink.AccountsAndWallet.Accounts.domain.StaffRole;
import com.paylink.paylink.AccountsAndWallet.Accounts.domain.StaffUser;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StaffUserRepository extends JpaRepository<StaffUser, Long> {
  boolean existsByEmail(String email);

  boolean existsByRole(StaffRole role);
}
