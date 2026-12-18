package com.paylink.paylink.FraudChecks;

import com.paylink.paylink.AccountsAndWallet.Accounts.domain.Customer;
import com.paylink.paylink.Payment.PaymentRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@org.springframework.stereotype.Component
public class DailyLimitChecker extends FraudChecker {

  private static final BigDecimal MIN_PAYMENT = new BigDecimal("5");
  private static final BigDecimal MAX_PAYMENT = new BigDecimal("10000");
  private static final BigDecimal BASIC_DAILY_LIMIT = new BigDecimal("5000");
  private static final BigDecimal VERIFIED_DAILY_LIMIT = new BigDecimal("30000");

  // D-4: held and in-flight payments count towards the daily limit, rejected and failed do not.
  private static final List<String> COUNTED_STATUSES =
      List.of("COMPLETED", "FUNDS_HELD", "SENT_TO_BILLER", "UNKNOWN");

  private final PaymentRepository paymentRepository;

  public DailyLimitChecker(PaymentRepository paymentRepository) {
    this.paymentRepository = paymentRepository;
  }

  // D-5: the limits apply to the bill amount, without the fee.
  @Override
  protected boolean isAllowed(Customer customer, BigDecimal amount) {
    if (amount.compareTo(MIN_PAYMENT) < 0 || amount.compareTo(MAX_PAYMENT) > 0) {
      return false;
    }
    boolean verified =
        customer.getVerificationLevel() != null
            && "VERIFIED".equals(customer.getVerificationLevel().name());
    BigDecimal limit = verified ? VERIFIED_DAILY_LIMIT : BASIC_DAILY_LIMIT;

    BigDecimal usedToday =
        paymentRepository.sumAmountSince(
            customer.getId(), LocalDate.now().atStartOfDay(), COUNTED_STATUSES);
    return usedToday.add(amount).compareTo(limit) <= 0;
  }
}
