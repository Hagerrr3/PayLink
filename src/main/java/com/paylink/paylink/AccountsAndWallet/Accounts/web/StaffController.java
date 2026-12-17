package com.paylink.paylink.AccountsAndWallet.Accounts.web;

import com.paylink.paylink.AccountsAndWallet.Accounts.domain.AccountStatus;
import com.paylink.paylink.AccountsAndWallet.Accounts.domain.StaffRole;
import com.paylink.paylink.AccountsAndWallet.Accounts.domain.StaffUser;
import com.paylink.paylink.AccountsAndWallet.Accounts.service.StaffService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Staff", description = "Admin and support staff accounts")
@RestController
@RequestMapping("/api/staff")
public class StaffController {

  private final StaffService staffService;

  public StaffController(StaffService staffService) {
    this.staffService = staffService;
  }

  public record CreateStaffRequest(
      @NotBlank String fullName,
      @NotBlank @Email String email,
      @NotBlank @Size(min = 8, max = 72) String password,
      @NotNull StaffRole role) {}

  public record StaffResponse(
      Long id, String fullName, String email, StaffRole role, AccountStatus status) {
    static StaffResponse from(StaffUser s) {
      return new StaffResponse(
          s.getId(), s.getFullName(), s.getEmail(), s.getRole(), s.getStatus());
    }
  }

  // X-Staff-Id is a temporary stand-in for the authenticated admin (no login yet).
  @Operation(
      summary = "Create a staff account (ADMIN only)",
      description = "Creates an ADMIN or SUPPORT account. The action is written to the audit log.")
  @ApiResponses({
    @ApiResponse(responseCode = "201", description = "Staff account created"),
    @ApiResponse(
        responseCode = "400",
        description = "Validation failed, unknown role, or X-Staff-Id header missing"),
    @ApiResponse(responseCode = "403", description = "Acting staff member is not an active ADMIN"),
    @ApiResponse(responseCode = "409", description = "Email already used by another staff member")
  })
  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  public StaffResponse create(
      @Parameter(description = "Id of the acting admin (temporary until login exists)")
          @RequestHeader("X-Staff-Id")
          Long adminId,
      @Valid @RequestBody CreateStaffRequest request) {
    return StaffResponse.from(
        staffService.createStaff(
            adminId, request.fullName(), request.email(), request.password(), request.role()));
  }

  @Operation(summary = "Get a staff member by id")
  @ApiResponses({
    @ApiResponse(responseCode = "200", description = "Staff member found"),
    @ApiResponse(responseCode = "404", description = "Staff member not found")
  })
  @GetMapping("/{id}")
  public StaffResponse get(@PathVariable Long id) {
    return StaffResponse.from(staffService.getById(id));
  }
}
