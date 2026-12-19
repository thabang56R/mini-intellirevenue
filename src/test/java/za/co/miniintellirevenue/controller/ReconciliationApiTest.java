package za.co.miniintellirevenue.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import za.co.miniintellirevenue.service.*;
import za.co.miniintellirevenue.entity.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class ReconciliationApiTest {

    private MockMvc mockMvc;
    private RecomputeService recompute;
    private GlCompletenessService gl;

    @BeforeEach
    void setUp() {
        recompute = mock(RecomputeService.class);
        gl = mock(GlCompletenessService.class);

        PhaseOneController controller = new PhaseOneController(
                mock(PriceService.class),
                mock(PriceValidationService.class),
                mock(PricingEngineService.class),
                recompute,
                gl
        );

        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .build();
    }

    @Test
    void shouldExecuteReconciliationEndpoint() throws Exception {
        when(recompute.run()).thenReturn(Map.of(
                "processed", 10,
                "leaks", 2,
                "undercharges", 1,
                "overcharges", 1,
                "passes", 8,
                "exceptions", 0
        ));

        mockMvc.perform(post("/api/recompute/run"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.processed").value(10))
                .andExpect(jsonPath("$.leaks").value(2))
                .andExpect(jsonPath("$.passes").value(8));

        verify(recompute).run();
    }

    @Test
    void shouldReturnReconciliationResults() throws Exception {
        RecomputeResult result = new RecomputeResult();
        result.id = 1L;
        result.chargeRecordId = 101L;
        result.status = "LEAK";
        result.reason = "UNDERCHARGE";
        result.leakAmount = new BigDecimal("5.00");

        when(recompute.leaks()).thenReturn(List.of(result));

        mockMvc.perform(get("/api/recompute/results"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].status").value("LEAK"))
                .andExpect(jsonPath("$[0].reason").value("UNDERCHARGE"));

        verify(recompute).leaks();
    }

    @Test
    void shouldReturnReconciliationSummary() throws Exception {
        when(recompute.summary()).thenReturn(Map.of(
                "totalLeakCount", 2,
                "totalLeakAmount", new BigDecimal("7.00"),
                "processed", 10
        ));

        mockMvc.perform(get("/api/recompute/summary"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalLeakCount").value(2))
                .andExpect(jsonPath("$.totalLeakAmount").value(7.00));

        verify(recompute).summary();
    }

    @Test
    void shouldReturnGlCompletenessResults() throws Exception {
        when(gl.check()).thenReturn(List.of(
                new GlCompletenessService.GlCheck(
                        "400001",
                        new BigDecimal("40.00"),
                        new BigDecimal("35.00"),
                        new BigDecimal("5.00"),
                        "GAP"
                )
        ));

        mockMvc.perform(get("/api/gl/check"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].glCode").value("400001"))
                .andExpect(jsonPath("$[0].gap").value(5.00))
                .andExpect(jsonPath("$[0].status").value("GAP"));

        verify(gl).check();
    }
}