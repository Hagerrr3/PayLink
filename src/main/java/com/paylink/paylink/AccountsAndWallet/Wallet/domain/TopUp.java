package com.paylink.paylink.AccountsAndWallet.Wallet.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/** ERD entity "TopUp": a simulated card payment or agent cash deposit into a wallet (FR-4). */
@Entity
@Table(name = "top_ups")
public class TopUp {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "topup_id")
    private Long id;

    @Column(name = "wallet_id", nullable = false)
    private Long walletId;

    @Column(name = "agent_id")
    private Long agentId;

    @Column(name = "amount", nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_method", nullable = false)
    private TopUpMethod method;

    @Column(name = "transaction_reference", nullable = false)
    private String transactionReference;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private TopUpStatus status;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    protected TopUp() {
        // required by JPA
    }

    public TopUp(Long walletId, Long agentId, BigDecimal amount, TopUpMethod method,
                 String transactionReference, TopUpStatus status) {
        this.walletId = walletId;
        this.agentId = agentId;
        this.amount = amount;
        this.method = method;
        this.transactionReference = transactionReference;
        this.status = status;
        this.createdAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public Long getWalletId() { return walletId; }
    public Long getAgentId() { return agentId; }
    public BigDecimal getAmount() { return amount; }
    public TopUpMethod getMethod() { return method; }
    public String getTransactionReference() { return transactionReference; }
    public TopUpStatus getStatus() { return status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
