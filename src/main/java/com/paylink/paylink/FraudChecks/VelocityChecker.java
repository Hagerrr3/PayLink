package com.paylink.paylink.FraudChecks;

import com.paylink.paylink.AccountsAndWallet.Accounts.domain.Customer;
import com.paylink.paylink.AccountsAndWallet.Accounts.repository.CustomerRepository;
import com.paylink.paylink.Payment.PaymentRepository;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@org.springframework.stereotype.Component
public class VelocityChecker extends FraudChecker {

  private static final int MAX_PAYMENTS = 5;
  private static final long WINDOW_SECONDS = 60;
  private static final long BLOCK_MINUTES = 10;

  private final PaymentRepository paymentRepository;
  private final CustomerRepository customerRepository;

  public VelocityChecker(
      PaymentRepository paymentRepository, CustomerRepository customerRepository) {
    this.paymentRepository = paymentRepository;
    this.customerRepository = customerRepository;
  }

  // More than 5 payments in 60 seconds: reject this one and block the account for 10 minutes.
  @Override
  protected boolean isAllowed(Customer customer, BigDecimal amount) {
    LocalDateTime now = LocalDateTime.now();
    long recent =
        paymentRepository.countByCustomerIdAndCreatedAtAfter(
            customer.getId(), now.minusSeconds(WINDOW_SECONDS));
    if (recent <= MAX_PAYMENTS) {
      return true;
    }
    customer.blockUntil(now.plusMinutes(BLOCK_MINUTES));
    customerRepository.save(customer);
    return false;
  }
}
