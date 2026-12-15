package com.paylink.paylink;

import com.paylink.paylink.BillerIntegration.PaymentSubmissionProvider;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
class PaylinkApplicationTests {
  @MockitoBean private PaymentSubmissionProvider paymentSubmissionProvider;

  @Test
  void contextLoads() {}
}
