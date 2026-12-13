package com.paylink.paylink.AccountsAndWallet.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** ERD entity "StaffUser": one table for the Admin and Support actors, told apart by {@link StaffRole}. */
@Entity
@Table(name = "staff_users")
public class StaffUser {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "staff_id")
    private Long id;

    @Column(name = "full_name", nullable = false)
    private String fullName;

    @Column(name = "email", nullable = false, unique = true)
    private String email;

    @Column(name = "password_hash", nullable = false)
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false)
    private StaffRole role;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private AccountStatus status;

    protected StaffUser() {
        // required by JPA
    }

    public StaffUser(String fullName, String email, String passwordHash, StaffRole role) {
        this.fullName = DomainGuards.requireText(fullName, "fullName");
        this.email = DomainGuards.requireText(email, "email");
        this.passwordHash = DomainGuards.requireText(passwordHash, "passwordHash");
        if (role == null) {
            throw new IllegalArgumentException("role must not be null");
        }
        this.role = role;
        this.status = AccountStatus.ACTIVE;
    }

    public boolean hasRole(StaffRole expected) {
        return role == expected;
    }

    public boolean isActive() {
        return status == AccountStatus.ACTIVE;
    }

    public Long getId() { return id; }
    public String getFullName() { return fullName; }
    public String getEmail() { return email; }
    public String getPasswordHash() { return passwordHash; }
    public StaffRole getRole() { return role; }
    public AccountStatus getStatus() { return status; }
}
