package com.paylink.paylink.AccountsAndWallet.Accounts.service;

import static org.junit.jupiter.api.Assertions.*;

import io.jsonwebtoken.Claims;

import java.util.Base64;

import org.junit.jupiter.api.Test;

class JwtServiceTest {

    @Test
    void generatedTokenContainsCorrectClaims() {

        String secret = Base64.getEncoder().encodeToString(
                "0123456789abcdef0123456789abcdef".getBytes()
        );

        JwtService jwtService =
                new JwtService(secret, 60000);

        String token = jwtService.generateToken(
                42L,
                "01012345678",
                "CUSTOMER"
        );

        Claims claims =
                jwtService.parseAndValidate(token);

        assertEquals("42", claims.getSubject());

        assertEquals(
                "01012345678",
                claims.get("phoneNumber", String.class)
        );

        assertEquals(
                "CUSTOMER",
                claims.get("accountType", String.class)
        );

        assertNotNull(claims.getIssuedAt());
        assertNotNull(claims.getExpiration());
    }

    @Test
    void invalidTokenIsRejected() {

        String secret = Base64.getEncoder().encodeToString(
                "0123456789abcdef0123456789abcdef".getBytes()
        );

        JwtService jwtService =
                new JwtService(secret, 60000);

        assertThrows(
                Exception.class,
                () -> jwtService.parseAndValidate("invalid.token.value")
        );
    }
}