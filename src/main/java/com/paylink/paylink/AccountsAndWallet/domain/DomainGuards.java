package com.paylink.paylink.AccountsAndWallet.domain;

final class DomainGuards {

    private DomainGuards() {
    }

    static String requireText(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " must not be blank");
        }
        return value.trim();
    }
}
