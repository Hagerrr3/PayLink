package com.paylink.paylink.AccountsAndWallet.Accounts.config;

import com.paylink.paylink.AccountsAndWallet.Accounts.service.JwtService;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class JwtConfig {

    @Bean
    public JwtService jwtService(
            @Value("${paylink.jwt.secret}") String base64Secret,
            @Value("${paylink.jwt.expiration-ms:3600000}") long expirationMs) {

        return new JwtService(base64Secret, expirationMs);
    }
}