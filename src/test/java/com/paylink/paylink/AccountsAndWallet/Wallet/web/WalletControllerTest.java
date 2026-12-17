package com.paylink.paylink.AccountsAndWallet.Wallet.web;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.paylink.paylink.AccountsAndWallet.Accounts.exception.AccountNotFoundException;

import java.math.BigDecimal;
import java.util.List;

import com.paylink.paylink.AccountsAndWallet.Wallet.domain.*;
import com.paylink.paylink.AccountsAndWallet.Wallet.service.WalletService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(WalletController.class)
class WalletControllerTest {

    @Autowired MockMvc mvc;
    @MockitoBean
    WalletService service;

    @Test
    void getsTheWalletOfACustomerWithBothBalances() throws Exception {
        Wallet wallet = Wallet.forCustomer(3L);
        wallet.deposit(new BigDecimal("250.50"));
        ReflectionTestUtils.setField(wallet, "id", 10L);
        when(service.getByCustomerId(3L)).thenReturn(wallet);

        mvc.perform(get("/api/wallets").param("customerId", "3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.walletId").value(10))
                .andExpect(jsonPath("$.customerId").value(3))
                .andExpect(jsonPath("$.availableBalance").value(250.5))
                .andExpect(jsonPath("$.heldBalance").value(0.0))
                .andExpect(jsonPath("$.status").value("ACTIVE"));
    }

    @Test
    void walletOfACustomerWithoutOneIs404() throws Exception {
        when(service.getByCustomerId(9L)).thenThrow(new AccountNotFoundException("Wallet", 9L));

        mvc.perform(get("/api/wallets").param("customerId", "9")).andExpect(status().isNotFound());
    }

    @Test
    void historyListsTheLedgerEntries() throws Exception {
        LedgerEntry entry = new LedgerEntry(10L, LedgerEntryType.TOPUP, BalanceType.AVAILABLE,
                new BigDecimal("250.00"), ReferenceType.TOPUP, 55L, "Wallet top-up");
        when(service.getHistory(10L)).thenReturn(List.of(entry));

        mvc.perform(get("/api/wallets/10/transactions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].entryType").value("TOPUP"))
                .andExpect(jsonPath("$[0].balanceType").value("AVAILABLE"))
                .andExpect(jsonPath("$[0].amount").value(250.0))
                .andExpect(jsonPath("$[0].referenceId").value(55));
    }

    @Test
    void topUpReturns201WithTheCompletedTopUp() throws Exception {
        TopUp topUp = new TopUp(10L, null, new BigDecimal("250.00"), TopUpMethod.CARD, "TOPUP-1", TopUpStatus.COMPLETED);
        ReflectionTestUtils.setField(topUp, "id", 55L);
        when(service.topUp(eq(10L), any(BigDecimal.class), eq(TopUpMethod.CARD), isNull())).thenReturn(topUp);

        mvc.perform(post("/api/wallets/10/top-ups").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"amount\":250.00,\"method\":\"CARD\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.topUpId").value(55))
                .andExpect(jsonPath("$.walletId").value(10))
                .andExpect(jsonPath("$.status").value("COMPLETED"));
    }

    @Test
    void topUpWithAZeroAmountIs400() throws Exception {
        mvc.perform(post("/api/wallets/10/top-ups").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"amount\":0,\"method\":\"CARD\"}"))
                .andExpect(status().isBadRequest());
    }
}
