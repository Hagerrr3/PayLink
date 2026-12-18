package com.paylink.paylink.Payment;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.math.BigDecimal;
import java.util.NoSuchElementException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Payments", description = "Pay a bill, check a payment, receive biller callbacks")
@RestController
public class PaymentController {

  private final PaymentService paymentService;

  public PaymentController(PaymentService paymentService) {
    this.paymentService = paymentService;
  }

  public record PayRequest(
      Long customerId,
      Long billerId,
      Long serviceId,
      String billReference,
      BigDecimal amount,
      Long agentId) {}

  public record PaymentResponse(
      Long id,
      String reference,
      String status,
      String reason,
      BigDecimal amount,
      BigDecimal fee,
      BigDecimal total) {
    static PaymentResponse from(PaymentRecord r) {
      return new PaymentResponse(
          r.getId(),
          r.getPaymentReference(),
          r.getStatus(),
          r.getReason(),
          r.getAmount(),
          r.getFee(),
          r.getTotalAmount());
    }
  }

  public record ErrorResponse(String message) {}

  @Operation(
      summary = "Pay a bill (US-9)",
      description =
          "Checks the biller, the amount range and the fraud rules, holds the money in the"
              + " wallet, and sends the payment to the biller. The same Idempotency-Key returns"
              + " the original payment and never creates a second one (US-10). The status is one"
              + " of COMPLETED, REJECTED, FAILED, UNKNOWN or SENT_TO_BILLER (waiting for the"
              + " biller's callback).")
  @ApiResponses({
    @ApiResponse(responseCode = "200", description = "The payment and its current status"),
    @ApiResponse(
        responseCode = "400",
        description = "Invalid amount, or the service does not belong to the biller"),
    @ApiResponse(responseCode = "404", description = "Customer, biller or service not found"),
    @ApiResponse(
        responseCode = "409",
        description = "An identical request is being processed, retry with the same key")
  })
  @PostMapping("/api/payments")
  public PaymentResponse pay(
      @Parameter(description = "Unique key per payment attempt; repeat it to retry safely")
          @RequestHeader("Idempotency-Key")
          String idempotencyKey,
      @RequestBody PayRequest request) {
    return PaymentResponse.from(paymentService.pay(idempotencyKey, request));
  }

  @Operation(
      summary = "Status of one payment (US-3, US-25)",
      description = "Returns the status and the reason if the payment was rejected or failed.")
  @ApiResponses({
    @ApiResponse(responseCode = "200", description = "Payment found"),
    @ApiResponse(responseCode = "404", description = "Payment not found")
  })
  @GetMapping("/api/payments/{id}")
  public PaymentResponse get(@PathVariable Long id) {
    return PaymentResponse.from(paymentService.getPayment(id));
  }

  @Operation(
      summary = "TopUpNet callback (US-15)",
      description =
          "Body like {\"paymentId\":5,\"status\":\"success\"} or \"failed\". A duplicate callback"
              + " for a payment that is already finished is ignored.")
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "Callback accepted, or ignored as a duplicate"),
    @ApiResponse(responseCode = "400", description = "Invalid callback body or status"),
    @ApiResponse(responseCode = "404", description = "Payment not found")
  })
  @PostMapping("/callbacks/topupnet")
  public ResponseEntity<Void> topUpNetCallback(@RequestBody String body) {
    paymentService.handleCallback(body);
    return ResponseEntity.ok().build();
  }

  @ExceptionHandler(NoSuchElementException.class)
  @ResponseStatus(HttpStatus.NOT_FOUND)
  public ErrorResponse notFound(NoSuchElementException e) {
    return new ErrorResponse(e.getMessage());
  }

  @ExceptionHandler(IllegalArgumentException.class)
  @ResponseStatus(HttpStatus.BAD_REQUEST)
  public ErrorResponse badRequest(IllegalArgumentException e) {
    return new ErrorResponse(e.getMessage());
  }

  @ExceptionHandler(IllegalStateException.class)
  @ResponseStatus(HttpStatus.CONFLICT)
  public ErrorResponse conflict(IllegalStateException e) {
    return new ErrorResponse(e.getMessage());
  }

  // two identical requests at the same moment: the second one hits the unique key
  @ExceptionHandler(org.springframework.dao.DataIntegrityViolationException.class)
  @ResponseStatus(HttpStatus.CONFLICT)
  public ErrorResponse duplicate(Exception e) {
    return new ErrorResponse("Duplicate request in progress, retry with the same Idempotency-Key");
  }
}
