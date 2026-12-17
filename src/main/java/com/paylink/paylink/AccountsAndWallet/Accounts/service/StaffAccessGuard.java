package com.paylink.paylink.AccountsAndWallet.Accounts.service;

import com.paylink.paylink.AccountsAndWallet.Accounts.domain.StaffRole;
import com.paylink.paylink.AccountsAndWallet.Accounts.domain.StaffUser;
import com.paylink.paylink.AccountsAndWallet.Accounts.exception.InsufficientRoleException;
import com.paylink.paylink.AccountsAndWallet.Accounts.repository.StaffUserRepository;
import org.springframework.stereotype.Component;

/**
 * Checks that the acting staff member exists, is active and has the required role. Placeholder
 * authorisation until real authentication (login/JWT) is added in a later slice.
 */
@Component
public class StaffAccessGuard {

  private final StaffUserRepository staffRepository;

  public StaffAccessGuard(StaffUserRepository staffRepository) {
    this.staffRepository = staffRepository;
  }

  public StaffUser requireRole(Long staffId, StaffRole requiredRole) {
    StaffUser staff =
        staffRepository
            .findById(staffId)
            .orElseThrow(() -> new InsufficientRoleException("Unknown staff member"));
    if (!staff.isActive()) {
      throw new InsufficientRoleException("Staff account is not active");
    }
    if (!staff.hasRole(requiredRole)) {
      throw new InsufficientRoleException("This action requires the " + requiredRole + " role");
    }
    return staff;
  }
}
