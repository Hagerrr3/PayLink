package com.paylink.paylink.AccountsAndWallet.config;

import com.paylink.paylink.AccountsAndWallet.service.StaffService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/** Creates the first admin at start-up from configuration, only if no admin exists yet. */
@Component
public class InitialAdminSeeder implements ApplicationRunner {

    private final StaffService staffService;
    private final String fullName;
    private final String email;
    private final String password;

    public InitialAdminSeeder(StaffService staffService,
                              @Value("${paylink.accounts.initial-admin.full-name:}") String fullName,
                              @Value("${paylink.accounts.initial-admin.email:}") String email,
                              @Value("${paylink.accounts.initial-admin.password:}") String password) {
        this.staffService = staffService;
        this.fullName = fullName;
        this.email = email;
        this.password = password;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (fullName.isBlank() || email.isBlank() || password.isBlank()) {
            return;
        }
        staffService.ensureInitialAdmin(fullName, email, password);
    }
}
