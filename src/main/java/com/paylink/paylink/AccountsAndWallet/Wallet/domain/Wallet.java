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

/**
 * ERD entity "Wallet": belongs to exactly one customer or one agent.
 * The ledger is the source of truth; the two balances are a cache that is only
 * changed together with a ledger entry (see the wallet ADR).
 */
@Entity
@Table(name = "wallets")
public class Wallet {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "wallet_id")
    private Long id;

    @Column(name = "customer_id")
    private Long customerId;

    @Column(name = "agent_id")
    private Long agentId;

    @Column(name = "available_balance", nullable = false, precision = 19, scale = 2)
    private BigDecimal availableBalance;

    @Column(name = "held_balance", nullable = false, precision = 19, scale = 2)
    private BigDecimal heldBalance;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private WalletStatus status;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    protected Wallet() {
        // required by JPA
    }

    public static Wallet forCustomer(Long customerId) {
        throw new UnsupportedOperationException("not implemented yet");
    }

    public static Wallet forAgent(Long agentId) {
        throw new UnsupportedOperationException("not implemented yet");
    }

    /** Class diagram: Wallet.deposit(amount). Adds money to the available balance. */
    public void deposit(BigDecimal amount) {
        throw new UnsupportedOperationException("not implemented yet");
    }

    public Long getId() { return id; }
    public Long getCustomerId() { return customerId; }
    public Long getAgentId() { return agentId; }
    public BigDecimal getAvailableBalance() { return availableBalance; }
    public BigDecimal getHeldBalance() { return heldBalance; }
    public WalletStatus getStatus() { return status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
