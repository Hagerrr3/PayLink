package com.paylink.paylink.AccountsAndWallet.Accounts.exception;

/** An operation is not allowed in the account's current state (e.g. blocking a blocked account). */
public class InvalidAccountStateException extends RuntimeException {
  public InvalidAccountStateException(String message) {
    super(message);
  }
}
