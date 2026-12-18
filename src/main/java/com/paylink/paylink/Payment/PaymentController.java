package com.paylink.paylink.Payment;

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

  // US-9, US-10: pay a bill; the same Idempotency-Key returns the original result
  @PostMapping("/payments")
  public PaymentResponse pay(
      @RequestHeader("Idempotency-Key") String idempotencyKey, @RequestBody PayRequest request) {
    return PaymentResponse.from(paymentService.pay(idempotencyKey, request));
  }

  // US-3, US-25: status of one payment
  @GetMapping("/payments/{id}")
  public PaymentResponse get(@PathVariable Long id) {
    return PaymentResponse.from(paymentService.getPayment(id));
  }

  // US-15: TopUpNet callback ("success" / "failed"), duplicates ignored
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
