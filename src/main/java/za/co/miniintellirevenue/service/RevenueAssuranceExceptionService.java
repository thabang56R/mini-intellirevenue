
package za.co.miniintellirevenue.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import za.co.miniintellirevenue.entity.Product;
import za.co.miniintellirevenue.entity.RecomputeResult;
import za.co.miniintellirevenue.repository.RecomputeResultRepository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

@Service
public class RevenueAssuranceExceptionService {

    private static final Set<String> EXCEPTION_STATUSES =
            Set.of("MISSING_ACTUAL", "NO_VALID_PRICE");

    private final RecomputeResultRepository results;

    public RevenueAssuranceExceptionService(
            RecomputeResultRepository results) {
        this.results = results;
    }

    public record ExceptionItem(
            Long id,
            Long chargeRecordId,
            Product product,
            String glCode,
            String status,
            String reason,
            BigDecimal expectedCharge,
            BigDecimal actualCharged,
            LocalDateTime checkedAt
    ) {}

    public record ExceptionReport(
            long totalExceptions,
            List<ExceptionItem> exceptions
    ) {}

    @Transactional(readOnly = true)
    public ExceptionReport findExceptions(
            String status,
            Product product) {

        if (status != null && !status.isBlank()
                && !EXCEPTION_STATUSES.contains(status)) {
            throw new IllegalArgumentException(
                    "Unsupported exception status: " + status
            );
        }

        List<ExceptionItem> matches = results.findAll()
                .stream()
                .filter(result ->
                        EXCEPTION_STATUSES.contains(result.status))
                .filter(result ->
                        status == null
                                || status.isBlank()
                                || status.equals(result.status))
                .filter(result ->
                        product == null
                                || product == result.product)
                .map(this::toExceptionItem)
                .toList();

        return new ExceptionReport(
                matches.size(),
                matches
        );
    }

    private ExceptionItem toExceptionItem(
            RecomputeResult result) {

        return new ExceptionItem(
                result.id,
                result.chargeRecordId,
                result.product,
                result.glCode,
                result.status,
                result.reason,
                result.expectedCharge,
                result.actualCharged,
                result.checkedAt
        );
    }
}
