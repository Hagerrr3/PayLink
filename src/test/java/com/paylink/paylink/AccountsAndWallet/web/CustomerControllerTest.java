package com.paylink.paylink.AccountsAndWallet.web;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.paylink.paylink.AccountsAndWallet.Accounts.domain.Customer;
import com.paylink.paylink.AccountsAndWallet.Accounts.exception.AccountNotFoundException;
import com.paylink.paylink.AccountsAndWallet.Accounts.exception.DuplicateAccountException;
import com.paylink.paylink.AccountsAndWallet.Accounts.exception.InsufficientRoleException;
import com.paylink.paylink.AccountsAndWallet.Accounts.service.CustomerService;
import com.paylink.paylink.AccountsAndWallet.Accounts.web.CustomerController;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(CustomerController.class)
class CustomerControllerTest {

  @Autowired MockMvc mvc;
  @MockitoBean CustomerService service;

  private Customer customer() {
    Customer c = new Customer("Sara Ali", "01012345678", "sara@example.com", "SECRET_HASH");
    ReflectionTestUtils.setField(c, "id", 1L);
    return c;
  }

  private static final String VALID_REGISTRATION =
      """
            {"fullName":"Sara Ali","phoneNumber":"01012345678","email":"sara@example.com","password":"Secret123"}
            """;

  @Test
  void registerReturns201WithBasicLevelAndNeverExposesThePassword() throws Exception {
    when(service.register(anyString(), anyString(), anyString(), anyString()))
        .thenReturn(customer());

    mvc.perform(
            post("/api/customers")
                .contentType(MediaType.APPLICATION_JSON)
                .content(VALID_REGISTRATION))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.id").value(1))
        .andExpect(jsonPath("$.verificationLevel").value("BASIC"))
        .andExpect(jsonPath("$.status").value("ACTIVE"))
        .andExpect(jsonPath("$.password").doesNotExist())
        .andExpect(jsonPath("$.passwordHash").doesNotExist());
  }

  @Test
  void registerRejectsInvalidPhoneWith400() throws Exception {
    String body =
        """
                {"fullName":"Sara Ali","phoneNumber":"12345","email":"sara@example.com","password":"Secret123"}
                """;

    mvc.perform(post("/api/customers").contentType(MediaType.APPLICATION_JSON).content(body))
        .andExpect(status().isBadRequest());
    verify(service, never()).register(anyString(), anyString(), anyString(), anyString());
  }

  @Test
  void registerReturns409WhenCustomerAlreadyExists() throws Exception {
    when(service.register(anyString(), anyString(), anyString(), anyString()))
        .thenThrow(
            new DuplicateAccountException("A customer with this phone number already exists"));

    mvc.perform(
            post("/api/customers")
                .contentType(MediaType.APPLICATION_JSON)
                .content(VALID_REGISTRATION))
        .andExpect(status().isConflict());
  }

  @Test
  void getReturns404WhenUnknown() throws Exception {
    when(service.getById(9L)).thenThrow(new AccountNotFoundException("Customer", 9L));

    mvc.perform(get("/api/customers/9")).andExpect(status().isNotFound());
  }

  @Test
  void verificationUpgradeReturnsTheCustomer() throws Exception {
    Customer upgraded = customer();
    upgraded.upgradeToVerified();
    when(service.upgradeVerification(1L)).thenReturn(upgraded);

    mvc.perform(post("/api/customers/1/verification-upgrade"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.verificationLevel").value("VERIFIED"));
  }

  @Test
  void blockCallsServiceWithStaffIdFromHeader() throws Exception {
    Customer blocked = customer();
    blocked.block();
    when(service.blockCustomer(eq(7L), eq(1L), eq("Suspected fraud"))).thenReturn(blocked);

    mvc.perform(
            post("/api/customers/1/block")
                .header("X-Staff-Id", 7)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"reason\":\"Suspected fraud\"}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value("BLOCKED"));
  }

  @Test
  void blockWithoutStaffHeaderIs400() throws Exception {
    mvc.perform(
            post("/api/customers/1/block")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"reason\":\"x\"}"))
        .andExpect(status().isBadRequest());
  }

  @Test
  void blockWithoutReasonIs400() throws Exception {
    mvc.perform(
            post("/api/customers/1/block")
                .header("X-Staff-Id", 7)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"reason\":\"\"}"))
        .andExpect(status().isBadRequest());
  }

  @Test
  void blockByNonSupportStaffIs403() throws Exception {
    when(service.blockCustomer(eq(3L), eq(1L), anyString()))
        .thenThrow(new InsufficientRoleException("not support"));

    mvc.perform(
            post("/api/customers/1/block")
                .header("X-Staff-Id", 3)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"reason\":\"x\"}"))
        .andExpect(status().isForbidden());
  }
}
