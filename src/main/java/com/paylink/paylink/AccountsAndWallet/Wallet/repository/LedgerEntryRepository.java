package com.paylink.paylink.AccountsAndWallet.Wallet.repository;

import com.paylink.paylink.AccountsAndWallet.Wallet.domain.LedgerEntry;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LedgerEntryRepository extends JpaRepository<LedgerEntry, Long> {

  List<LedgerEntry> findByWalletIdOrderByCreatedAtDescIdDesc(Long walletId);
}
