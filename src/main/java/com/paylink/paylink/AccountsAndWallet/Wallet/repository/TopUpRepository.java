package com.paylink.paylink.AccountsAndWallet.Wallet.repository;

import com.paylink.paylink.AccountsAndWallet.Wallet.domain.TopUp;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TopUpRepository extends JpaRepository<TopUp, Long> {
}
