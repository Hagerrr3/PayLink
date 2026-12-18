package com.paylink.paylink.AccountsAndWallet.Accounts.exception;

public class AuthenticationFailedException extends RuntimeException {

    public AuthenticationFailedException() {
        super("Invalid phone number or password");
    }
}