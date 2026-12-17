package com.paylink.paylink.AccountsAndWallet.Accounts.exception;

/** The acting staff member does not exist, is not active, or does not have the required role. */
public class InsufficientRoleException extends RuntimeException {
  public InsufficientRoleException(String message) {
    super(message);
  }
}
