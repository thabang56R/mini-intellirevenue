package za.co.miniintellirevenue.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import za.co.miniintellirevenue.exception.ApiExceptionHandler;
import za.co.miniintellirevenue.repository.CustomerPricingDataRepository;
import za.co.miniintellirevenue.service.MlTrainingService;
import za.co.miniintellirevenue.service.PriceOptimizationService;

import java.math.BigDecimal;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class MlApiValidationTest {

    private MockMvc mvc;
    private PriceOptimizationService optimizer;

    @BeforeEach
    void setUp() {
        CustomerPricingDataRepository data =
                mock(CustomerPricingDataRepository.class);
        MlTrainingService training = mock(MlTrainingService.class);
        optimizer = mock(PriceOptimizationService.class);

        PhaseTwoController controller =
                new PhaseTwoController(data, training, optimizer);

        mvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new ApiExceptionHandler())
                .build();
    }

    @Test
    void elasticityRejectsMissingProduct() throws Exception {
        mvc.perform(post("/api/ml/elasticity")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.product")
                        .value("Product is required"));

        verifyNoInteractions(optimizer);
    }

    @Test
    void optimalPriceRejectsMissingProduct() throws Exception {
        mvc.perform(post("/api/ml/optimal-price")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.product")
                        .value("Product is required"));

        verifyNoInteractions(optimizer);
    }

    @Test
    void whatIfRejectsMissingProduct() throws Exception {
        mvc.perform(post("/api/ml/what-if")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"newPrice\":150}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.product")
                        .value("Product is required"));

        verifyNoInteractions(optimizer);
    }

    @Test
    void whatIfRejectsMissingPrice() throws Exception {
        mvc.perform(post("/api/ml/what-if")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"product\":\"PERSONAL_LOAN\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.newPrice")
                        .value("New price is required"));

        verifyNoInteractions(optimizer);
    }

    @Test
    void whatIfRejectsNegativePrice() throws Exception {
        mvc.perform(post("/api/ml/what-if")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"product\":\"PERSONAL_LOAN\",\"newPrice\":-100}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.newPrice")
                        .value("New price must be nonnegative"));

        verifyNoInteractions(optimizer);
    }

    @Test
    void whatIfAllowsZeroPrice() throws Exception {
        when(optimizer.whatIf(eq(
                za.co.miniintellirevenue.entity.Product.PERSONAL_LOAN),
                eq(BigDecimal.ZERO)))
                .thenReturn(Map.of("accepted", true));

        mvc.perform(post("/api/ml/what-if")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"product\":\"PERSONAL_LOAN\",\"newPrice\":0}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accepted").value(true));

        verify(optimizer).whatIf(
                za.co.miniintellirevenue.entity.Product.PERSONAL_LOAN,
                BigDecimal.ZERO);
    }
}
