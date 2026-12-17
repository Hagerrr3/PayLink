package com.paylink.paylink.AccountsAndWallet.Accounts.web;

import com.paylink.paylink.AccountsAndWallet.Accounts.domain.AccountStatus;
import com.paylink.paylink.AccountsAndWallet.Accounts.domain.Agent;
import com.paylink.paylink.AccountsAndWallet.Accounts.service.AgentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Agents", description = "Agent accounts, created by admins and blocked by support")
@RestController
@RequestMapping("/api/agents")
public class AgentController {

  private final AgentService agentService;

  public AgentController(AgentService agentService) {
    this.agentService = agentService;
  }

  public record CreateAgentRequest(
      @NotBlank String fullName,
      @NotBlank
          @Pattern(
              regexp = CustomerController.EGYPTIAN_MOBILE,
              message = "must be an Egyptian mobile number, e.g. 01012345678")
          String phoneNumber,
      @NotBlank String shopName,
      @NotBlank String shopAddress,
      @NotBlank @Size(min = 8, max = 72) String password) {}

  public record AgentResponse(
      Long id,
      String fullName,
      String phoneNumber,
      String shopName,
      String shopAddress,
      AccountStatus status,
      LocalDateTime createdAt) {
    static AgentResponse from(Agent a) {
      return new AgentResponse(
          a.getId(),
          a.getFullName(),
          a.getPhoneNumber(),
          a.getShopName(),
          a.getShopAddress(),
          a.getStatus(),
          a.getCreatedAt());
    }
  }

  // X-Staff-Id is a temporary stand-in for the authenticated staff member (no login yet).
  @Operation(
      summary = "Create an agent account (ADMIN only)",
      description =
          "Agents do not self-register; an admin creates them. The action is written to the audit log.")
  @ApiResponses({
    @ApiResponse(responseCode = "201", description = "Agent created"),
    @ApiResponse(
        responseCode = "400",
        description = "Validation failed or X-Staff-Id header missing"),
    @ApiResponse(responseCode = "403", description = "Acting staff member is not an active ADMIN"),
    @ApiResponse(responseCode = "409", description = "Phone number already used by another agent")
  })
  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  public AgentResponse create(
      @Parameter(description = "Id of the acting admin (temporary until login exists)")
          @RequestHeader("X-Staff-Id")
          Long staffId,
      @Valid @RequestBody CreateAgentRequest request) {
    return AgentResponse.from(
        agentService.createAgent(
            staffId,
            request.fullName(),
            request.phoneNumber(),
            request.shopName(),
            request.shopAddress(),
            request.password()));
  }

  @Operation(summary = "Get an agent by id")
  @ApiResponses({
    @ApiResponse(responseCode = "200", description = "Agent found"),
    @ApiResponse(responseCode = "404", description = "Agent not found")
  })
  @GetMapping("/{id}")
  public AgentResponse get(@PathVariable Long id) {
    return AgentResponse.from(agentService.getById(id));
  }

  @Operation(
      summary = "Block an agent (SUPPORT only)",
      description = "The reason is stored in the audit log.")
  @ApiResponses({
    @ApiResponse(responseCode = "200", description = "Agent blocked"),
    @ApiResponse(responseCode = "400", description = "Missing reason or X-Staff-Id header"),
    @ApiResponse(
        responseCode = "403",
        description = "Acting staff member is not an active SUPPORT user"),
    @ApiResponse(responseCode = "404", description = "Agent not found"),
    @ApiResponse(responseCode = "409", description = "Agent is already blocked")
  })
  @PostMapping("/{id}/block")
  public AgentResponse block(
      @PathVariable Long id,
      @Parameter(description = "Id of the acting staff member (temporary until login exists)")
          @RequestHeader("X-Staff-Id")
          Long staffId,
      @Valid @RequestBody AccountActionRequest request) {
    return AgentResponse.from(agentService.blockAgent(staffId, id, request.reason()));
  }

  @Operation(
      summary = "Unblock an agent (SUPPORT only)",
      description = "The reason is stored in the audit log.")
  @ApiResponses({
    @ApiResponse(responseCode = "200", description = "Agent unblocked"),
    @ApiResponse(responseCode = "400", description = "Missing reason or X-Staff-Id header"),
    @ApiResponse(
        responseCode = "403",
        description = "Acting staff member is not an active SUPPORT user"),
    @ApiResponse(responseCode = "404", description = "Agent not found"),
    @ApiResponse(responseCode = "409", description = "Agent is not blocked")
  })
  @PostMapping("/{id}/unblock")
  public AgentResponse unblock(
      @PathVariable Long id,
      @Parameter(description = "Id of the acting staff member (temporary until login exists)")
          @RequestHeader("X-Staff-Id")
          Long staffId,
      @Valid @RequestBody AccountActionRequest request) {
    return AgentResponse.from(agentService.unblockAgent(staffId, id, request.reason()));
  }
}
