package com.paylink.paylink.AccountsAndWallet.Accounts.service;

import static com.paylink.paylink.AccountsAndWallet.Accounts.service.InputRules.requireReason;
import static com.paylink.paylink.AccountsAndWallet.Accounts.service.InputRules.requireValidPassword;
import static com.paylink.paylink.AccountsAndWallet.Accounts.service.InputRules.trim;

import com.paylink.paylink.AccountsAndWallet.Accounts.domain.Agent;
import com.paylink.paylink.AccountsAndWallet.Accounts.domain.StaffRole;
import com.paylink.paylink.AccountsAndWallet.Accounts.domain.StaffUser;
import com.paylink.paylink.AccountsAndWallet.Accounts.exception.AccountNotFoundException;
import com.paylink.paylink.AccountsAndWallet.Accounts.exception.DuplicateAccountException;
import com.paylink.paylink.AccountsAndWallet.Accounts.repository.AgentRepository;
import com.paylink.paylink.AccountsAndWallet.Wallet.service.WalletService;
import com.paylink.paylink.AccountsAndWallet.audit.AuditAction;
import com.paylink.paylink.AccountsAndWallet.audit.AuditService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class AgentService {

  private final AgentRepository agentRepository;
  private final PasswordEncoder passwordEncoder;
  private final StaffAccessGuard guard;
  private final AuditService auditService;
  private final WalletService walletService;

  public AgentService(
      AgentRepository agentRepository,
      PasswordEncoder passwordEncoder,
      StaffAccessGuard guard,
      AuditService auditService,
      WalletService walletService) {
    this.agentRepository = agentRepository;
    this.passwordEncoder = passwordEncoder;
    this.guard = guard;
    this.auditService = auditService;
    this.walletService = walletService;
  }

  /**
   * Agents do not self-register (the use case diagram has no agent registration): an ADMIN creates
   * them.
   */
  public Agent createAgent(
      Long adminId,
      String fullName,
      String phoneNumber,
      String shopName,
      String shopAddress,
      String rawPassword) {
    requireValidPassword(rawPassword);
    StaffUser admin = guard.requireRole(adminId, StaffRole.ADMIN);
    String phone = trim(phoneNumber);
    if (agentRepository.existsByPhoneNumber(phone)) {
      throw new DuplicateAccountException("An agent with this phone number already exists");
    }
    Agent agent =
        agentRepository.save(
            new Agent(
                trim(fullName),
                phone,
                trim(shopName),
                trim(shopAddress),
                passwordEncoder.encode(rawPassword)));
    auditService.record(
        admin.getId(), AuditAction.AGENT_CREATED, "Agent", agent.getId(), "Agent account created");
    walletService.createWalletForAgent(agent.getId());
    return agent;
  }

  @Transactional(readOnly = true)
  public Agent getById(Long agentId) {
    return agentRepository
        .findById(agentId)
        .orElseThrow(() -> new AccountNotFoundException("Agent", agentId));
  }

  public Agent blockAgent(Long staffId, Long agentId, String reason) {
    String why = requireReason(reason);
    StaffUser staff = guard.requireRole(staffId, StaffRole.SUPPORT);
    Agent agent = getById(agentId);
    agent.block();
    agentRepository.save(agent);
    auditService.record(staff.getId(), AuditAction.AGENT_BLOCKED, "Agent", agent.getId(), why);
    return agent;
  }

  public Agent unblockAgent(Long staffId, Long agentId, String reason) {
    String why = requireReason(reason);
    StaffUser staff = guard.requireRole(staffId, StaffRole.SUPPORT);
    Agent agent = getById(agentId);
    agent.unblock();
    agentRepository.save(agent);
    auditService.record(staff.getId(), AuditAction.AGENT_UNBLOCKED, "Agent", agent.getId(), why);
    return agent;
  }
}
