package com.paylink.paylink.AccountsAndWallet.Accounts.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Body of block / unblock calls: the reason is stored in the audit log (who, when, why). */
public record AccountActionRequest(@NotBlank @Size(max = 1000) String reason) {}
