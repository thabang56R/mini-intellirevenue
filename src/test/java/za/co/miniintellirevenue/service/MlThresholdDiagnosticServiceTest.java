package za.co.miniintellirevenue.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import za.co.miniintellirevenue.entity.CustomerPricingData;
import za.co.miniintellirevenue.entity.MlModelSnapshot;
import za.co.miniintellirevenue.entity.Product;
import za.co.miniintellirevenue.repository.CustomerPricingDataRepository;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class MlThresholdDiagnosticServiceTest {

    private CustomerPricingDataRepository repository;
    private MlTrainingService training;
    private MlThresholdDiagnosticService service;

    @BeforeEach
    void setUp() {
        repository = mock(CustomerPricingDataRepository.class);
        training = mock(MlTrainingService.class);

        service = new MlThresholdDiagnosticService(
                repository,
                training
        );
    }

    private CustomerPricingData customer(
            long id,
            boolean didLeave
    ) {
        CustomerPricingData row = new CustomerPricingData();

        row.id = id;
        row.product = Product.PERSONAL_LOAN;
        row.priceCharged = BigDecimal.valueOf(150);
        row.income = BigDecimal.valueOf(20000);
        row.creditScore = 650;
        row.age = 35;
        row.didLeave = didLeave;

        return row;
    }

    @Test
    void returnsVerifiedResultsWhenBaselineMatches() {

        List<CustomerPricingData> rows = new ArrayList<>();

        for (int i = 0; i < 10; i++) {
            rows.add(customer(i + 1, i % 2 == 0));
        }

        MlModelSnapshot snapshot = new MlModelSnapshot();

        snapshot.id = 1L;
        snapshot.product = Product.PERSONAL_LOAN;
        snapshot.trainingCount = 8;
        snapshot.testCount = 2;

        when(training.latest(Product.PERSONAL_LOAN))
                .thenReturn(snapshot);

        when(repository.findByProduct(Product.PERSONAL_LOAN))
                .thenReturn(rows);

        when(training.predict(
                eq(snapshot),
                anyDouble(),
                anyDouble(),
                anyDouble(),
                anyDouble()
        )).thenReturn(0.1);

        // Every test observation is classified as staying.
        // Determine expected TN/FN after the seeded shuffle.
        List<CustomerPricingData> shuffled =
                new ArrayList<>(rows);

        java.util.Collections.shuffle(
                shuffled,
                new java.util.Random(27)
        );

        List<CustomerPricingData> testRows =
                shuffled.subList(8, 10);

        snapshot.tn = (int) testRows.stream()
                .filter(r -> !r.didLeave)
                .count();

        snapshot.fn = (int) testRows.stream()
                .filter(r -> r.didLeave)
                .count();

        MlThresholdDiagnosticService.DiagnosticReport report =
                service.evaluate(Product.PERSONAL_LOAN);

        assertTrue(report.baselineMatches());
        assertEquals(4, report.results().size());
        assertEquals(1L, report.modelId());

        verify(repository).findByProduct(Product.PERSONAL_LOAN);
        verify(training, never()).train(any());
    }

    @Test
    void rejectsMismatchingBaseline() {

        List<CustomerPricingData> rows = new ArrayList<>();

        for (int i = 0; i < 10; i++) {
            rows.add(customer(i + 1, false));
        }

        MlModelSnapshot snapshot = new MlModelSnapshot();

        snapshot.id = 2L;
        snapshot.product = Product.PERSONAL_LOAN;
        snapshot.trainingCount = 8;
        snapshot.testCount = 2;

        // Deliberately incorrect: predictions are all "stay".
        snapshot.tp = 2;

        when(training.latest(Product.PERSONAL_LOAN))
                .thenReturn(snapshot);

        when(repository.findByProduct(Product.PERSONAL_LOAN))
                .thenReturn(rows);

        when(training.predict(
                eq(snapshot),
                anyDouble(),
                anyDouble(),
                anyDouble(),
                anyDouble()
        )).thenReturn(0.1);

        MlThresholdDiagnosticService.DiagnosticReport report =
                service.evaluate(Product.PERSONAL_LOAN);

        assertFalse(report.baselineMatches());
        assertTrue(report.results().isEmpty());

        verify(training, never()).train(any());
    }

    @Test
    void rejectsChangedDatasetSize() {

        MlModelSnapshot snapshot = new MlModelSnapshot();

        snapshot.id = 3L;
        snapshot.trainingCount = 8;
        snapshot.testCount = 2;

        when(training.latest(Product.PERSONAL_LOAN))
                .thenReturn(snapshot);

        when(repository.findByProduct(Product.PERSONAL_LOAN))
                .thenReturn(List.of(customer(1, false)));

        MlThresholdDiagnosticService.DiagnosticReport report =
                service.evaluate(Product.PERSONAL_LOAN);

        assertFalse(report.baselineMatches());
        assertTrue(report.results().isEmpty());

        verify(training, never()).train(any());
        verify(training, never()).predict(
                any(), anyDouble(), anyDouble(),
                anyDouble(), anyDouble()
        );
    }
}