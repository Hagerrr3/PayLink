// package com.paylink.paylink.Payment;

// import com.paylink.paylink.AccountsAndWallet.Hold;
// import com.paylink.paylink.AccountsAndWallet.User;
// import com.paylink.paylink.AccountsAndWallet.Wallet;
// import com.paylink.paylink.AccountsAndWallet.WalletService;
// import com.paylink.paylink.BillerCatalog.Service;
// import com.paylink.paylink.BillerIntegration.PaymentSubmissionProvider;
// import com.paylink.paylink.FeesAndCommissions.FeeCalculator;
// import com.paylink.paylink.FraudChecks.FraudCheckService;
// import com.paylink.paylink.FraudChecks.IdempotencyService;
// import com.paylink.paylink.Payment.State.CompletedState;
// import com.paylink.paylink.Payment.State.FailedState;
// import com.paylink.paylink.Payment.State.FundsHeldState;
// import com.paylink.paylink.Payment.State.RefundedState;
// import com.paylink.paylink.Payment.State.RejectedState;
// import com.paylink.paylink.Payment.State.SubmittedState;
// import com.paylink.paylink.Payment.State.UnknownState;
// import java.math.BigDecimal;
// import java.util.concurrent.CompletableFuture;
// import java.util.concurrent.TimeUnit;
// import java.util.concurrent.TimeoutException;

// public class PaymentService {
//   private static final long BILLER_TIMEOUT_SECONDS = 10;

//   private final WalletService walletService;
//   private final FeeCalculator feeCalculator;
//   private final FraudCheckService fraudCheckService;
//
//

//   public PaymentService(
//       WalletService walletService,
//       FeeCalculator feeCalculator,
//       FraudCheckService fraudCheckService,
//       IdempotencyService idempotencyService,
//       PaymentSubmissionProvider paymentSubmissionProvider) {
//     this.walletService = walletService;
//     this.feeCalculator = feeCalculator;
//     this.fraudCheckService = fraudCheckService;
//     this.idempotencyService = idempotencyService;
//
//   }

//   public Payment createPayment(
//       User user,
//       Wallet wallet,
//       Service service,
//       String billReference,
//       BigDecimal amount
//        )
//
//     if (existing != null) {
//       return existing;
//     }
//
//     BigDecimal fee = feeCalculator.calculateFee(service, amount);
//     return new BillPayment(null, amount, fee, user, wallet, billReference, service);
//   }

//   public void processPayment(Payment payment) {
//     if (!fraudCheckService.validate(payment.getUser(), payment.getAmount())) {
//       payment.changeState(new RejectedState());
//       return;
//     }

//     Hold hold = walletService.placeHold(payment.getWallet(), payment.getTotalAmount());
//     if (hold == null) {
//       payment.changeState(new RejectedState());
//       return;
//     }
//     payment.setHold(hold);
//     payment.changeState(new FundsHeldState());

//     payment.changeState(new SubmittedState());
//     try {
//       String receipt =
//           CompletableFuture.supplyAsync(() -> paymentSubmissionProvider.submit(payment))
//               .get(BILLER_TIMEOUT_SECONDS, TimeUnit.SECONDS);
//       if (receipt != null) {
//         walletService.captureHold(hold);
//         payment.changeState(new CompletedState());
//       } else {
//         payment.changeState(new FailedState());
//         refundFailedPayment(payment);
//       }
//     } catch (TimeoutException e) {
//       payment.changeState(new UnknownState());
//     } catch (Exception e) {
//       payment.changeState(new UnknownState());
//     }
//   }

//   public Refund refundFailedPayment(Payment payment) {
//     if (!(payment.getCurrentState() instanceof FailedState) || payment.getHold() == null) {
//       return null;
//     }
//     walletService.releaseHold(payment.getHold());
//     payment.changeState(new RefundedState());
//     return new Refund(payment, payment.getTotalAmount(), "BILLER_FAILURE");
//   }

/*
      SubmissionResult result = provider.submit(payment);
      switch (result.getStatus()) {
        case COMPLETED -> {
          payment.complete();
          walletService.captureHold(hold);
        }
        case FAILED -> {
          payment.fail();
          refundFailedPayment(payment);
        }
        case UNKNOWN -> payment.markUnknown();
        case PENDING -> { }
      }
 */
// }
