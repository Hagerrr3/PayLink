package com.paylink.paylink.AccountsAndWallet.web;

import com.paylink.paylink.AccountsAndWallet.domain.AccountStatus;
import com.paylink.paylink.AccountsAndWallet.domain.StaffRole;
import com.paylink.paylink.AccountsAndWallet.domain.StaffUser;
import com.paylink.paylink.AccountsAndWallet.service.StaffService;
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
            @NotNull StaffRole role) {
    }

    public record StaffResponse(Long id, String fullName, String email, StaffRole role, AccountStatus status) {
        static StaffResponse from(StaffUser s) {
            return new StaffResponse(s.getId(), s.getFullName(), s.getEmail(), s.getRole(), s.getStatus());
        }
    }

    // X-Staff-Id is a temporary stand-in for the authenticated admin (no login yet).
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public StaffResponse create(@RequestHeader("X-Staff-Id") Long adminId,
                                @Valid @RequestBody CreateStaffRequest request) {
        return StaffResponse.from(staffService.createStaff(
                adminId, request.fullName(), request.email(), request.password(), request.role()));
    }

    @GetMapping("/{id}")
    public StaffResponse get(@PathVariable Long id) {
        return StaffResponse.from(staffService.getById(id));
    }
}
