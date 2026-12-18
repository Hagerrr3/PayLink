package com.paylink.paylink.FeesAndCommissions.service;

import com.paylink.paylink.AccountsAndWallet.Wallet.domain.LedgerEntryType;
import com.paylink.paylink.AccountsAndWallet.Wallet.domain.Wallet;
import com.paylink.paylink.AccountsAndWallet.Wallet.service.WalletService;
import com.paylink.paylink.FeesAndCommissions.domain.Commission;
import com.paylink.paylink.FeesAndCommissions.repository.CommissionRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CommissionService {

  private final CommissionRepository commissionRepository;
  private final CommissionRateProvider commissionRateProvider;
  private final WalletService walletService;

  public CommissionService(
      CommissionRepository commissionRepository,
      CommissionRateProvider commissionRateProvider,
      WalletService walletService) {

    this.commissionRepository = commissionRepository;
    this.commissionRateProvider = commissionRateProvider;
    this.walletService = walletService;
  }

  @Transactional
  public Commission calculateAndCreditCommission(
      Long agentId, Long paymentId, BigDecimal serviceFee) {

    if (agentId == null || paymentId == null) {
      throw new IllegalArgumentException("Agent ID and Payment ID are required");
    }

    if (serviceFee == null || serviceFee.compareTo(BigDecimal.ZERO) < 0) {
      throw new IllegalArgumentException("Service fee must be zero or greater");
    }

    if (commissionRepository.existsByPaymentId(paymentId)) {
      throw new IllegalStateException("Commission already exists for payment " + paymentId);
    }

    BigDecimal rate = commissionRateProvider.getCommissionRate();

    BigDecimal commissionAmount = serviceFee.multiply(rate).setScale(2, RoundingMode.HALF_UP);

    Commission commission =
        commissionRepository.save(new Commission(agentId, paymentId, commissionAmount, rate));

    if (commissionAmount.compareTo(BigDecimal.ZERO) > 0) {

      Wallet agentWallet = walletService.getByAgentId(agentId);

      walletService.credit(
          agentWallet.getId(),
          commissionAmount,
          LedgerEntryType.COMMISSION,
          paymentId,
          "Agent commission for payment " + paymentId);
    }

    return commission;
  }
}
