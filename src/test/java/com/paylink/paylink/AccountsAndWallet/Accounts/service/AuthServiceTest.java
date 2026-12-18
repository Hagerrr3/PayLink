package com.paylink.paylink.AccountsAndWallet.Accounts.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.paylink.paylink.AccountsAndWallet.Accounts.domain.Agent;
import com.paylink.paylink.AccountsAndWallet.Accounts.domain.Customer;
import com.paylink.paylink.AccountsAndWallet.Accounts.exception.AuthenticationFailedException;
import com.paylink.paylink.AccountsAndWallet.Accounts.repository.AgentRepository;
import com.paylink.paylink.AccountsAndWallet.Accounts.repository.CustomerRepository;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    CustomerRepository customerRepository;

    @Mock
    AgentRepository agentRepository;

    @Mock
    PasswordEncoder passwordEncoder;

    @Mock
    JwtService jwtService;

    private AuthService authService;

    @BeforeEach
    void setUp() {

        authService = new AuthService(
                customerRepository,
                agentRepository,
                passwordEncoder,
                jwtService
        );
    }

    @Test
    void customerCanLoginSuccessfully() {

        Customer customer = mock(Customer.class);

        when(customerRepository.findByPhoneNumber("01012345678"))
                .thenReturn(Optional.of(customer));

        when(passwordEncoder.matches("password123", "hash"))
                .thenReturn(true);

        when(customer.getPasswordHash()).thenReturn("hash");
        when(customer.getId()).thenReturn(1L);
        when(customer.getFullName()).thenReturn("Customer One");
        when(customer.getPhoneNumber()).thenReturn("01012345678");

        when(customer.isBlockedAt(any())).thenReturn(false);

        when(jwtService.generateToken(
                1L, "01012345678", "CUSTOMER"))
                .thenReturn("customer.jwt");

        when(jwtService.getExpirationMs())
                .thenReturn(3600000L);

        AuthService.LoginResult result =
                authService.loginCustomer(
                        "01012345678",
                        "password123"
                );

        assertEquals("customer.jwt", result.accessToken());
        assertEquals("CUSTOMER", result.accountType());
        assertEquals(1L, result.accountId());
        assertEquals("Customer One", result.fullName());

        verify(jwtService).generateToken(
                1L, "01012345678", "CUSTOMER"
        );
    }

    @Test
    void customerCannotLoginWithIncorrectPassword() {

        Customer customer = mock(Customer.class);

        when(customerRepository.findByPhoneNumber("01012345678"))
                .thenReturn(Optional.of(customer));

        when(customer.getPasswordHash()).thenReturn("hash");

        when(passwordEncoder.matches("wrongpass", "hash"))
                .thenReturn(false);

        assertThrows(
                AuthenticationFailedException.class,
                () -> authService.loginCustomer(
                        "01012345678",
                        "wrongpass"
                )
        );

        verify(jwtService, never())
                .generateToken(any(), any(), any());
    }

    @Test
    void blockedCustomerCannotLogin() {

        Customer customer = mock(Customer.class);

        when(customerRepository.findByPhoneNumber("01012345678"))
                .thenReturn(Optional.of(customer));

        when(customer.getPasswordHash()).thenReturn("hash");

        when(passwordEncoder.matches("password123", "hash"))
                .thenReturn(true);

        when(customer.isBlockedAt(any())).thenReturn(true);

        assertThrows(
                AuthenticationFailedException.class,
                () -> authService.loginCustomer(
                        "01012345678",
                        "password123"
                )
        );

        verify(jwtService, never())
                .generateToken(any(), any(), any());
    }

    @Test
    void agentCanLoginSuccessfully() {

        Agent agent = mock(Agent.class);

        when(agentRepository.findByPhoneNumber("01012345678"))
                .thenReturn(Optional.of(agent));

        when(agent.getPasswordHash()).thenReturn("hash");

        when(passwordEncoder.matches("password123", "hash"))
                .thenReturn(true);

        when(agent.getStatus())
                .thenReturn(com.paylink.paylink.AccountsAndWallet.Accounts.domain.AccountStatus.ACTIVE);

        when(agent.getId()).thenReturn(2L);
        when(agent.getFullName()).thenReturn("Agent One");
        when(agent.getPhoneNumber()).thenReturn("01012345678");

        when(jwtService.generateToken(
                2L, "01012345678", "AGENT"))
                .thenReturn("agent.jwt");

        when(jwtService.getExpirationMs())
                .thenReturn(3600000L);

        AuthService.LoginResult result =
                authService.loginAgent(
                        "01012345678",
                        "password123"
                );

        assertEquals("agent.jwt", result.accessToken());
        assertEquals("AGENT", result.accountType());
        assertEquals(2L, result.accountId());

        verify(jwtService).generateToken(
                2L, "01012345678", "AGENT"
        );
    }

    @Test
    void blockedAgentCannotLogin() {

        Agent agent = mock(Agent.class);

        when(agentRepository.findByPhoneNumber("01012345678"))
                .thenReturn(Optional.of(agent));

        when(agent.getPasswordHash()).thenReturn("hash");

        when(passwordEncoder.matches("password123", "hash"))
                .thenReturn(true);

        when(agent.getStatus())
                .thenReturn(com.paylink.paylink.AccountsAndWallet.Accounts.domain.AccountStatus.BLOCKED);

        assertThrows(
                AuthenticationFailedException.class,
                () -> authService.loginAgent(
                        "01012345678",
                        "password123"
                )
        );

        verify(jwtService, never())
                .generateToken(any(), any(), any());
    }
}