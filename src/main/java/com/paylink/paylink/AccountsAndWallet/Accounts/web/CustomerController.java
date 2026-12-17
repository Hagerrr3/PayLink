package com.paylink.paylink.AccountsAndWallet.Accounts.web;

import com.paylink.paylink.AccountsAndWallet.Accounts.domain.AccountStatus;
import com.paylink.paylink.AccountsAndWallet.Accounts.domain.Customer;
import com.paylink.paylink.AccountsAndWallet.Accounts.domain.VerificationLevel;
import com.paylink.paylink.AccountsAndWallet.Accounts.service.CustomerService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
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

@Tag(
    name = "Customers",
    description = "Customer registration, profile, verification level and blocking")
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
      @NotBlank
          @Pattern(
              regexp = EGYPTIAN_MOBILE,
              message = "must be an Egyptian mobile number, e.g. 01012345678")
          String phoneNumber,
      @NotBlank @Email String email,
      @NotBlank @Size(min = 8, max = 72) String password) {}

  public record UpdateProfileRequest(
      @NotBlank String fullName,
      @NotBlank
          @Pattern(
              regexp = EGYPTIAN_MOBILE,
              message = "must be an Egyptian mobile number, e.g. 01012345678")
          String phoneNumber,
      @NotBlank @Email String email) {}

  /** Deliberately has no password or password hash field. */
  public record CustomerResponse(
      Long id,
      String fullName,
      String phoneNumber,
      String email,
      VerificationLevel verificationLevel,
      AccountStatus status,
      LocalDateTime createdAt) {
    static CustomerResponse from(Customer c) {
      return new CustomerResponse(
          c.getId(),
          c.getFullName(),
          c.getPhoneNumber(),
          c.getEmail(),
          c.getVerificationLevel(),
          c.getStatus(),
          c.getCreatedAt());
    }
  }

  @Operation(
      summary = "Register a new customer",
      description = "Creates an ACTIVE customer with BASIC verification level (FR-1).")
  @ApiResponses({
    @ApiResponse(responseCode = "201", description = "Customer created"),
    @ApiResponse(responseCode = "400", description = "Validation failed"),
    @ApiResponse(responseCode = "409", description = "Phone number or email already registered")
  })
  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  public CustomerResponse register(@Valid @RequestBody RegisterRequest request) {
    return CustomerResponse.from(
        customerService.register(
            request.fullName(), request.phoneNumber(), request.email(), request.password()));
  }

  @Operation(summary = "Get a customer by id")
  @ApiResponses({
    @ApiResponse(responseCode = "200", description = "Customer found"),
    @ApiResponse(responseCode = "404", description = "Customer not found")
  })
  @GetMapping("/{id}")
  public CustomerResponse get(@PathVariable Long id) {
    return CustomerResponse.from(customerService.getById(id));
  }

  @Operation(summary = "Update a customer's name, phone number and email")
  @ApiResponses({
    @ApiResponse(responseCode = "200", description = "Profile updated"),
    @ApiResponse(responseCode = "400", description = "Validation failed"),
    @ApiResponse(responseCode = "404", description = "Customer not found"),
    @ApiResponse(
        responseCode = "409",
        description = "Phone number or email used by another customer")
  })
  @PutMapping("/{id}/profile")
  public CustomerResponse updateProfile(
      @PathVariable Long id, @Valid @RequestBody UpdateProfileRequest request) {
    return CustomerResponse.from(
        customerService.updateProfile(
            id, request.fullName(), request.phoneNumber(), request.email()));
  }

  @Operation(
      summary = "Upgrade a customer from BASIC to VERIFIED (FR-2)",
      description =
          "Raises the daily payment limit. Not allowed if the customer is already VERIFIED or blocked.")
  @ApiResponses({
    @ApiResponse(responseCode = "200", description = "Customer upgraded"),
    @ApiResponse(responseCode = "404", description = "Customer not found"),
    @ApiResponse(responseCode = "409", description = "Already VERIFIED, or customer is blocked")
  })
  @PostMapping("/{id}/verification-upgrade")
  public CustomerResponse upgradeVerification(@PathVariable Long id) {
    return CustomerResponse.from(customerService.upgradeVerification(id));
  }

  // X-Staff-Id is a temporary stand-in for the authenticated staff member (no login yet).
  @Operation(
      summary = "Block a customer (SUPPORT only, FR-21)",
      description = "The reason is stored in the audit log.")
  @ApiResponses({
    @ApiResponse(responseCode = "200", description = "Customer blocked"),
    @ApiResponse(responseCode = "400", description = "Missing reason or X-Staff-Id header"),
    @ApiResponse(
        responseCode = "403",
        description = "Acting staff member is not an active SUPPORT user"),
    @ApiResponse(responseCode = "404", description = "Customer not found"),
    @ApiResponse(responseCode = "409", description = "Customer is already blocked")
  })
  @PostMapping("/{id}/block")
  public CustomerResponse block(
      @PathVariable Long id,
      @Parameter(description = "Id of the acting staff member (temporary until login exists)")
          @RequestHeader("X-Staff-Id")
          Long staffId,
      @Valid @RequestBody AccountActionRequest request) {
    return CustomerResponse.from(customerService.blockCustomer(staffId, id, request.reason()));
  }

  @Operation(
      summary = "Unblock a customer (SUPPORT only, FR-21)",
      description = "The reason is stored in the audit log.")
  @ApiResponses({
    @ApiResponse(responseCode = "200", description = "Customer unblocked"),
    @ApiResponse(responseCode = "400", description = "Missing reason or X-Staff-Id header"),
    @ApiResponse(
        responseCode = "403",
        description = "Acting staff member is not an active SUPPORT user"),
    @ApiResponse(responseCode = "404", description = "Customer not found"),
    @ApiResponse(responseCode = "409", description = "Customer is not blocked")
  })
  @PostMapping("/{id}/unblock")
  public CustomerResponse unblock(
      @PathVariable Long id,
      @Parameter(description = "Id of the acting staff member (temporary until login exists)")
          @RequestHeader("X-Staff-Id")
          Long staffId,
      @Valid @RequestBody AccountActionRequest request) {
    return CustomerResponse.from(customerService.unblockCustomer(staffId, id, request.reason()));
  }
}
