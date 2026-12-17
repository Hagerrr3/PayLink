package com.paylink.paylink.AccountsAndWallet.Accounts.domain;

/**
 * Customer verification level (class diagram: enum VerificationLevel). The daily limits per level
 * (5,000 / 30,000 EGP) are business rules kept in configuration and enforced by the Fraud Checks
 * module, so they are intentionally not stored here.
 */
public enum VerificationLevel {
  BASIC,
  VERIFIED
}
