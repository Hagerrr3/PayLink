package com.paylink.paylink.BillerIntegration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.paylink.paylink.BillerCatalog.BillInquiryService;
import com.paylink.paylink.BillerCatalog.Biller;
import com.paylink.paylink.BillerCatalog.Service;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

class BillInquiryServiceTest {

  private final ElectroCoAdapter adapter = mock(ElectroCoAdapter.class);
  private final BillInquiryService inquiryService = new BillInquiryService();

  private Service newService(boolean active) {
    return new Service(
        1L,
        "Electricity",
        new BigDecimal("5"),
        new BigDecimal("10000"),
        List.of("meterNumber"),
        active);
  }

  private Biller newBiller(boolean active, Service service) {
    return new Biller(1L, "ElectroCo", "ELECTRICITY", active, List.of(service), adapter);
  }

  // US-8: a valid reference shows the bill amount
  @Test
  void aValidReferenceReturnsTheBillAmount() {
    Service service = newService(true);
    Biller biller = newBiller(true, service);
    when(adapter.inquire("METER-1")).thenReturn(new BigDecimal("350.00"));

    BigDecimal amount = inquiryService.inquireBill(biller, service, "METER-1");

    assertEquals(0, new BigDecimal("350.00").compareTo(amount));
  }

  // US-6: a disabled biller cannot be used
  @Test
  void aDisabledBillerIsRejected() {
    Service service = newService(true);
    Biller biller = newBiller(false, service);

    assertThrows(
        IllegalStateException.class, () -> inquiryService.inquireBill(biller, service, "METER-1"));
  }

  // US-6: a disabled service cannot be used
  @Test
  void aDisabledServiceIsRejected() {
    Service service = newService(false);
    Biller biller = newBiller(true, service);

    assertThrows(
        IllegalStateException.class, () -> inquiryService.inquireBill(biller, service, "METER-1"));
  }

  // US-8: an empty reference gives a clear error
  @Test
  void anEmptyReferenceGivesAnError() {
    Service service = newService(true);
    Biller biller = newBiller(true, service);

    assertThrows(
        IllegalArgumentException.class, () -> inquiryService.inquireBill(biller, service, "   "));
  }
}
