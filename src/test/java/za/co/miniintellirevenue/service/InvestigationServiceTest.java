
package za.co.miniintellirevenue.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import za.co.miniintellirevenue.entity.InvestigationAudit;
import za.co.miniintellirevenue.entity.InvestigationCase;
import za.co.miniintellirevenue.entity.RecomputeResult;

import za.co.miniintellirevenue.repository.InvestigationAuditRepository;
import za.co.miniintellirevenue.repository.InvestigationRepository;
import za.co.miniintellirevenue.repository.RecomputeResultRepository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class InvestigationServiceTest {

    @Mock
    private InvestigationRepository cases;

    @Mock
    private InvestigationAuditRepository audits;

    @Mock
    private RecomputeResultRepository results;

    @InjectMocks
    private InvestigationService service;

    private InvestigationCase investigation;

    @BeforeEach
    void setUp() {
        investigation = new InvestigationCase();
        investigation.id = 1L;
        investigation.chargeRecordId = 3L;
        investigation.status = "OPEN";
        investigation.classification = "UNDERCHARGE";
    }

    // TC-INV-001
    @Test
    void shouldRejectDuplicateInvestigation() {

        when(cases.findByChargeRecordId(3L))
                .thenReturn(Optional.of(investigation));

        ResponseStatusException exception =
                assertThrows(
                        ResponseStatusException.class,
                        () -> service.create(3L, "tester")
                );

        assertEquals(
                HttpStatus.CONFLICT,
                exception.getStatusCode()
        );

        verify(cases, never()).save(any());
        verify(audits, never()).save(any());
    }

    // TC-INV-002
    @Test
    void shouldRejectPassedTransaction() {

        RecomputeResult result = new RecomputeResult();
        result.chargeRecordId = 3L;
        result.status = "PASS";
        result.leakAmount = BigDecimal.ZERO;

        when(cases.findByChargeRecordId(3L))
                .thenReturn(Optional.empty());

        when(results.findAll())
                .thenReturn(List.of(result));

        ResponseStatusException exception =
                assertThrows(
                        ResponseStatusException.class,
                        () -> service.create(3L, "tester")
                );

        assertEquals(
                HttpStatus.BAD_REQUEST,
                exception.getStatusCode()
        );

        verify(cases, never()).save(any());
        verify(audits, never()).save(any());
    }

    // TC-INV-003
    @Test
    void shouldRejectInvalidStatus() {

        when(cases.findById(1L))
                .thenReturn(Optional.of(investigation));

        ResponseStatusException exception =
                assertThrows(
                        ResponseStatusException.class,
                        () -> service.update(
                                1L,
                                "INVALID",
                                null,
                                null,
                                null,
                                "tester"
                        )
                );

        assertEquals(
                HttpStatus.BAD_REQUEST,
                exception.getStatusCode()
        );

        assertEquals("OPEN", investigation.status);

        verify(cases, never()).save(any());
        verify(audits, never()).save(any());
    }

    // TC-INV-004
    @Test
    void shouldRejectResolutionWithoutDetails() {

        when(cases.findById(1L))
                .thenReturn(Optional.of(investigation));

        ResponseStatusException exception =
                assertThrows(
                        ResponseStatusException.class,
                        () -> service.update(
                                1L,
                                "RESOLVED",
                                null,
                                null,
                                null,
                                "tester"
                        )
                );

        assertEquals(
                HttpStatus.BAD_REQUEST,
                exception.getStatusCode()
        );

        assertEquals("OPEN", investigation.status);

        verify(cases, never()).save(any());
        verify(audits, never()).save(any());
    }

    // TC-INV-005
    @Test
    void shouldCreateInvestigationAndAuditRecord() {

        RecomputeResult result = new RecomputeResult();
        result.chargeRecordId = 3L;
        result.status = "LEAK";
        result.expectedCharge = new BigDecimal("10.00");
        result.actualCharged = new BigDecimal("7.00");
        result.leakAmount = new BigDecimal("3.00");

        when(cases.findByChargeRecordId(3L))
                .thenReturn(Optional.empty());

        when(results.findAll())
                .thenReturn(List.of(result));

        when(cases.save(any(InvestigationCase.class)))
                .thenAnswer(invocation -> {
                    InvestigationCase saved =
                            invocation.getArgument(0);
                    saved.id = 1L;
                    return saved;
                });

        InvestigationCase created =
                service.create(3L, "tester");

        assertNotNull(created);
        assertEquals(1L, created.id);
        assertEquals(3L, created.chargeRecordId);
        assertEquals("OPEN", created.status);
        assertEquals("UNDERCHARGE", created.classification);

        assertEquals(
                0,
                new BigDecimal("3.00")
                        .compareTo(created.difference)
        );

        ArgumentCaptor<InvestigationAudit> captor =
                ArgumentCaptor.forClass(
                        InvestigationAudit.class
                );

        verify(audits).save(captor.capture());

        InvestigationAudit audit = captor.getValue();

        assertEquals(1L, audit.investigationId);
        assertEquals("CREATED", audit.action);
        assertEquals("tester", audit.performedBy);
        assertTrue(
                audit.details.contains("UNDERCHARGE")
        );

        verify(cases, times(1))
                .save(any(InvestigationCase.class));
    }
}
