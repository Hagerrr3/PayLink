package com.paylink.paylink.Payment;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;

import com.paylink.paylink.AccountsAndWallet.Accounts.domain.Customer;
import com.paylink.paylink.AccountsAndWallet.Wallet.domain.Wallet;
import com.paylink.paylink.BillerCatalog.Service;
import com.paylink.paylink.Payment.State.CompletedState;
import com.paylink.paylink.Payment.State.FailedState;
import com.paylink.paylink.Payment.State.FundsHeldState;
import com.paylink.paylink.Payment.State.InitiatedState;
import com.paylink.paylink.Payment.State.RefundedState;
import com.paylink.paylink.Payment.State.RejectedState;
import com.paylink.paylink.Payment.State.SubmittedState;
import com.paylink.paylink.Payment.State.UnknownState;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

public class PaymentStateTest {

  private Payment newPayment() {
    return new BillPayment(
        1L,
        new BigDecimal("350.00"),
        new BigDecimal("2.50"),
        mock(Customer.class),
        mock(Wallet.class),
        "METER-1",
        mock(Service.class));
  }

  private Payment fundsHeld() {
    Payment payment = newPayment();
    payment.holdFunds();
    return payment;
  }

  private Payment submitted() {
    Payment payment = fundsHeld();
    payment.submit();
    return payment;
  }

  private Payment unknown() {
    Payment payment = submitted();
    payment.markUnknown();
    return payment;
  }

  private Payment failed() {
    Payment payment = submitted();
    payment.fail();
    return payment;
  }

  private Payment completed() {
    Payment payment = submitted();
    payment.complete();
    return payment;
  }

  private Payment rejected() {
    Payment payment = newPayment();
    payment.reject();
    return payment;
  }

  private Payment refunded() {
    Payment payment = failed();
    payment.refund();
    return payment;
  }

  // ---- Initiated ----

  // Requirements: US-11 (FR-11) life cycle starts in a defined state
  @Test
  void newPaymentStartsInitiated() {
    assertInstanceOf(InitiatedState.class, newPayment().getCurrentState());
  }

  // Requirements: US-9 (FR-9), US-12 (FR-12) funds are held before the biller is called
  @Test
  void initiatedPaymentCanHoldFunds() {
    Payment payment = newPayment();
    payment.holdFunds();
    assertInstanceOf(FundsHeldState.class, payment.getCurrentState());
  }

  // Requirements: US-22 (FR-18), US-26 (FR-21) payment is Rejected before any money moves
  @Test
  void initiatedPaymentCanBeRejected() {
    Payment payment = newPayment();
    payment.reject();
    assertInstanceOf(RejectedState.class, payment.getCurrentState());
  }

  // Requirements: US-11 (FR-11) a payment cannot skip the hold and the biller call
  @Test
  void initiatedPaymentCannotBeCompleted() {
    assertThrows(IllegalStateException.class, () -> newPayment().complete());
  }

  // ---- FundsHeld ----

  // Requirements: US-9 (FR-9) funds are held, then the biller is called
  @Test
  void fundsHeldPaymentCanBeSubmitted() {
    Payment payment = fundsHeld();
    payment.submit();
    assertInstanceOf(SubmittedState.class, payment.getCurrentState());
  }

  // Requirements: US-11 (FR-11) only allowed transitions; the biller must be called first
  @Test
  void fundsHeldPaymentCannotBeCompleted() {
    assertThrows(IllegalStateException.class, () -> fundsHeld().complete());
  }

  // Requirements: US-11 (FR-11) a refusal needs the biller to be called first (US-12)
  @Test
  void fundsHeldPaymentCannotFail() {
    assertThrows(IllegalStateException.class, () -> fundsHeld().fail());
  }

  // ---- Submitted ----

  // Requirements: US-9 (FR-9) biller confirmation completes the payment
  @Test
  void submittedPaymentCanBeCompleted() {
    Payment payment = submitted();
    payment.complete();
    assertInstanceOf(CompletedState.class, payment.getCurrentState());
  }

  // Requirements: US-12 (FR-12), US-17 biller refusal makes the payment Failed
  @Test
  void submittedPaymentCanFail() {
    Payment payment = submitted();
    payment.fail();
    assertInstanceOf(FailedState.class, payment.getCurrentState());
  }

  // Requirements: US-13 (FR-13) biller timeout makes the payment Unknown
  @Test
  void submittedPaymentCanBecomeUnknown() {
    Payment payment = submitted();
    payment.markUnknown();
    assertInstanceOf(UnknownState.class, payment.getCurrentState());
  }

  // Requirements: US-11 (FR-11) only a Failed payment can be refunded
  @Test
  void submittedPaymentCannotBeRefunded() {
    assertThrows(IllegalStateException.class, () -> submitted().refund());
  }

  // ---- Unknown ----

  // Requirements: US-14 the biller confirms an Unknown payment later
  @Test
  void unknownPaymentCanBeCompleted() {
    Payment payment = unknown();
    payment.complete();
    assertInstanceOf(CompletedState.class, payment.getCurrentState());
  }

  // Requirements: US-14 the biller refuses, or reconciliation finds nothing
  @Test
  void unknownPaymentCanFail() {
    Payment payment = unknown();
    payment.fail();
    assertInstanceOf(FailedState.class, payment.getCurrentState());
  }

  // Requirements: US-13 (FR-13), D-2, D-8 Unknown is never refunded automatically
  @Test
  void unknownPaymentIsNeverRefundedDirectly() {
    assertThrows(IllegalStateException.class, () -> unknown().refund());
  }

  // ---- Failed ----

  // Requirements: US-12 (FR-12), D-1 failed payment gets its full held amount back
  @Test
  void failedPaymentCanBeRefunded() {
    Payment payment = failed();
    payment.refund();
    assertInstanceOf(RefundedState.class, payment.getCurrentState());
  }

  // Requirements: US-11 (FR-11) invalid transition is rejected
  @Test
  void failedPaymentCannotBeCompleted() {
    assertThrows(IllegalStateException.class, () -> failed().complete());
  }

  // ---- Final states ----

  // Requirements: US-11 (FR-11) Completed -> Failed is rejected; D-13 refund of completed is out of
  // scope
  @Test
  void completedPaymentIsFinal() {
    assertThrows(IllegalStateException.class, () -> completed().fail());
    assertThrows(IllegalStateException.class, () -> completed().refund());
    assertThrows(IllegalStateException.class, () -> completed().markUnknown());
  }

  // Requirements: US-22 (FR-18), US-26 (FR-21) a rejected payment holds no money
  @Test
  void rejectedPaymentIsFinal() {
    assertThrows(IllegalStateException.class, () -> rejected().holdFunds());
    assertThrows(IllegalStateException.class, () -> rejected().submit());
  }

  // Requirements: US-11 (FR-11) Refunded is a final state
  @Test
  void refundedPaymentIsFinal() {
    assertThrows(IllegalStateException.class, () -> refunded().refund());
    assertThrows(IllegalStateException.class, () -> refunded().complete());
  }
}
