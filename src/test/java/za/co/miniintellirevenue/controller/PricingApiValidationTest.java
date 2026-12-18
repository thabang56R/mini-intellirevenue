package za.co.miniintellirevenue.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import za.co.miniintellirevenue.exception.ApiExceptionHandler;
import za.co.miniintellirevenue.service.*;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class PricingApiValidationTest {

    private MockMvc mockMvc;
    private PricingEngineService engine;

    @BeforeEach
    void setUp() {

        engine = mock(PricingEngineService.class);

        PhaseOneController controller = new PhaseOneController(
                mock(PriceService.class),
                mock(PriceValidationService.class),
                engine,
                mock(RecomputeService.class),
                mock(GlCompletenessService.class)
        );

        mockMvc = MockMvcBuilders
                .standaloneSetup(controller)
                .setControllerAdvice(new ApiExceptionHandler())
                .build();
    }

    @Test
    void missingCustomerIdShouldReturn400() throws Exception {

        mockMvc.perform(post("/api/pricing/calculate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "product": "PERSONAL_LOAN",
                                  "amount": 1000,
                                  "transactionDate": "2026-12-18"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath(
                        "$.fields.customerId"
                ).value("Customer ID is required"));

        verifyNoInteractions(engine);
    }

    @Test
    void negativeAmountShouldReturn400() throws Exception {

        mockMvc.perform(post("/api/pricing/calculate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "customerId": "C1001",
                                  "product": "PERSONAL_LOAN",
                                  "amount": -100,
                                  "transactionDate": "2026-12-18"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath(
                        "$.fields.amount"
                ).value("Amount must be nonnegative"));

        verifyNoInteractions(engine);
    }

    @Test
    void missingProductShouldReturn400() throws Exception {

        mockMvc.perform(post("/api/pricing/calculate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "customerId": "C1001",
                                  "amount": 1000,
                                  "transactionDate": "2026-12-18"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath(
                        "$.fields.product"
                ).value("Product is required"));

        verifyNoInteractions(engine);
    }

    @Test
    void negativeActualChargedShouldReturn400() throws Exception {

        mockMvc.perform(post("/api/pricing/calculate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "customerId": "C1001",
                                  "product": "PERSONAL_LOAN",
                                  "amount": 1000,
                                  "transactionDate": "2026-12-18",
                                  "actualCharged": -5
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath(
                        "$.fields.actualCharged"
                ).value("Actual charged must be nonnegative"));

        verifyNoInteractions(engine);
    }
}