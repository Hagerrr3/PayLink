package com.paylink.paylink.AccountsAndWallet.Accounts.web;

import com.paylink.paylink.AccountsAndWallet.Accounts.service.AuthService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Authentication", description = "Customer and agent login")
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    public record LoginRequest(
            @NotBlank String phoneNumber,
            @NotBlank @Size(min = 8, max = 72) String password
    ) {}

    public record LoginResponse(
            String accessToken,
            String tokenType,
            long expiresIn,
            Long accountId,
            String fullName,
            String phoneNumber,
            String accountType
    ) {

        static LoginResponse from(AuthService.LoginResult result) {

            return new LoginResponse(
                    result.accessToken(),
                    "Bearer",
                    result.expiresIn(),
                    result.accountId(),
                    result.fullName(),
                    result.phoneNumber(),
                    result.accountType()
            );
        }
    }

    @Operation(summary = "Customer login")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Login successful"),
            @ApiResponse(responseCode = "400", description = "Invalid request"),
            @ApiResponse(responseCode = "401", description = "Invalid credentials")
    })
    @PostMapping("/customer/login")
    @ResponseStatus(HttpStatus.OK)
    public LoginResponse loginCustomer(
            @Valid @RequestBody LoginRequest request) {

        return LoginResponse.from(
                authService.loginCustomer(
                        request.phoneNumber(),
                        request.password()
                )
        );
    }

    @Operation(summary = "Agent login")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Login successful"),
            @ApiResponse(responseCode = "400", description = "Invalid request"),
            @ApiResponse(responseCode = "401", description = "Invalid credentials")
    })
    @PostMapping("/agent/login")
    @ResponseStatus(HttpStatus.OK)
    public LoginResponse loginAgent(
            @Valid @RequestBody LoginRequest request) {

        return LoginResponse.from(
                authService.loginAgent(
                        request.phoneNumber(),
                        request.password()
                )
        );
    }
}