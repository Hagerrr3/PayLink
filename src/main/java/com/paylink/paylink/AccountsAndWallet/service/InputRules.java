package com.paylink.paylink.AccountsAndWallet.service;

import java.util.Locale;

/** Small helpers shared by the account services (input clean-up and the minimum password rule). */
final class InputRules {

    static final int MIN_PASSWORD_LENGTH = 8;

    private InputRules() {
    }

    static void requireValidPassword(String rawPassword) {
        if (rawPassword == null || rawPassword.length() < MIN_PASSWORD_LENGTH) {
            throw new IllegalArgumentException("Password must be at least " + MIN_PASSWORD_LENGTH + " characters");
        }
    }

    static String requireReason(String reason) {
        if (reason == null || reason.isBlank()) {
            throw new IllegalArgumentException("A reason is required for this action");
        }
        return reason.trim();
    }

    static String trim(String value) {
        return value == null ? null : value.trim();
    }

    static String normaliseEmail(String email) {
        return email == null ? null : email.trim().toLowerCase(Locale.ROOT);
    }
}
