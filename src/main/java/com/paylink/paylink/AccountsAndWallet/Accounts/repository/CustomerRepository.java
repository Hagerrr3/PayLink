package com.paylink.paylink.AccountsAndWallet.Accounts.repository;

import com.paylink.paylink.AccountsAndWallet.Accounts.domain.Customer;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CustomerRepository extends JpaRepository<Customer, Long> {

  boolean existsByPhoneNumber(String phoneNumber);

  boolean existsByEmail(String email);

  boolean existsByPhoneNumberAndIdNot(String phoneNumber, Long id);

  boolean existsByEmailAndIdNot(String email, Long id);

  Optional<Customer> findByPhoneNumber(String phoneNumber);
}
