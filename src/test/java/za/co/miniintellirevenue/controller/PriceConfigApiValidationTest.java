package za.co.miniintellirevenue.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import za.co.miniintellirevenue.entity.PriceConfig;
import za.co.miniintellirevenue.exception.ApiExceptionHandler;
import za.co.miniintellirevenue.service.*;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class PriceConfigApiValidationTest {

    private MockMvc mockMvc;
    private PriceService prices;

    @BeforeEach
    void setUp() {
        prices = mock(PriceService.class);

        PhaseOneController controller = new PhaseOneController(
                prices,
                mock(PriceValidationService.class),
                mock(PricingEngineService.class),
                mock(RecomputeService.class),
                mock(GlCompletenessService.class)
        );

        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new ApiExceptionHandler())
                .build();
    }

    private String validJson() {
        return """
                {
                  "product": "PERSONAL_LOAN",
                  "rate": 0.10,
                  "fee": 10,
                  "minFee": 5,
                  "maxFee": 20,
                  "regulatorCap": 15,
                  "effectiveDate": "2026-12-19",
                  "expiryDate": "2027-01-19",
                  "glCode": "400001"
                }
                """;
    }

    private String without(String field) {
        try {
            com.fasterxml.jackson.databind.ObjectMapper mapper =
                    new com.fasterxml.jackson.databind.ObjectMapper();

            com.fasterxml.jackson.databind.node.ObjectNode json =
                    (com.fasterxml.jackson.databind.node.ObjectNode)
                            mapper.readTree(validJson());

            json.remove(field);

            return mapper.writeValueAsString(json);
        } catch (com.fasterxml.jackson.core.JsonProcessingException e) {
            throw new IllegalStateException("Failed to prepare test JSON", e);
        }
    }

    @Test
    void missingProductShouldReturn400() throws Exception {
        mockMvc.perform(post("/api/prices")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(without("product")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.product").value("Product is required"));

        verifyNoInteractions(prices);
    }

    @Test
    void missingRateShouldReturn400() throws Exception {
        mockMvc.perform(post("/api/prices")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(without("rate")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.rate").value("Rate is required"));

        verifyNoInteractions(prices);
    }

    @Test
    void missingGlCodeShouldReturn400() throws Exception {
        mockMvc.perform(post("/api/prices")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(without("glCode")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.glCode").value("GL code is required"));

        verifyNoInteractions(prices);
    }

    @Test
    void missingEffectiveDateOnRevisionShouldReturn400() throws Exception {
        mockMvc.perform(put("/api/prices/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(without("effectiveDate")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.effectiveDate").value("Effective date is required"));

        verifyNoInteractions(prices);
    }

    @Test
    void missingRegulatoryCapOnRevisionShouldReturn400() throws Exception {
        mockMvc.perform(put("/api/prices/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(without("regulatorCap")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.regulatorCap").value("Regulatory cap is required"));

        verifyNoInteractions(prices);
    }

    @Test
    void validCreateShouldReachService() throws Exception {
        PriceConfig saved = new PriceConfig();
        saved.id = 1L;

        when(prices.create(any(PriceConfig.class))).thenReturn(saved);

        mockMvc.perform(post("/api/prices")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validJson()))
                .andExpect(status().isOk());

        verify(prices).create(any(PriceConfig.class));
    }
}