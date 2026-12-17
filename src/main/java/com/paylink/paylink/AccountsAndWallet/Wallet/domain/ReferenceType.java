package com.paylink.paylink.AccountsAndWallet.Wallet.domain;

/** What a ledger entry points to (together with reference_id). */
public enum ReferenceType {
    PAYMENT,
    TOPUP,
    REFUND,
    COMMISSION
}
