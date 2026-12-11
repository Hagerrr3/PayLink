package com.paylink.paylink.Payment;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public abstract class Payment 
{

    private Long id;
    private final BigDecimal amount;
    private final BigDecimal fee;
    private final LocalDateTime createdAt = LocalDateTime.now();
   // private PaymentStatus status = PaymentStatus.INITIATED;

    protected Payment(BigDecimal amount, BigDecimal fee) {
        this.amount = amount;
        this.fee = fee;
    }

    public BigDecimal getTotal() {
        return amount.add(fee);
    }

    

    public Long getId() { return id; }
    public BigDecimal getAmount() { return amount; }
    public BigDecimal getFee() { return fee; }
    public LocalDateTime getCreatedAt() { return createdAt; }
   // public PaymentStatus getStatus() { return status; }
}