package za.co.miniintellirevenue.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import za.co.miniintellirevenue.entity.InvestigationCase;
import za.co.miniintellirevenue.exception.ApiExceptionHandler;
import za.co.miniintellirevenue.service.InvestigationService;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class InvestigationApiValidationTest {

    private MockMvc mockMvc;
    private InvestigationService service;

    @BeforeEach
    void setUp() {
        service = mock(InvestigationService.class);

        InvestigationController controller =
                new InvestigationController(service);

        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new ApiExceptionHandler())
                .build();
    }

    @Test
    void shouldRejectCreateWithoutChargeRecordId() throws Exception {
        mockMvc.perform(post("/api/investigations")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"performedBy":"tester"}
                    """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.chargeRecordId")
                        .value("Charge record ID is required"));

        verifyNoInteractions(service);
    }

    @Test
    void shouldRejectCreateWithoutPerformedBy() throws Exception {
        mockMvc.perform(post("/api/investigations")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"chargeRecordId":3}
                    """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.performedBy")
                        .value("Performed by is required"));

        verifyNoInteractions(service);
    }

    @Test
    void shouldRejectCreateWithBlankPerformedBy() throws Exception {
        mockMvc.perform(post("/api/investigations")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"chargeRecordId":3,"performedBy":"   "}
                    """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.performedBy")
                        .value("Performed by is required"));

        verifyNoInteractions(service);
    }

    @Test
    void shouldRejectUpdateWithoutPerformedBy() throws Exception {
        mockMvc.perform(patch("/api/investigations/1")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"status":"IN_PROGRESS"}
                    """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.performedBy")
                        .value("Performed by is required"));

        verifyNoInteractions(service);
    }

    @Test
    void shouldAcceptValidCreateRequest() throws Exception {
        InvestigationCase investigation = new InvestigationCase();
        investigation.id = 1L;
        investigation.chargeRecordId = 3L;

        when(service.create(3L, "tester"))
                .thenReturn(investigation);

        mockMvc.perform(post("/api/investigations")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"chargeRecordId":3,"performedBy":"tester"}
                    """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.chargeRecordId").value(3));

        verify(service).create(3L, "tester");
    }

    @Test
    void shouldAcceptValidUpdateRequest() throws Exception {
        InvestigationCase investigation = new InvestigationCase();
        investigation.id = 1L;
        investigation.status = "IN_PROGRESS";

        when(service.update(
                eq(1L),
                eq("IN_PROGRESS"),
                isNull(),
                isNull(),
                isNull(),
                eq("tester")))
                .thenReturn(investigation);

        mockMvc.perform(patch("/api/investigations/1")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "status":"IN_PROGRESS",
                      "performedBy":"tester"
                    }
                    """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"));

        verify(service).update(
                1L,
                "IN_PROGRESS",
                null,
                null,
                null,
                "tester");
    }
}