package com.paylink.paylink.Payment;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "payments")
public class PaymentRecord {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  @Column(name = "payment_id")
  private Long id;

  @Column(name = "payment_reference", nullable = false, updatable = false)
  private String paymentReference;

  @Column(name = "customer_id", nullable = false)
  private Long customerId;

  @Column(name = "agent_id")
  private Long agentId;

  @Column(name = "service_id", nullable = false)
  private Long serviceId;

  @Column(name = "bill_reference", nullable = false)
  private String billReference;

  @Column(name = "idempotency_key", nullable = false)
  private String idempotencyKey;

  @Column(nullable = false, precision = 19, scale = 2)
  private BigDecimal amount;

  @Column(name = "service_fee", nullable = false, precision = 19, scale = 2)
  private BigDecimal fee;

  @Column(name = "total_amount", nullable = false, precision = 19, scale = 2)
  private BigDecimal totalAmount;

  @Column(nullable = false)
  private String status;

  @Column(name = "failure_reason")
  private String reason;

  @Column(name = "retry_count", nullable = false)
  private int retryCount;

  @Column(name = "next_retry_at")
  private LocalDateTime nextRetryAt;

  @Version private Long version;

  @Column(name = "created_at", nullable = false, updatable = false)
  private LocalDateTime createdAt;

  @Column(name = "completed_at")
  private LocalDateTime completedAt;

  protected PaymentRecord() {
    // required by JPA
  }

  public PaymentRecord(
      Long customerId,
      Long serviceId,
      String billReference,
      BigDecimal amount,
      BigDecimal fee,
      BigDecimal totalAmount,
      String idempotencyKey) {
    this.paymentReference = "PAY-" + UUID.randomUUID();
    this.customerId = customerId;
    this.serviceId = serviceId;
    this.billReference = billReference;
    this.amount = amount;
    this.fee = fee;
    this.totalAmount = totalAmount;
    this.idempotencyKey = idempotencyKey;
    this.status = "INITIATED";
    this.createdAt = LocalDateTime.now();
  }

  public Long getId() {
    return id;
  }

  public String getPaymentReference() {
    return paymentReference;
  }

  public Long getCustomerId() {
    return customerId;
  }

  public Long getAgentId() {
    return agentId;
  }

  public Long getServiceId() {
    return serviceId;
  }

  public String getBillReference() {
    return billReference;
  }

  public String getIdempotencyKey() {
    return idempotencyKey;
  }

  public BigDecimal getAmount() {
    return amount;
  }

  public BigDecimal getFee() {
    return fee;
  }

  public BigDecimal getTotalAmount() {
    return totalAmount;
  }

  public String getStatus() {
    return status;
  }

  public String getReason() {
    return reason;
  }

  public int getRetryCount() {
    return retryCount;
  }

  public LocalDateTime getNextRetryAt() {
    return nextRetryAt;
  }

  public LocalDateTime getCreatedAt() {
    return createdAt;
  }

  public LocalDateTime getCompletedAt() {
    return completedAt;
  }

  public void setAgentId(Long agentId) {
    this.agentId = agentId;
  }

  public void setStatus(String status) {
    this.status = status;
  }

  public void setReason(String reason) {
    this.reason = reason;
  }

  public void setRetryCount(int retryCount) {
    this.retryCount = retryCount;
  }

  public void setNextRetryAt(LocalDateTime nextRetryAt) {
    this.nextRetryAt = nextRetryAt;
  }

  public void setCompletedAt(LocalDateTime completedAt) {
    this.completedAt = completedAt;
  }
}
