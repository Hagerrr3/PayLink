package com.paylink.paylink.AccountsAndWallet.Wallet.repository;

import com.paylink.paylink.AccountsAndWallet.Wallet.domain.Hold;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface HoldRepository extends JpaRepository<Hold, Long> {

  Optional<Hold> findByPaymentId(Long paymentId);

  boolean existsByPaymentId(Long paymentId);

  /** Row lock so two threads cannot capture or release the same hold at once. */
  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select h from Hold h where h.id = :holdId")
  Optional<Hold> findByIdForUpdate(@Param("holdId") Long holdId);
}
