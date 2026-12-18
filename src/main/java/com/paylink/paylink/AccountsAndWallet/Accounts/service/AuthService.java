package com.paylink.paylink.AccountsAndWallet.Accounts.service;

import com.paylink.paylink.AccountsAndWallet.Accounts.domain.AccountStatus;
import com.paylink.paylink.AccountsAndWallet.Accounts.domain.Agent;
import com.paylink.paylink.AccountsAndWallet.Accounts.domain.Customer;

import com.paylink.paylink.AccountsAndWallet.Accounts.exception.AuthenticationFailedException;

import com.paylink.paylink.AccountsAndWallet.Accounts.repository.AgentRepository;
import com.paylink.paylink.AccountsAndWallet.Accounts.repository.CustomerRepository;

import java.time.LocalDateTime;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class AuthService {

    private static final String CUSTOMER = "CUSTOMER";
    private static final String AGENT = "AGENT";

    private final CustomerRepository customerRepository;
    private final AgentRepository agentRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(
            CustomerRepository customerRepository,
            AgentRepository agentRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService) {

        this.customerRepository = customerRepository;
        this.agentRepository = agentRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    public LoginResult loginCustomer(
            String phoneNumber,
            String rawPassword) {

        String phone = normalisePhone(phoneNumber);

        Customer customer = customerRepository
                .findByPhoneNumber(phone)
                .filter(c -> passwordEncoder.matches(
                        rawPassword, c.getPasswordHash()))
                .filter(c -> !c.isBlockedAt(LocalDateTime.now()))
                .orElseThrow(AuthenticationFailedException::new);

        String token = jwtService.generateToken(
                customer.getId(),
                customer.getPhoneNumber(),
                CUSTOMER
        );

        return new LoginResult(
                token,
                jwtService.getExpirationMs(),
                customer.getId(),
                customer.getFullName(),
                customer.getPhoneNumber(),
                CUSTOMER
        );
    }

    public LoginResult loginAgent(
            String phoneNumber,
            String rawPassword) {

        String phone = normalisePhone(phoneNumber);

        Agent agent = agentRepository
                .findByPhoneNumber(phone)
                .filter(a -> passwordEncoder.matches(
                        rawPassword, a.getPasswordHash()))
                .filter(a -> a.getStatus() == AccountStatus.ACTIVE)
                .orElseThrow(AuthenticationFailedException::new);

        String token = jwtService.generateToken(
                agent.getId(),
                agent.getPhoneNumber(),
                AGENT
        );

        return new LoginResult(
                token,
                jwtService.getExpirationMs(),
                agent.getId(),
                agent.getFullName(),
                agent.getPhoneNumber(),
                AGENT
        );
    }

    private String normalisePhone(String phoneNumber) {

        if (phoneNumber == null || phoneNumber.isBlank()) {
            throw new AuthenticationFailedException();
        }

        return phoneNumber.strip();
    }

    public record LoginResult(
            String accessToken,
            long expiresIn,
            Long accountId,
            String fullName,
            String phoneNumber,
            String accountType
    ) {}
}