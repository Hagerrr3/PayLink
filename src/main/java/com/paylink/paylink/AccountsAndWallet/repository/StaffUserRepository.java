package com.paylink.paylink.AccountsAndWallet.repository;

import com.paylink.paylink.AccountsAndWallet.domain.StaffRole;
import com.paylink.paylink.AccountsAndWallet.domain.StaffUser;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StaffUserRepository extends JpaRepository<StaffUser, Long> {
    boolean existsByEmail(String email);
    boolean existsByRole(StaffRole role);
}
