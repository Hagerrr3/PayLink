package com.paylink.paylink.BillerCatalog;

import com.paylink.paylink.BillerIntegration.BillerAdapter;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Billers", description = "Browse and manage billers, and look up a bill before paying")
@RestController
@RequestMapping("/api/billers")
public class BillerController {

  private final BillerCatalogService catalog;
  private final BillInquiryService inquiryService;
  private final List<BillerAdapter> adapters;

  public BillerController(
      BillerCatalogService catalog,
      BillInquiryService inquiryService,
      List<BillerAdapter> adapters) {
    this.catalog = catalog;
    this.inquiryService = inquiryService;
    this.adapters = adapters;
  }

  // ---- responses ----

  public record ServiceResponse(
      Long id,
      String name,
      BigDecimal minAmount,
      BigDecimal maxAmount,
      List<String> requiredFields) {}

  public record BillerResponse(
      Long id, String name, String category, List<ServiceResponse> services) {}

  public record InquiryResponse(BigDecimal amount) {}

  // ---- US-6 requests ----

  public record ServiceRequest(
      Long id,
      String name,
      BigDecimal minAmount,
      BigDecimal maxAmount,
      List<String> requiredFields) {}

  public record BillerRequest(
      Long id,
      String name,
      String category,
      @Schema(description = "Picks the integration: ELECTROCO, AQUACO or TOPUPNET")
          String adapterCode,
      List<ServiceRequest> services,
      @Schema(description = "The admin making the change (written to the audit log)") Long adminId,
      @Schema(description = "Why the change is made (written to the audit log)") String reason) {}

  // ---- US-7: customers browse the billers they can pay (disabled ones are not shown) ----

  @Operation(
      summary = "List the billers a customer can pay, with their services (US-7)",
      description = "Disabled billers and disabled services are not shown.")
  @ApiResponses({@ApiResponse(responseCode = "200", description = "Active billers and services")})
  @GetMapping
  public List<BillerResponse> browse() {
    return catalog.findActive().stream().map(BillerController::toResponse).toList();
  }

  // ---- US-6: admin sees every biller, including disabled ones ----

  @Operation(summary = "List every biller, including disabled ones (US-6, admin)")
  @ApiResponses({@ApiResponse(responseCode = "200", description = "All billers")})
  @GetMapping("/all")
  public List<BillerResponse> all() {
    return catalog.findAll().stream().map(BillerController::toResponse).toList();
  }

  // ---- US-6: add a biller ----

  @Operation(
      summary = "Add a biller with its services, required fields and min and max amounts (US-6)",
      description =
          "A new biller using an existing integration needs no code change (hard case 8).")
  @ApiResponses({
    @ApiResponse(responseCode = "201", description = "Biller added"),
    @ApiResponse(
        responseCode = "400",
        description = "No services, invalid min/max amounts, or unknown adapter code"),
    @ApiResponse(responseCode = "409", description = "Biller id or name already exists")
  })
  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  public BillerResponse add(@RequestBody BillerRequest req) {
    Biller biller = toBiller(req.id(), true, req);
    catalog.add(biller, req.adminId(), req.reason());
    return toResponse(biller);
  }

  // ---- US-6: edit a biller (keeps it enabled or disabled as it was) ----

  @Operation(
      summary = "Edit a biller and its services (US-6)",
      description = "The biller stays enabled or disabled as it was.")
  @ApiResponses({
    @ApiResponse(responseCode = "200", description = "Biller updated"),
    @ApiResponse(responseCode = "400", description = "Invalid services or unknown adapter code"),
    @ApiResponse(responseCode = "404", description = "Biller not found")
  })
  @PutMapping("/{billerId}")
  public BillerResponse update(@PathVariable Long billerId, @RequestBody BillerRequest req) {
    boolean active = catalog.findById(billerId).isActive();
    Biller biller = toBiller(billerId, active, req);
    catalog.update(biller, req.adminId(), req.reason());
    return toResponse(biller);
  }

  // ---- US-6: disable a biller or one of its services ----

