package za.co.miniintellirevenue.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import za.co.miniintellirevenue.entity.Product;
import za.co.miniintellirevenue.exception.ApiExceptionHandler;
import za.co.miniintellirevenue.service.RevenueAssuranceExceptionService;
import za.co.miniintellirevenue.service.RevenueAssuranceReportService;

import java.util.List;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class RevenueAssuranceApiValidationTest {

    private MockMvc mockMvc;
    private RevenueAssuranceExceptionService exceptions;

    @BeforeEach
    void setUp() {
        exceptions = mock(RevenueAssuranceExceptionService.class);

        RevenueAssuranceReportController controller =
                new RevenueAssuranceReportController(
                        mock(RevenueAssuranceReportService.class),
                        exceptions,
                    mock(za.co.miniintellirevenue.service.RevenueAssuranceAnalyticsService.class),
                    mock(za.co.miniintellirevenue.service.RevenueAssuranceHistoryAnalyticsService.class), mock(za.co.miniintellirevenue.service.RevenueAssuranceKpiService.class)
                );

        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new ApiExceptionHandler())
                .build();
    }

    private RevenueAssuranceExceptionService.ExceptionReport emptyReport() {
        return new RevenueAssuranceExceptionService.ExceptionReport(
                0L,
                List.of()
        );
    }

    @Test
    void shouldAcceptRequestWithoutFilters() throws Exception {
        when(exceptions.findExceptions(null, null))
                .thenReturn(emptyReport());

        mockMvc.perform(get("/api/ra/reports/exceptions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalExceptions").value(0))
                .andExpect(jsonPath("$.exceptions").isArray());

        verify(exceptions).findExceptions(null, null);
    }

    @Test
    void shouldAcceptMissingActualStatus() throws Exception {
        when(exceptions.findExceptions("MISSING_ACTUAL", null))
                .thenReturn(emptyReport());

        mockMvc.perform(get("/api/ra/reports/exceptions")
                .param("status", "MISSING_ACTUAL"))
                .andExpect(status().isOk());

        verify(exceptions).findExceptions("MISSING_ACTUAL", null);
    }

    @Test
    void shouldAcceptNoValidPriceStatus() throws Exception {
        when(exceptions.findExceptions("NO_VALID_PRICE", null))
                .thenReturn(emptyReport());

        mockMvc.perform(get("/api/ra/reports/exceptions")
                .param("status", "NO_VALID_PRICE"))
                .andExpect(status().isOk());

        verify(exceptions).findExceptions("NO_VALID_PRICE", null);
    }

    @Test
    void shouldAcceptCombinedFilters() throws Exception {
        when(exceptions.findExceptions(
                "NO_VALID_PRICE",
                Product.SAVINGS))
                .thenReturn(emptyReport());

        mockMvc.perform(get("/api/ra/reports/exceptions")
                .param("status", "NO_VALID_PRICE")
                .param("product", "SAVINGS"))
                .andExpect(status().isOk());

        verify(exceptions).findExceptions(
                "NO_VALID_PRICE",
                Product.SAVINGS);
    }

    @Test
    void shouldRejectUnsupportedStatus() throws Exception {
        when(exceptions.findExceptions("PASS", null))
                .thenThrow(new IllegalArgumentException(
                        "Unsupported exception status: PASS"
                ));

        mockMvc.perform(get("/api/ra/reports/exceptions")
                .param("status", "PASS"))
                .andExpect(status().isBadRequest());

        verify(exceptions).findExceptions("PASS", null);
    }

    @Test
    void shouldRejectInvalidProduct() throws Exception {
        mockMvc.perform(get("/api/ra/reports/exceptions")
                .param("product", "INVALID_PRODUCT"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(exceptions);
    }
}