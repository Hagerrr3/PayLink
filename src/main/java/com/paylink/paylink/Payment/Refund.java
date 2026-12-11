package com.paylink.paylink.Payment;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class Refund {
    private Long id;
    private BigDecimal amount;
    private String reason;
    private String status;
    private LocalDateTime requestedAt;
    private Payment payment;

    public Refund(Long id, BigDecimal amount, String reason, Payment payment) {
        this.id = id;
        this.amount = amount;
        this.reason = reason;
        this.status = "PENDING";
        this.requestedAt = LocalDateTime.now();
        this.payment = payment;
    }

    // Getters and Setters
    public Long getId() { return id; }
    public BigDecimal getAmount() { return amount; }
    public String getReason() { return reason; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public LocalDateTime getRequestedAt() { return requestedAt; }
    public Payment getPayment() { return payment; }
}
