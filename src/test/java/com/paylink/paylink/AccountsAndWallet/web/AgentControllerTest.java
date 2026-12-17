package com.paylink.paylink.AccountsAndWallet.web;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.paylink.paylink.AccountsAndWallet.Accounts.domain.Agent;
import com.paylink.paylink.AccountsAndWallet.Accounts.exception.InsufficientRoleException;
import com.paylink.paylink.AccountsAndWallet.Accounts.service.AgentService;
import com.paylink.paylink.AccountsAndWallet.Accounts.web.AgentController;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(AgentController.class)
class AgentControllerTest {

  @Autowired MockMvc mvc;
  @MockitoBean AgentService service;

  private static final String VALID_AGENT =
      """
            {"fullName":"Omar Samy","phoneNumber":"01112345678","shopName":"Omar Mini Market",
             "shopAddress":"12 Tahrir St, Giza","password":"Secret123"}
            """;

  private Agent agent() {
    Agent a =
        new Agent("Omar Samy", "01112345678", "Omar Mini Market", "12 Tahrir St, Giza", "HASH");
    ReflectionTestUtils.setField(a, "id", 4L);
    return a;
  }

  @Test
  void adminCreatesAgentAndGets201() throws Exception {
    when(service.createAgent(
            eq(1L), anyString(), anyString(), anyString(), anyString(), anyString()))
        .thenReturn(agent());

    mvc.perform(
            post("/api/agents")
                .header("X-Staff-Id", 1)
                .contentType(MediaType.APPLICATION_JSON)
                .content(VALID_AGENT))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.id").value(4))
        .andExpect(jsonPath("$.shopName").value("Omar Mini Market"))
        .andExpect(jsonPath("$.passwordHash").doesNotExist());
  }

  @Test
  void createAgentByNonAdminIs403() throws Exception {
    when(service.createAgent(
            eq(7L), anyString(), anyString(), anyString(), anyString(), anyString()))
        .thenThrow(new InsufficientRoleException("not admin"));

    mvc.perform(
            post("/api/agents")
                .header("X-Staff-Id", 7)
                .contentType(MediaType.APPLICATION_JSON)
                .content(VALID_AGENT))
        .andExpect(status().isForbidden());
  }

  @Test
  void supportBlocksAgent() throws Exception {
    Agent blocked = agent();
    blocked.block();
    when(service.blockAgent(7L, 4L, "Cash discrepancy")).thenReturn(blocked);

    mvc.perform(
            post("/api/agents/4/block")
                .header("X-Staff-Id", 7)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"reason\":\"Cash discrepancy\"}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value("BLOCKED"));
  }
}
