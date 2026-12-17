package com.paylink.paylink.AccountsAndWallet.Wallet.domain;

/** Mirrors the CHECK on ledger_entries.entry_type. Only TOPUP is used in this slice. */
public enum LedgerEntryType {
    TOPUP,
    HOLD,
    RELEASE,
    CHARGE,
    REFUND,
    COMMISSION
}
