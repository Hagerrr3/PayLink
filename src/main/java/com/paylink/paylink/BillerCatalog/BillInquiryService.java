package com.paylink.paylink.BillerCatalog;

import com.paylink.paylink.BillerIntegration.BillInquiryProvider;
import com.paylink.paylink.BillerIntegration.BillerAdapter;
import java.math.BigDecimal;

@org.springframework.stereotype.Service
public class BillInquiryService {

  private final BillerCatalogService catalog;

  public BillInquiryService(BillerCatalogService catalog) {
    this.catalog = catalog;
  }

  public BigDecimal inquireBill(Long billerId, Long serviceId, String reference) {
    if (reference == null || reference.isBlank()) {
      throw new IllegalArgumentException("Bill reference is required");
    }

    Service service = catalog.getPayableService(billerId, serviceId);
    Biller biller = service.getBiller();

    BillerAdapter adapter = biller.getAdapter();
    if (!(adapter instanceof BillInquiryProvider inquiryProvider)) {
      throw new UnsupportedOperationException(
          "Biller " + biller.getName() + " does not support live bill inquiry");
    }

    return inquiryProvider.inquire(reference.trim());
  }

  public BigDecimal inquireBill(
      Biller biller, com.paylink.paylink.BillerCatalog.Service service, String reference) {
    if (biller == null || !biller.isActive()) {
      throw new IllegalStateException("Biller is inactive or missing");
    }
    if (service == null || !service.isActive() || service.getBiller() != biller) {
      throw new IllegalStateException("Service is inactive or does not belong to biller");
    }
    if (reference == null || reference.isBlank()) {
      throw new IllegalArgumentException("Bill reference is required");
    }

    BillerAdapter adapter = biller.getAdapter();
    if (!(adapter instanceof BillInquiryProvider inquiryProvider)) {
      throw new UnsupportedOperationException(
          "Biller " + biller.getName() + " does not support live bill inquiry");
    }

    return inquiryProvider.inquire(reference.trim());
  }
}
