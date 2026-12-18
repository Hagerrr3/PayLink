package com.paylink.paylink.AccountsAndWallet.Wallet.web;

import com.paylink.paylink.AccountsAndWallet.Wallet.domain.*;
import com.paylink.paylink.AccountsAndWallet.Wallet.service.WalletService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Wallets", description = "Wallet balance, transaction history and top-ups")
@RestController
@RequestMapping("/api/wallets")
public class WalletController {

  private final WalletService walletService;

  public WalletController(WalletService walletService) {
    this.walletService = walletService;
  }

  public record TopUpRequest(
      @NotNull @DecimalMin("0.01") BigDecimal amount, @NotNull TopUpMethod method, Long agentId) {}

  public record WalletResponse(
      Long walletId,
      Long customerId,
      Long agentId,
      BigDecimal availableBalance,
      BigDecimal heldBalance,
      WalletStatus status) {
    static WalletResponse from(Wallet w) {
      return new WalletResponse(
          w.getId(),
          w.getCustomerId(),
          w.getAgentId(),
          w.getAvailableBalance(),
          w.getHeldBalance(),
          w.getStatus());
    }
  }

  public record LedgerEntryResponse(
      Long id,
      LedgerEntryType entryType,
      BalanceType balanceType,
      BigDecimal amount,
      ReferenceType referenceType,
      Long referenceId,
      String description,
      LocalDateTime createdAt) {
    static LedgerEntryResponse from(LedgerEntry e) {
      return new LedgerEntryResponse(
          e.getId(),
          e.getEntryType(),
          e.getBalanceType(),
          e.getAmount(),
          e.getReferenceType(),
          e.getReferenceId(),
          e.getDescription(),
          e.getCreatedAt());
    }
  }

  public record TopUpResponse(
      Long topUpId,
      Long walletId,
      Long agentId,
      BigDecimal amount,
      TopUpMethod method,
      TopUpStatus status,
      String transactionReference,
      LocalDateTime createdAt) {
    static TopUpResponse from(TopUp t) {
      return new TopUpResponse(
          t.getId(),
          t.getWalletId(),
          t.getAgentId(),
          t.getAmount(),
          t.getMethod(),
          t.getStatus(),
          t.getTransactionReference(),
          t.getCreatedAt());
    }
  }

  @Operation(summary = "Get a customer's wallet with available and held balance (FR-3)")
  @ApiResponses({
    @ApiResponse(responseCode = "200", description = "Wallet found"),
    @ApiResponse(responseCode = "400", description = "customerId parameter missing"),
    @ApiResponse(responseCode = "404", description = "The customer has no wallet")
  })
  @GetMapping
  public WalletResponse getByCustomer(@RequestParam Long customerId) {
    return WalletResponse.from(walletService.getByCustomerId(customerId));
  }

  @Operation(summary = "List a wallet's ledger entries, newest first (FR-3)")
  @ApiResponses({
    @ApiResponse(responseCode = "200", description = "Ledger entries"),
    @ApiResponse(responseCode = "404", description = "Wallet not found")
  })
  @GetMapping("/{walletId}/transactions")
  public List<LedgerEntryResponse> history(@PathVariable Long walletId) {
    return walletService.getHistory(walletId).stream().map(LedgerEntryResponse::from).toList();
  }

  @Operation(
      summary = "Top up a wallet by simulated card or agent cash (FR-4)",
      description = "AGENT_CASH requires agentId. The top-up completes immediately.")
  @ApiResponses({
    @ApiResponse(responseCode = "201", description = "Top-up completed"),
    @ApiResponse(
        responseCode = "400",
        description = "Invalid amount, missing method, or agent missing for cash"),
    @ApiResponse(responseCode = "404", description = "Wallet not found")
  })
  @PostMapping("/{walletId}/top-ups")
  @ResponseStatus(HttpStatus.CREATED)
  public TopUpResponse topUp(
      @PathVariable Long walletId, @Valid @RequestBody TopUpRequest request) {
    return TopUpResponse.from(
        walletService.topUp(walletId, request.amount(), request.method(), request.agentId()));
  }
}
