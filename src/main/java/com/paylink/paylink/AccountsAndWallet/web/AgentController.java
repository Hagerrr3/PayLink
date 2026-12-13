package com.paylink.paylink.AccountsAndWallet.web;

import com.paylink.paylink.AccountsAndWallet.domain.AccountStatus;
import com.paylink.paylink.AccountsAndWallet.domain.Agent;
import com.paylink.paylink.AccountsAndWallet.service.AgentService;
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

@RestController
@RequestMapping("/api/agents")
public class AgentController {

    private final AgentService agentService;

    public AgentController(AgentService agentService) {
        this.agentService = agentService;
    }

    public record CreateAgentRequest(
            @NotBlank String fullName,
            @NotBlank @Pattern(regexp = CustomerController.EGYPTIAN_MOBILE, message = "must be an Egyptian mobile number, e.g. 01012345678") String phoneNumber,
            @NotBlank String shopName,
            @NotBlank String shopAddress,
            @NotBlank @Size(min = 8, max = 72) String password) {
    }

    public record AgentResponse(Long id, String fullName, String phoneNumber, String shopName,
                                String shopAddress, AccountStatus status, LocalDateTime createdAt) {
        static AgentResponse from(Agent a) {
            return new AgentResponse(a.getId(), a.getFullName(), a.getPhoneNumber(), a.getShopName(),
                    a.getShopAddress(), a.getStatus(), a.getCreatedAt());
        }
    }

    // X-Staff-Id is a temporary stand-in for the authenticated staff member (no login yet).
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AgentResponse create(@RequestHeader("X-Staff-Id") Long staffId,
                                @Valid @RequestBody CreateAgentRequest request) {
        return AgentResponse.from(agentService.createAgent(staffId, request.fullName(), request.phoneNumber(),
                request.shopName(), request.shopAddress(), request.password()));
    }

    @GetMapping("/{id}")
    public AgentResponse get(@PathVariable Long id) {
        return AgentResponse.from(agentService.getById(id));
    }

    @PostMapping("/{id}/block")
    public AgentResponse block(@PathVariable Long id, @RequestHeader("X-Staff-Id") Long staffId,
                               @Valid @RequestBody AccountActionRequest request) {
        return AgentResponse.from(agentService.blockAgent(staffId, id, request.reason()));
    }

    @PostMapping("/{id}/unblock")
    public AgentResponse unblock(@PathVariable Long id, @RequestHeader("X-Staff-Id") Long staffId,
                                 @Valid @RequestBody AccountActionRequest request) {
        return AgentResponse.from(agentService.unblockAgent(staffId, id, request.reason()));
    }
}
