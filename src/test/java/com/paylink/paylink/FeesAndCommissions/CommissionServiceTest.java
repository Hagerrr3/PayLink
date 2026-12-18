package com.paylink.paylink.FeesAndCommissions;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.paylink.paylink.AccountsAndWallet.Wallet.domain.LedgerEntryType;
import com.paylink.paylink.AccountsAndWallet.Wallet.domain.Wallet;
import com.paylink.paylink.AccountsAndWallet.Wallet.service.WalletService;
import com.paylink.paylink.FeesAndCommissions.domain.Commission;
import com.paylink.paylink.FeesAndCommissions.domain.CommissionStatus;
import com.paylink.paylink.FeesAndCommissions.repository.CommissionRepository;
import com.paylink.paylink.FeesAndCommissions.service.CommissionRateProvider;
import com.paylink.paylink.FeesAndCommissions.service.CommissionService;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CommissionServiceTest {

  @Mock private CommissionRepository commissionRepository;

  @Mock private CommissionRateProvider commissionRateProvider;

  @Mock private WalletService walletService;

  @Mock private Wallet agentWallet;

  @InjectMocks private CommissionService commissionService;

  private final Long agentId = 10L;
  private final Long paymentId = 100L;

  @Test
  void shouldCalculateSaveAndCreditCommission() {

    // Arrange
    BigDecimal serviceFee = new BigDecimal("10.00");
    BigDecimal commissionRate = new BigDecimal("0.40");

    when(commissionRepository.existsByPaymentId(paymentId)).thenReturn(false);

    when(commissionRateProvider.getCommissionRate()).thenReturn(commissionRate);

    when(walletService.getByAgentId(agentId)).thenReturn(agentWallet);

    when(agentWallet.getId()).thenReturn(20L);

    when(commissionRepository.save(any(Commission.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));

    // Act
    Commission result =
        commissionService.calculateAndCreditCommission(agentId, paymentId, serviceFee);

    // Assert
    assertEquals(new BigDecimal("4.00"), result.getCommissionAmount());
    assertEquals(commissionRate, result.getCommissionRate());
    assertEquals(CommissionStatus.CREDITED, result.getStatus());

    verify(commissionRepository).save(any(Commission.class));

    verify(walletService)
        .credit(
            20L,
            new BigDecimal("4.00"),
            LedgerEntryType.COMMISSION,
            paymentId,
            "Agent commission for payment " + paymentId);
  }

  @Test
  void shouldSaveCommissionWithoutWalletCreditWhenServiceFeeIsZero() {

    // Arrange
    when(commissionRepository.existsByPaymentId(paymentId)).thenReturn(false);

    when(commissionRateProvider.getCommissionRate()).thenReturn(new BigDecimal("0.40"));

    when(commissionRepository.save(any(Commission.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));

    // Act
    Commission result =
        commissionService.calculateAndCreditCommission(agentId, paymentId, BigDecimal.ZERO);

    // Assert
    assertEquals(0, result.getCommissionAmount().compareTo(BigDecimal.ZERO));

    verify(commissionRepository).save(any(Commission.class));
    verifyNoInteractions(walletService);
  }

  @Test
  void shouldRejectDuplicateCommissionForSamePayment() {

    // Arrange
    when(commissionRepository.existsByPaymentId(paymentId)).thenReturn(true);

    // Act & Assert
    assertThrows(
        IllegalStateException.class,
        () ->
            commissionService.calculateAndCreditCommission(
                agentId, paymentId, new BigDecimal("10.00")));

    verify(commissionRepository, never()).save(any(Commission.class));
    verifyNoInteractions(commissionRateProvider, walletService);
  }

  @Test
  void shouldRejectNegativeServiceFee() {

    // Act & Assert
    assertThrows(
        IllegalArgumentException.class,
        () ->
            commissionService.calculateAndCreditCommission(
                agentId, paymentId, new BigDecimal("-10.00")));

    verifyNoInteractions(commissionRepository, commissionRateProvider, walletService);
  }

  @Test
  void shouldRejectNullServiceFee() {

    // Act & Assert
    assertThrows(
        IllegalArgumentException.class,
        () -> commissionService.calculateAndCreditCommission(agentId, paymentId, null));

    verifyNoInteractions(commissionRepository, commissionRateProvider, walletService);
  }

  @Test
  void shouldRejectNullAgentId() {

    // Act & Assert
    assertThrows(
        IllegalArgumentException.class,
        () ->
            commissionService.calculateAndCreditCommission(
                null, paymentId, new BigDecimal("10.00")));

    verifyNoInteractions(commissionRepository, commissionRateProvider, walletService);
  }

  @Test
  void shouldRejectNullPaymentId() {

    // Act & Assert
    assertThrows(
        IllegalArgumentException.class,
        () ->
            commissionService.calculateAndCreditCommission(agentId, null, new BigDecimal("10.00")));

    verifyNoInteractions(commissionRepository, commissionRateProvider, walletService);
  }

  @Test
  void shouldRoundCommissionAmountToTwoDecimalPlaces() {

    // Arrange
    BigDecimal serviceFee = new BigDecimal("10.01");

    when(commissionRepository.existsByPaymentId(paymentId)).thenReturn(false);

    when(commissionRateProvider.getCommissionRate()).thenReturn(new BigDecimal("0.40"));

    when(walletService.getByAgentId(agentId)).thenReturn(agentWallet);

    when(agentWallet.getId()).thenReturn(20L);

    when(commissionRepository.save(any(Commission.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));

    // Act
    Commission result =
        commissionService.calculateAndCreditCommission(agentId, paymentId, serviceFee);

    // Assert
    assertEquals(0, result.getCommissionAmount().compareTo(new BigDecimal("4.00")));

    verify(walletService)
        .credit(
            20L,
            new BigDecimal("4.00"),
            LedgerEntryType.COMMISSION,
            paymentId,
            "Agent commission for payment " + paymentId);
  }
}
