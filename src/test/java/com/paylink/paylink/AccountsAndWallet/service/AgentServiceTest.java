package com.paylink.paylink.AccountsAndWallet.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.paylink.paylink.AccountsAndWallet.Accounts.audit.AuditAction;
import com.paylink.paylink.AccountsAndWallet.Accounts.audit.AuditService;
import com.paylink.paylink.AccountsAndWallet.Accounts.domain.AccountStatus;
import com.paylink.paylink.AccountsAndWallet.Accounts.domain.Agent;
import com.paylink.paylink.AccountsAndWallet.Accounts.domain.StaffRole;
import com.paylink.paylink.AccountsAndWallet.Accounts.domain.StaffUser;
import com.paylink.paylink.AccountsAndWallet.Accounts.exception.AccountNotFoundException;
import com.paylink.paylink.AccountsAndWallet.Accounts.exception.DuplicateAccountException;
import com.paylink.paylink.AccountsAndWallet.Accounts.exception.InsufficientRoleException;
import com.paylink.paylink.AccountsAndWallet.Accounts.repository.AgentRepository;
import java.util.Optional;

import com.paylink.paylink.AccountsAndWallet.Accounts.service.AgentService;
import com.paylink.paylink.AccountsAndWallet.Accounts.service.StaffAccessGuard;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class AgentServiceTest {

  @Mock AgentRepository agentRepository;
  @Mock PasswordEncoder passwordEncoder;
  @Mock
  StaffAccessGuard guard;
  @Mock AuditService auditService;
  @InjectMocks
  AgentService service;

  private StaffUser staff(Long id, StaffRole role) {
    StaffUser staff = new StaffUser("Staff " + id, "staff" + id + "@paylink.eg", "HASH", role);
    ReflectionTestUtils.setField(staff, "id", id);
    when(guard.requireRole(id, role)).thenReturn(staff);
    return staff;
  }

  private Agent existingAgent() {
    Agent agent = new Agent("Omar Samy", "01112345678", "Omar Mini Market", "12 Tahrir St", "HASH");
    ReflectionTestUtils.setField(agent, "id", 4L);
    when(agentRepository.findById(4L)).thenReturn(Optional.of(agent));
    return agent;
  }

  @Test
  void adminCreatesActiveAgentAndTheActionIsAudited() {
    staff(1L, StaffRole.ADMIN);
    when(passwordEncoder.encode("Secret123")).thenReturn("ENCODED");
    when(agentRepository.save(any(Agent.class)))
        .thenAnswer(
            inv -> {
              Agent a = inv.getArgument(0);
              ReflectionTestUtils.setField(a, "id", 4L);
              return a;
            });

    Agent agent =
        service.createAgent(
            1L, "Omar Samy", "01112345678", "Omar Mini Market", "12 Tahrir St", "Secret123");

    assertThat(agent.getStatus()).isEqualTo(AccountStatus.ACTIVE);
    assertThat(agent.getPasswordHash()).isEqualTo("ENCODED");
    verify(auditService)
        .record(1L, AuditAction.AGENT_CREATED, "Agent", 4L, "Agent account created");
  }

  @Test
  void nonAdminCannotCreateAgent() {
    when(guard.requireRole(2L, StaffRole.ADMIN))
        .thenThrow(new InsufficientRoleException("not admin"));

    assertThrows(
        InsufficientRoleException.class,
        () -> service.createAgent(2L, "Omar Samy", "01112345678", "Shop", "Address", "Secret123"));
    verify(agentRepository, never()).save(any());
    verifyNoInteractions(auditService);
  }

  @Test
  void createAgentRejectsDuplicatePhone() {
    staff(1L, StaffRole.ADMIN);
    when(agentRepository.existsByPhoneNumber("01112345678")).thenReturn(true);

    assertThrows(
        DuplicateAccountException.class,
        () -> service.createAgent(1L, "Omar Samy", "01112345678", "Shop", "Address", "Secret123"));
    verify(agentRepository, never()).save(any());
  }

  @Test
  void getByIdThrowsWhenMissing() {
    when(agentRepository.findById(9L)).thenReturn(Optional.empty());

    assertThrows(AccountNotFoundException.class, () -> service.getById(9L));
  }

  @Test
  void supportBlocksAndUnblocksAgentWithAudit() {
    staff(7L, StaffRole.SUPPORT);
    Agent agent = existingAgent();

    service.blockAgent(7L, 4L, "Cash discrepancy");
    assertThat(agent.getStatus()).isEqualTo(AccountStatus.BLOCKED);
    verify(auditService).record(7L, AuditAction.AGENT_BLOCKED, "Agent", 4L, "Cash discrepancy");

    service.unblockAgent(7L, 4L, "Resolved");
    assertThat(agent.getStatus()).isEqualTo(AccountStatus.ACTIVE);
    verify(auditService).record(7L, AuditAction.AGENT_UNBLOCKED, "Agent", 4L, "Resolved");
  }

  @Test
  void adminCannotBlockAgentBecauseBlockingIsASupportAction() {
    when(guard.requireRole(1L, StaffRole.SUPPORT))
        .thenThrow(new InsufficientRoleException("not support"));

    assertThrows(InsufficientRoleException.class, () -> service.blockAgent(1L, 4L, "reason"));
    verifyNoInteractions(auditService);
  }
}
