package com.paylink.paylink.AccountsAndWallet.Wallet.repository;

import com.paylink.paylink.AccountsAndWallet.Wallet.domain.BalanceType;
import com.paylink.paylink.AccountsAndWallet.Wallet.domain.LedgerEntry;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface LedgerEntryRepository extends JpaRepository<LedgerEntry, Long> {

  List<LedgerEntry> findByWalletIdOrderByCreatedAtDescIdDesc(Long walletId);

  /**
   * The ledger's view of a balance: the sum of the signed amounts. Null when the wallet has no
   * entries.
   */
  @Query(
      "select sum(e.amount) from LedgerEntry e where e.walletId = :walletId and e.balanceType = :balanceType")
  BigDecimal sumAmountByWalletIdAndBalanceType(
      @Param("walletId") Long walletId, @Param("balanceType") BalanceType balanceType);
}
