package com.paylink.paylink.AccountsAndWallet.Wallet.web;

import com.paylink.paylink.AccountsAndWallet.Wallet.service.WalletService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/wallets")
public class WalletController {

    private final WalletService walletService;

    public WalletController(WalletService walletService) {
        this.walletService = walletService;
    }

    @GetMapping
    public Object getByCustomer(@RequestParam Long customerId) {
        throw new UnsupportedOperationException("not implemented yet");
    }

    @GetMapping("/{walletId}/transactions")
    public Object history(@PathVariable Long walletId) {
        throw new UnsupportedOperationException("not implemented yet");
    }

    @PostMapping("/{walletId}/top-ups")
    public Object topUp(@PathVariable Long walletId, @RequestBody Object request) {
        throw new UnsupportedOperationException("not implemented yet");
    }
}
