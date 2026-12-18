package com.paylink.paylink.AccountsAndWallet.Wallet.repository;

import com.paylink.paylink.AccountsAndWallet.Wallet.domain.Wallet;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface WalletRepository extends JpaRepository<Wallet, Long> {

  Optional<Wallet> findByCustomerId(Long customerId);

  Optional<Wallet> findByAgentId(Long agentId);

  /** Row lock so two money movements on one wallet cannot interleave (hard case 4). */
  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select w from Wallet w where w.id = :walletId")
  Optional<Wallet> findByIdForUpdate(@Param("walletId") Long walletId);
}
