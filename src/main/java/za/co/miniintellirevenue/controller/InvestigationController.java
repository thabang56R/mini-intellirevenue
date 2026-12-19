package za.co.miniintellirevenue.controller;

import za.co.miniintellirevenue.entity.*;
import za.co.miniintellirevenue.service.InvestigationService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/investigations")
public class InvestigationController {

    private final InvestigationService service;

    public InvestigationController(InvestigationService service) {
        this.service = service;
    }

    public record CreateRequest(
            @NotNull(message = "Charge record ID is required")
            Long chargeRecordId,

            @NotBlank(message = "Performed by is required")
            String performedBy) {}

    public record UpdateRequest(
            String status,
            String assignedTo,
            String rootCause,
            String resolution,

            @NotBlank(message = "Performed by is required")
            String performedBy) {}

    @PostMapping
    public InvestigationCase create(
            @Valid @RequestBody CreateRequest request) {

        return service.create(
                request.chargeRecordId(),
                request.performedBy());
    }

    @GetMapping
    public List<InvestigationCase> all() {
        return service.findAll();
    }

    @GetMapping("/{id}")
    public InvestigationCase one(@PathVariable Long id) {
        return service.findById(id);
    }

    @PatchMapping("/{id}")
    public InvestigationCase update(
            @PathVariable Long id,
            @Valid @RequestBody UpdateRequest request) {

        return service.update(
                id,
                request.status(),
                request.assignedTo(),
                request.rootCause(),
                request.resolution(),
                request.performedBy());
    }

    @GetMapping("/{id}/audit")
    public List<InvestigationAudit> audit(
            @PathVariable Long id) {

        return service.history(id);
    }
}
