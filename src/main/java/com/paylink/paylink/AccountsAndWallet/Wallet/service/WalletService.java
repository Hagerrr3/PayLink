package com.paylink.paylink.AccountsAndWallet.Wallet.service;

import com.paylink.paylink.AccountsAndWallet.Wallet.domain.LedgerEntry;
import com.paylink.paylink.AccountsAndWallet.Wallet.domain.TopUp;
import com.paylink.paylink.AccountsAndWallet.Wallet.domain.TopUpMethod;
import com.paylink.paylink.AccountsAndWallet.Wallet.domain.Wallet;
import com.paylink.paylink.AccountsAndWallet.Wallet.repository.LedgerEntryRepository;
import com.paylink.paylink.AccountsAndWallet.Wallet.repository.TopUpRepository;
import com.paylink.paylink.AccountsAndWallet.Wallet.repository.WalletRepository;
import com.paylink.paylink.AccountsAndWallet.audit.AuditService;

import java.math.BigDecimal;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class WalletService {

    private final WalletRepository walletRepository;
    private final LedgerEntryRepository ledgerEntryRepository;
    private final TopUpRepository topUpRepository;
    private final AuditService auditService;

    public WalletService(WalletRepository walletRepository, LedgerEntryRepository ledgerEntryRepository,
                         TopUpRepository topUpRepository, AuditService auditService) {
        this.walletRepository = walletRepository;
        this.ledgerEntryRepository = ledgerEntryRepository;
        this.topUpRepository = topUpRepository;
        this.auditService = auditService;
    }

    public Wallet createWalletForCustomer(Long customerId) {
        throw new UnsupportedOperationException("not implemented yet");
    }

    public Wallet createWalletForAgent(Long agentId) {
        throw new UnsupportedOperationException("not implemented yet");
    }

    @Transactional(readOnly = true)
    public Wallet getByCustomerId(Long customerId) {
        throw new UnsupportedOperationException("not implemented yet");
    }

    @Transactional(readOnly = true)
    public List<LedgerEntry> getHistory(Long walletId) {
        throw new UnsupportedOperationException("not implemented yet");
    }

    public TopUp topUp(Long walletId, BigDecimal amount, TopUpMethod method, Long agentId) {
        throw new UnsupportedOperationException("not implemented yet");
    }
}
