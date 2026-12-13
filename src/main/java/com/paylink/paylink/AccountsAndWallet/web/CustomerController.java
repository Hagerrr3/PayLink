package com.paylink.paylink.AccountsAndWallet.web;

import com.paylink.paylink.AccountsAndWallet.domain.AccountStatus;
import com.paylink.paylink.AccountsAndWallet.domain.Customer;
import com.paylink.paylink.AccountsAndWallet.domain.VerificationLevel;
import com.paylink.paylink.AccountsAndWallet.service.CustomerService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/customers")
public class CustomerController {

    static final String EGYPTIAN_MOBILE = "^01[0125][0-9]{8}$";

    private final CustomerService customerService;

    public CustomerController(CustomerService customerService) {
        this.customerService = customerService;
    }

    public record RegisterRequest(
            @NotBlank String fullName,
            @NotBlank @Pattern(regexp = EGYPTIAN_MOBILE, message = "must be an Egyptian mobile number, e.g. 01012345678") String phoneNumber,
            @NotBlank @Email String email,
            @NotBlank @Size(min = 8, max = 72) String password) {
    }

    public record UpdateProfileRequest(
            @NotBlank String fullName,
            @NotBlank @Pattern(regexp = EGYPTIAN_MOBILE, message = "must be an Egyptian mobile number, e.g. 01012345678") String phoneNumber,
            @NotBlank @Email String email) {
    }

    /** Deliberately has no password or password hash field. */
    public record CustomerResponse(Long id, String fullName, String phoneNumber, String email,
                                   VerificationLevel verificationLevel, AccountStatus status,
                                   LocalDateTime createdAt) {
        static CustomerResponse from(Customer c) {
            return new CustomerResponse(c.getId(), c.getFullName(), c.getPhoneNumber(), c.getEmail(),
                    c.getVerificationLevel(), c.getStatus(), c.getCreatedAt());
        }
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CustomerResponse register(@Valid @RequestBody RegisterRequest request) {
        return CustomerResponse.from(customerService.register(
                request.fullName(), request.phoneNumber(), request.email(), request.password()));
    }

    @GetMapping("/{id}")
    public CustomerResponse get(@PathVariable Long id) {
        return CustomerResponse.from(customerService.getById(id));
    }

    @PutMapping("/{id}/profile")
    public CustomerResponse updateProfile(@PathVariable Long id, @Valid @RequestBody UpdateProfileRequest request) {
        return CustomerResponse.from(customerService.updateProfile(
                id, request.fullName(), request.phoneNumber(), request.email()));
    }

    @PostMapping("/{id}/verification-upgrade")
    public CustomerResponse upgradeVerification(@PathVariable Long id) {
        return CustomerResponse.from(customerService.upgradeVerification(id));
    }

    // X-Staff-Id is a temporary stand-in for the authenticated staff member (no login yet).
    @PostMapping("/{id}/block")
    public CustomerResponse block(@PathVariable Long id, @RequestHeader("X-Staff-Id") Long staffId,
                                  @Valid @RequestBody AccountActionRequest request) {
        return CustomerResponse.from(customerService.blockCustomer(staffId, id, request.reason()));
    }

    @PostMapping("/{id}/unblock")
    public CustomerResponse unblock(@PathVariable Long id, @RequestHeader("X-Staff-Id") Long staffId,
                                    @Valid @RequestBody AccountActionRequest request) {
        return CustomerResponse.from(customerService.unblockCustomer(staffId, id, request.reason()));
    }
}
