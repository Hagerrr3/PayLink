package com.paylink.paylink.AccountsAndWallet.Wallet.exception;

/**
 * The wallet's available balance is lower than the amount to hold. Payment Processing turns this
 * into REJECTED.
 */
public class InsufficientFundsException extends RuntimeException {
  public InsufficientFundsException(String message) {
    super(message);
  }
}
