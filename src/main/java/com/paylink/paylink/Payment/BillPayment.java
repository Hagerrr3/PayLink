package com.paylink.paylink.Payment;

import com.paylink.paylink.AccountsAndWallet.Accounts.domain.Customer;
import com.paylink.paylink.AccountsAndWallet.Wallet.domain.Wallet;
import com.paylink.paylink.BillerCatalog.Service;
import java.math.BigDecimal;

public class BillPayment extends Payment {
  private String billReference;
  private Service service;

  public BillPayment(
      Long id,
      BigDecimal amount,
      BigDecimal fee,
      Customer initiatedBy,
      Wallet wallet,
      String billReference,
      Service service) {
    super(id, amount, fee, initiatedBy, wallet);
    this.billReference = billReference;
    this.service = service;
  }

  public String getBillReference() {
    return billReference;
  }

  public Service getService() {
    return service;
  }
}
