package com.paylink.paylink.AccountsAndWallet.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.paylink.paylink.AccountsAndWallet.Accounts.domain.AccountStatus;
import com.paylink.paylink.AccountsAndWallet.Accounts.domain.Agent;
import com.paylink.paylink.AccountsAndWallet.Accounts.exception.InvalidAccountStateException;
import org.junit.jupiter.api.Test;

class AgentTest {

  private Agent newAgent() {
    return new Agent("Omar Samy", "01112345678", "Omar Mini Market", "12 Tahrir St, Giza", "HASH");
  }

  @Test
  void newAgentIsActive() {
    Agent agent = newAgent();

    assertThat(agent.getStatus()).isEqualTo(AccountStatus.ACTIVE);
    assertThat(agent.getShopName()).isEqualTo("Omar Mini Market");
    assertThat(agent.getCreatedAt()).isNotNull();
  }

  @Test
  void constructorRejectsMissingShopDetails() {
    assertThrows(
        IllegalArgumentException.class,
        () -> new Agent("Omar Samy", "01112345678", " ", "12 Tahrir St", "HASH"));
    assertThrows(
        IllegalArgumentException.class,
        () -> new Agent("Omar Samy", "01112345678", "Shop", null, "HASH"));
  }

  @Test
  void blockAndUnblockChangeStatus() {
    Agent agent = newAgent();

    agent.block();
    assertThat(agent.getStatus()).isEqualTo(AccountStatus.BLOCKED);

    agent.unblock();
    assertThat(agent.getStatus()).isEqualTo(AccountStatus.ACTIVE);
  }

  @Test
  void invalidStatusTransitionsAreRejected() {
    Agent agent = newAgent();
    assertThrows(InvalidAccountStateException.class, agent::unblock);

    agent.block();
    assertThrows(InvalidAccountStateException.class, agent::block);
  }
}
