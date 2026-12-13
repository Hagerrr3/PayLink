package com.paylink.paylink.AccountsAndWallet.domain;

import com.paylink.paylink.AccountsAndWallet.exception.InvalidAccountStateException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

/** ERD entity "Agent": a small shop with a PayLink terminal. Created by an admin, never self-registered. */
@Entity
@Table(name = "agents")
public class Agent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "agent_id")
    private Long id;

    @Column(name = "full_name", nullable = false)
    private String fullName;

    @Column(name = "phone_number", nullable = false, unique = true)
    private String phoneNumber;

    @Column(name = "shop_name", nullable = false)
    private String shopName;

    @Column(name = "shop_address", nullable = false)
    private String shopAddress;

    /** Not in the ERD; added because the use case diagram lets agents log in (UC2). */
    @Column(name = "password_hash", nullable = false)
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private AccountStatus status;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    protected Agent() {
        // required by JPA
    }

    public Agent(String fullName, String phoneNumber, String shopName, String shopAddress, String passwordHash) {
        this.fullName = DomainGuards.requireText(fullName, "fullName");
        this.phoneNumber = DomainGuards.requireText(phoneNumber, "phoneNumber");
        this.shopName = DomainGuards.requireText(shopName, "shopName");
        this.shopAddress = DomainGuards.requireText(shopAddress, "shopAddress");
        this.passwordHash = DomainGuards.requireText(passwordHash, "passwordHash");
        this.status = AccountStatus.ACTIVE;
        this.createdAt = LocalDateTime.now();
    }

    public void block() {
        if (status == AccountStatus.BLOCKED) {
            throw new InvalidAccountStateException("Agent is already blocked");
        }
        this.status = AccountStatus.BLOCKED;
    }

    public void unblock() {
        if (status == AccountStatus.ACTIVE) {
            throw new InvalidAccountStateException("Agent is not blocked");
        }
        this.status = AccountStatus.ACTIVE;
    }

    public Long getId() { return id; }
    public String getFullName() { return fullName; }
    public String getPhoneNumber() { return phoneNumber; }
    public String getShopName() { return shopName; }
    public String getShopAddress() { return shopAddress; }
    public String getPasswordHash() { return passwordHash; }
    public AccountStatus getStatus() { return status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
