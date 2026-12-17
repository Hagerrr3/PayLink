package com.paylink.paylink.AccountsAndWallet.Accounts.exception;

public class AccountNotFoundException extends RuntimeException {
  public AccountNotFoundException(String accountType, Long id) {
    super(accountType + " with id " + id + " was not found");
  }
}
