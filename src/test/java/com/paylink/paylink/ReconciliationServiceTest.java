//
// package com.paylink.paylink.Reconciliation.service;
//
// import com.paylink.paylink.Reconciliation.model.DiscrepancyType;
// import com.paylink.paylink.Reconciliation.model.PaymentSnapshot;
// import com.paylink.paylink.Reconciliation.model.ReconciliationReport;
// import com.paylink.paylink.Reconciliation.model.SettlementRecord;
//
// import org.junit.jupiter.api.BeforeEach;
// import org.junit.jupiter.api.Test;
//
// import java.math.BigDecimal;
// import java.time.LocalDate;
// import java.util.List;
// import java.util.Optional;
//
// import static org.junit.jupiter.api.Assertions.assertEquals;
// import static org.junit.jupiter.api.Assertions.assertTrue;
//
// class ReconciliationServiceTest {
//
//    private ReconciliationService service;
//
//    @BeforeEach
//    void setUp() {
//        PaymentLookup paymentLookup = reference -> {
//            switch (reference) {
//                case "PAY-101":
//                    return Optional.of(new PaymentSnapshot(
//                            reference,
//                            new BigDecimal("500.00"),
//                            "SUCCESS"
//                    ));
//
//                case "PAY-102":
//                    return Optional.of(new PaymentSnapshot(
//                            reference,
//                            new BigDecimal("300.00"),
//                            "FAILED"
//                    ));
//
//                case "PAY-103":
//                    return Optional.of(new PaymentSnapshot(
//                            reference,
//                            new BigDecimal("700.00"),
//                            "SUCCESS"
//                    ));
//
//                case "PAY-104":
//                    return Optional.of(new PaymentSnapshot(
//                            reference,
//                            new BigDecimal("200.00"),
//                            "SUCCESS"
//                    ));
//
//                default:
//                    return Optional.empty();
//            }
//        };
//
//        service = new ReconciliationService(paymentLookup);
//    }
//
//    private SettlementRecord createRecord(
//            String reference,
//            String billerTransactionId,
//            String amount,
//            String status
//    ) {
//        return new SettlementRecord(
//                reference,
//                billerTransactionId,
//                new BigDecimal(amount),
//                status,
//                LocalDate.of(2026, 12, 12)
//        );
//    }
//
//    @Test
//    void shouldMatchPaymentWhenStatusAndAmountAreEqual() {
//
//        // Arrange
//        SettlementRecord record = createRecord(
//                "PAY-101",
//                "NET-501",
//                "500.00",
//                "SUCCESS"
//        );
//
//        // Act
//        ReconciliationReport report =
//                service.reconcile(List.of(record));
//
//        // Assert
//        assertEquals(1, report.getTotalRecords());
//        assertEquals(1, report.getMatchedRecords());
//        assertTrue(report.getDiscrepancies().isEmpty());
//    }
//
//    @Test
//    void shouldDetectStatusMismatch() {
//
//        // Arrange: PayLink says FAILED, settlement says SUCCESS
//        SettlementRecord record = createRecord(
//                "PAY-102",
//                "NET-502",
//                "300.00",
//                "SUCCESS"
//        );
//
//        // Act
//        ReconciliationReport report =
//                service.reconcile(List.of(record));
//
//        // Assert
//        assertEquals(1, report.getTotalRecords());
//        assertEquals(0, report.getMatchedRecords());
//        assertEquals(1, report.getDiscrepancies().size());
//
//        assertEquals(
//                DiscrepancyType.STATUS_MISMATCH,
//                report.getDiscrepancies().get(0).getType()
//        );
//    }
//
//    @Test
//    void shouldDetectAmountMismatch() {
//
//        // Arrange: PayLink amount is 700, settlement amount is 750
//        SettlementRecord record = createRecord(
//                "PAY-103",
//                "NET-503",
//                "750.00",
//                "SUCCESS"
//        );
//
//        // Act
//        ReconciliationReport report =
//                service.reconcile(List.of(record));
//
//        // Assert
//        assertEquals(1, report.getTotalRecords());
//        assertEquals(0, report.getMatchedRecords());
//        assertEquals(1, report.getDiscrepancies().size());
//
//        assertEquals(
//                DiscrepancyType.AMOUNT_MISMATCH,
//                report.getDiscrepancies().get(0).getType()
//        );
//    }
//
//    @Test
//    void shouldDetectPaymentNotFoundInPayLink() {
//
//        // Arrange: Settlement contains a payment that PayLink cannot find
//        SettlementRecord record = createRecord(
//                "PAY-999",
//                "NET-999",
//                "100.00",
//                "SUCCESS"
//        );
//
//        // Act
//        ReconciliationReport report =
//                service.reconcile(List.of(record));
//
//        // Assert
//        assertEquals(1, report.getTotalRecords());
//        assertEquals(0, report.getMatchedRecords());
//        assertEquals(1, report.getDiscrepancies().size());
//
//        assertEquals(
//                DiscrepancyType.PAYMENT_NOT_FOUND,
//                report.getDiscrepancies().get(0).getType()
//        );
//    }
//
//    @Test
//    void shouldDetectMultipleDiscrepanciesInSameReport() {
//
//        // Arrange
//        SettlementRecord matched = createRecord(
//                "PAY-101",
//                "NET-501",
//                "500.00",
//                "SUCCESS"
//        );
//
//        SettlementRecord statusMismatch = createRecord(
//                "PAY-102",
//                "NET-502",
//                "300.00",
//                "SUCCESS"
//        );
//
//        SettlementRecord amountMismatch = createRecord(
//                "PAY-103",
//                "NET-503",
//                "750.00",
//                "SUCCESS"
//        );
//
//        SettlementRecord notFound = createRecord(
//                "PAY-999",
//                "NET-999",
//                "100.00",
//                "SUCCESS"
//        );
//
//        // Act
//        ReconciliationReport report = service.reconcile(
//                List.of(matched, statusMismatch, amountMismatch, notFound)
//        );
//
//        // Assert
//        assertEquals(4, report.getTotalRecords());
//        assertEquals(1, report.getMatchedRecords());
//        assertEquals(3, report.getDiscrepancies().size());
//    }
//
//    @Test
//    void shouldReturnEmptyReportWhenSettlementIsEmpty() {
//
//        // Act
//        ReconciliationReport report = service.reconcile(List.of());
//
//        // Assert
//        assertEquals(0, report.getTotalRecords());
//        assertEquals(0, report.getMatchedRecords());
//        assertTrue(report.getDiscrepancies().isEmpty());
//    }
//
//    @Test
//    void shouldMatchAllRecordsWhenAllPaymentsAreConsistent() {
//
//        // Arrange
//        SettlementRecord first = createRecord(
//                "PAY-101",
//                "NET-501",
//                "500.00",
//                "SUCCESS"
//        );
//
//        SettlementRecord second = createRecord(
//                "PAY-104",
//                "NET-504",
//                "200.00",
//                "SUCCESS"
//        );
//
//        // Act
//        ReconciliationReport report =
//                service.reconcile(List.of(first, second));
//
//        // Assert
//        assertEquals(2, report.getTotalRecords());
//        assertEquals(2, report.getMatchedRecords());
//        assertTrue(report.getDiscrepancies().isEmpty());
//    }
// }
