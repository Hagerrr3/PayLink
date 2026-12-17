package com.paylink.paylink.AccountsAndWallet.web;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.paylink.paylink.AccountsAndWallet.Accounts.domain.StaffRole;
import com.paylink.paylink.AccountsAndWallet.Accounts.domain.StaffUser;
import com.paylink.paylink.AccountsAndWallet.Accounts.exception.InsufficientRoleException;
import com.paylink.paylink.AccountsAndWallet.Accounts.service.StaffService;
import com.paylink.paylink.AccountsAndWallet.Accounts.web.StaffController;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(StaffController.class)
class StaffControllerTest {

  @Autowired MockMvc mvc;
  @MockitoBean StaffService service;

  private static final String VALID_STAFF =
      """
            {"fullName":"Hany Support","email":"hany@paylink.eg","password":"Secret123","role":"SUPPORT"}
            """;

  @Test
  void adminCreatesSupportEmployee() throws Exception {
    StaffUser created = new StaffUser("Hany Support", "hany@paylink.eg", "HASH", StaffRole.SUPPORT);
    ReflectionTestUtils.setField(created, "id", 8L);
    when(service.createStaff(eq(1L), anyString(), anyString(), anyString(), eq(StaffRole.SUPPORT)))
        .thenReturn(created);

    mvc.perform(
            post("/api/staff")
                .header("X-Staff-Id", 1)
                .contentType(MediaType.APPLICATION_JSON)
                .content(VALID_STAFF))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.role").value("SUPPORT"))
        .andExpect(jsonPath("$.passwordHash").doesNotExist());
  }

  @Test
  void createStaffByNonAdminIs403() throws Exception {
    when(service.createStaff(eq(7L), anyString(), anyString(), anyString(), eq(StaffRole.SUPPORT)))
        .thenThrow(new InsufficientRoleException("not admin"));

    mvc.perform(
            post("/api/staff")
                .header("X-Staff-Id", 7)
                .contentType(MediaType.APPLICATION_JSON)
                .content(VALID_STAFF))
        .andExpect(status().isForbidden());
  }

  @Test
  void unknownRoleIs400() throws Exception {
    String body =
        """
                {"fullName":"Hany","email":"hany@paylink.eg","password":"Secret123","role":"BOSS"}
                """;

    mvc.perform(
            post("/api/staff")
                .header("X-Staff-Id", 1)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
        .andExpect(status().isBadRequest());
  }
}
