package com.paylink.paylink.AccountsAndWallet.Accounts.audit;

/**
 * Who performed an audited action. SYSTEM covers scheduled jobs and biller callbacks (no actor id).
 */
public enum AuditActorType {
  CUSTOMER,
  AGENT,
  STAFF,
  SYSTEM
}
