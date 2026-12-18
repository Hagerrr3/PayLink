package com.paylink.paylink.Payment;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.paylink.paylink.AccountsAndWallet.Accounts.domain.Customer;
import com.paylink.paylink.AccountsAndWallet.Wallet.domain.Wallet;
import com.paylink.paylink.BillerCatalog.Biller;
import com.paylink.paylink.BillerCatalog.Service;
import com.paylink.paylink.BillerIntegration.AquaCoAdapter;
import com.paylink.paylink.BillerIntegration.BillerAdapter;
import com.paylink.paylink.BillerIntegration.ElectroCoAdapter;
import com.paylink.paylink.BillerIntegration.SubmissionResult;
import com.paylink.paylink.BillerIntegration.SubmissionResult.Status;
import com.paylink.paylink.Notifications.events.PaymentCompletedEvent;
import com.paylink.paylink.Notifications.events.PaymentFailedEvent;
import com.paylink.paylink.Notifications.model.NotificationChannel;
import com.paylink.paylink.Payment.State.CompletedState;
import com.paylink.paylink.Payment.State.FailedState;
import com.paylink.paylink.Payment.State.SubmittedState;
import com.paylink.paylink.Payment.State.UnknownState;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;

class PaymentServiceTest {

  private final ApplicationEventPublisher eventPublisher = mock(ApplicationEventPublisher.class);
  private final ElectroCoAdapter adapter = mock(ElectroCoAdapter.class);
  private final PaymentService paymentService = new PaymentService(eventPublisher);

  // A payment whose service belongs to a biller that uses the given adapter.
  private BillPayment newPayment(BillerAdapter billerAdapter) {
    Service service =
        new Service(
            1L,
            "Electricity",
            new BigDecimal("5"),
            new BigDecimal("10000"),
            List.of("meterNumber"),
            true);
    new Biller(1L, "Biller", "ELECTRICITY", true, List.of(service), billerAdapter);
    return new BillPayment(
        1L,
        new BigDecimal("350.00"),
        new BigDecimal("2.50"),
        mock(Customer.class),
        mock(Wallet.class),
        "METER-1",
        service);
  }

  private void process(BillPayment payment) {
    paymentService.processPayment(payment, "test@example.com", NotificationChannel.EMAIL);
  }

  private Object publishedEvent() {
    ArgumentCaptor<Object> captor = ArgumentCaptor.forClass(Object.class);
    verify(eventPublisher).publishEvent(captor.capture());
    return captor.getValue();
  }

  // Requirement: US-9 (FR-9 - Pay a bill: on confirmation, the payment is Completed) & US-29 (FR-22
  // - Notifications on completion)
  @Test
  void aConfirmedPaymentIsCompletedAndTheCustomerIsNotified() {
    BillPayment payment = newPayment(adapter);
    when(adapter.submit(any(), any())).thenReturn(new SubmissionResult(Status.COMPLETED, "REF-1"));

    process(payment);

    assertInstanceOf(CompletedState.class, payment.getCurrentState());
    assertInstanceOf(PaymentCompletedEvent.class, publishedEvent());
  }

  // Requirement: Hard Case 3 (FR-12, FR-22), US-12 (FR-12 - Hold and release funds), US-17 (Biller
  // refusal), & US-29 (FR-22 - Notifications on failure)
  @Test
  void aRefusedPaymentFailsAndTheCustomerIsNotified() {
    BillPayment payment = newPayment(adapter);
    when(adapter.submit(any(), any())).thenReturn(new SubmissionResult(Status.FAILED, null));

    process(payment);

    assertInstanceOf(FailedState.class, payment.getCurrentState());
    assertInstanceOf(PaymentFailedEvent.class, publishedEvent());
  }

  // Requirement: Hard Case 2 (FR-13 - ElectroCo takes 12 s to answer), US-13 (FR-13 - Timeout
  // becomes Unknown, never refunded automatically), & D-8
  @Test
  void aTimeoutLeavesThePaymentUnknownAndNothingIsRefunded() {
    BillPayment payment = newPayment(adapter);
    when(adapter.submit(any(), any())).thenReturn(new SubmissionResult(Status.UNKNOWN, null));

    process(payment);

    assertInstanceOf(UnknownState.class, payment.getCurrentState());
    verify(eventPublisher, never()).publishEvent(any(Object.class));
  }

  // Requirement: US-15 (FR-14 - Async callbacks: TopUpNet async flow awaiting callback) & US-16
  // (FR-15 - Multiple biller formats: TopUpNet async)
  @Test
  void anAsyncBillerPaymentWaitsForItsCallback() {
    BillPayment payment = newPayment(adapter);
    when(adapter.submit(any(), any())).thenReturn(new SubmissionResult(Status.PENDING, "TOPUP-9"));

    process(payment);

    assertInstanceOf(SubmittedState.class, payment.getCurrentState());
    verify(eventPublisher, never()).publishEvent(any(Object.class));
  }

  // Requirement: Section 1 (Failed notifications - payment must still complete) & US-29 (FR-23 -
  // SMS provider down: payment still completes)
  @Test
  void aFailedNotificationNeverChangesTheCompletedPayment() {
    BillPayment payment = newPayment(adapter);
    when(adapter.submit(any(), any())).thenReturn(new SubmissionResult(Status.COMPLETED, "REF-1"));
    doThrow(new RuntimeException("SMS provider down"))
        .when(eventPublisher)
        .publishEvent(any(Object.class));

    assertDoesNotThrow(() -> process(payment));

    assertInstanceOf(CompletedState.class, payment.getCurrentState());
  }

  // Requirement: US-16 (FR-15 - Multiple biller formats), US-18 (Biller outage isolation), & US-19
  // / Hard Case 8 (NFR-4 - Modifiability)
  @Test
  void aPaymentIsSubmittedToItsOwnBillersAdapterOnly() {
    AquaCoAdapter otherAdapter = mock(AquaCoAdapter.class);
    BillPayment payment = newPayment(adapter);
    newPayment(otherAdapter);
    when(adapter.submit(any(), any())).thenReturn(new SubmissionResult(Status.COMPLETED, "REF-1"));

    process(payment);

    verify(adapter).submit(payment.getId(), payment.getAmount());
    verify(otherAdapter, never()).submit(payment.getId(), payment.getAmount());
  }
}