  @Operation(
      summary = "Disable a biller (US-6)",
      description = "A disabled biller cannot be paid: new payments are rejected with a reason.")
  @ApiResponses({
    @ApiResponse(responseCode = "204", description = "Biller disabled"),
    @ApiResponse(responseCode = "404", description = "Biller not found")
  })
  @PostMapping("/{billerId}/disable")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void disable(
      @PathVariable Long billerId, @RequestParam Long adminId, @RequestParam String reason) {
    catalog.disable(billerId, adminId, reason);
  }

  @Operation(
      summary = "Disable one service of a biller (US-6)",
      description = "The other services of the same biller stay payable.")
  @ApiResponses({
    @ApiResponse(responseCode = "204", description = "Service disabled"),
    @ApiResponse(responseCode = "404", description = "Biller or service not found")
  })
  @PostMapping("/{billerId}/services/{serviceId}/disable")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void disableService(
      @PathVariable Long billerId,
      @PathVariable Long serviceId,
      @RequestParam Long adminId,
      @RequestParam String reason) {
    catalog.disableService(billerId, serviceId, adminId, reason);
  }

  // ---- US-8: show the bill amount before paying ----

  @Operation(summary = "Show the amount of a bill from its reference, before paying (US-8)")
  @ApiResponses({
    @ApiResponse(responseCode = "200", description = "Bill amount"),
    @ApiResponse(
        responseCode = "400",
        description =
            "Reference missing, or the biller has no live inquiry (for example TopUpNet)"),
    @ApiResponse(responseCode = "404", description = "Biller or service not found"),
    @ApiResponse(responseCode = "409", description = "Biller or service is disabled")
  })
  @GetMapping("/{billerId}/services/{serviceId}/inquiry")
  public InquiryResponse inquire(
      @PathVariable Long billerId, @PathVariable Long serviceId, @RequestParam String reference) {
    return new InquiryResponse(inquiryService.inquireBill(billerId, serviceId, reference));
  }

  // ---- helpers ----

  private Biller toBiller(Long id, boolean active, BillerRequest req) {
    BillerAdapter adapter =
        adapters.stream()
            .filter(a -> a.getBillerCode().equalsIgnoreCase(req.adapterCode()))
            .findFirst()
            .orElseThrow(
                () -> new IllegalArgumentException("No adapter for code " + req.adapterCode()));
    List<Service> services =
        req.services() == null
            ? List.of()
            : req.services().stream()
                .map(
                    s ->
                        new Service(
                            s.id(),
                            s.name(),
                            s.minAmount(),
                            s.maxAmount(),
                            s.requiredFields(),
                            true))
                .toList();
    return new Biller(id, req.name(), req.category(), active, services, adapter);
  }

  private static BillerResponse toResponse(Biller biller) {
    List<ServiceResponse> services =
        biller.getServices().stream()
            .filter(Service::isActive)
            .map(
                s ->
                    new ServiceResponse(
                        s.getId(),
                        s.getName(),
                        s.getMinAmount(),
                        s.getMaxAmount(),
                        s.getRequiredFields()))
            .toList();
    return new BillerResponse(biller.getId(), biller.getName(), biller.getCategory(), services);
  }

  // ---- errors ----

  @ExceptionHandler(NoSuchElementException.class)
  @ResponseStatus(HttpStatus.NOT_FOUND)
  public Map<String, String> notFound(NoSuchElementException e) {
    return Map.of("error", e.getMessage());
  }

  @ExceptionHandler(IllegalStateException.class)
  @ResponseStatus(HttpStatus.CONFLICT)
  public Map<String, String> disabled(IllegalStateException e) {
    return Map.of("error", e.getMessage());
  }

  @ExceptionHandler(IllegalArgumentException.class)
  @ResponseStatus(HttpStatus.BAD_REQUEST)
  public Map<String, String> badRequest(IllegalArgumentException e) {
    return Map.of("error", e.getMessage());
  }

  // a biller that has no live inquiry (for example TopUpNet)
  @ExceptionHandler(UnsupportedOperationException.class)
  @ResponseStatus(HttpStatus.BAD_REQUEST)
  public Map<String, String> unsupported(UnsupportedOperationException e) {
    return Map.of("error", e.getMessage());
  }
}
