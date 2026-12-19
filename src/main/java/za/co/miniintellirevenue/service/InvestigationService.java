
package za.co.miniintellirevenue.service;

import za.co.miniintellirevenue.entity.*;
import za.co.miniintellirevenue.repository.*;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

@Service
public class InvestigationService {

    private static final Set<String> STATUSES =
            Set.of("OPEN", "IN_PROGRESS", "RESOLVED");

    private final InvestigationRepository cases;
    private final InvestigationAuditRepository audits;
    private final RecomputeResultRepository results;

    public InvestigationService(
            InvestigationRepository cases,
            InvestigationAuditRepository audits,
            RecomputeResultRepository results) {
        this.cases = cases;
        this.audits = audits;
        this.results = results;
    }

    @Transactional
    public InvestigationCase create(Long chargeRecordId,
                                    String performedBy) {

        if (chargeRecordId == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "chargeRecordId is required");
        }

        String actor = requireText(performedBy, "performedBy");

        if (cases.findByChargeRecordId(chargeRecordId).isPresent()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "An investigation already exists for this charge");
        }

        RecomputeResult result = results.findAll().stream()
                .filter(r -> chargeRecordId.equals(r.chargeRecordId))
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Reconciliation result not found"));

        if ("PASS".equals(result.status)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Cannot investigate a passed transaction");
        }

        InvestigationCase item = new InvestigationCase();

        item.chargeRecordId = chargeRecordId;
        item.expectedCharge = result.expectedCharge;
        item.actualCharge = result.actualCharged;
        item.difference = result.leakAmount;

        if ("LEAK".equals(result.status)) {
            item.classification =
                    result.leakAmount.signum() > 0
                            ? "UNDERCHARGE"
                            : "OVERCHARGE";
        } else {
            item.classification = result.status;
        }

        item = cases.save(item);

        recordAudit(item.id, "CREATED", actor,
                "Investigation opened: " + item.classification);

        return item;
    }

    public List<InvestigationCase> findAll() {
        return cases.findAll();
    }

    public InvestigationCase findById(Long id) {
        return cases.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Investigation not found"));
    }

    @Transactional
    public InvestigationCase update(
            Long id,
            String status,
            String assignedTo,
            String rootCause,
            String resolution,
            String performedBy) {

        InvestigationCase item = findById(id);
        String actor = requireText(performedBy, "performedBy");

        if (status != null) {
            if (!STATUSES.contains(status)) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Invalid investigation status");
            }

        }

        String effectiveStatus = status != null ? status : item.status;
        String effectiveRootCause =
                rootCause != null ? rootCause : item.rootCause;
        String effectiveResolution =
                resolution != null ? resolution : item.resolution;

        if ("RESOLVED".equals(effectiveStatus)) {
            validateResolutionDetails(
                    effectiveRootCause,
                    effectiveResolution);
        }
        if (assignedTo != null) item.assignedTo = assignedTo;
        if (rootCause != null) item.rootCause = rootCause;
        if (resolution != null) item.resolution = resolution;
        if (status != null) item.status = status;

        item.updatedAt = LocalDateTime.now();
        cases.save(item);

        recordAudit(id, "UPDATED", actor,
                "Status: " + item.status
                + "; Assigned to: " + item.assignedTo
                + "; Root cause: " + item.rootCause
                + "; Resolution: " + item.resolution);

        return item;
    }

    public List<InvestigationAudit> history(Long id) {
        findById(id);
        return audits.findByInvestigationIdOrderByCreatedAtAsc(id);
    }

    private void validateResolutionDetails(
            String rootCause,
            String resolution) {

        validateMeaningfulText(rootCause, "Root cause", 15);
        validateMeaningfulText(resolution, "Resolution", 20);
    }

    private void validateMeaningfulText(
            String value,
            String field,
            int minimumLength) {

        if (value == null || value.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    field + " is required before resolving a case");
        }

        String normalized = value.trim()
                .replaceAll("\\s+", " ")
                .toLowerCase(java.util.Locale.ROOT);

        Set<String> placeholders = Set.of(
                "pending",
                "in progress",
                "tbd",
                "n/a",
                "na",
                "none",
                "unknown",
                "to be confirmed",
                "not yet recorded",
                "not applicable"
        );

        if (placeholders.contains(normalized)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    field + " must contain a meaningful explanation");
        }

        if (normalized.length() < minimumLength) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    field + " must contain at least "
                            + minimumLength + " characters");
        }
    }
    private String requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    field + " is required");
        }
        return value.trim();
    }

    private void recordAudit(
            Long id, String action, String actor, String details) {

        InvestigationAudit audit = new InvestigationAudit();
        audit.investigationId = id;
        audit.action = action;
        audit.performedBy = actor;
        audit.details = details;

        audits.save(audit);
    }
}
