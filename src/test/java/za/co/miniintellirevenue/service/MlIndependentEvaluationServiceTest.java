package za.co.miniintellirevenue.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import za.co.miniintellirevenue.entity.CustomerPricingData;
import za.co.miniintellirevenue.entity.Product;
import za.co.miniintellirevenue.ml.ThresholdEvaluator;
import za.co.miniintellirevenue.repository.CustomerPricingDataRepository;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class MlIndependentEvaluationServiceTest {

    private CustomerPricingDataRepository repository;
    private MlIndependentEvaluationService service;

    @BeforeEach
    void setUp() {
        repository = mock(CustomerPricingDataRepository.class);
        service = new MlIndependentEvaluationService(repository);
    }

    private List<CustomerPricingData> sampleData() {
        List<CustomerPricingData> rows = new ArrayList<>();

        for (int i = 1; i <= 100; i++) {
            CustomerPricingData row = new CustomerPricingData();

            row.id = (long) i;
            row.customerId = "TEST-" + i;
            row.product = Product.PERSONAL_LOAN;
            row.priceCharged = BigDecimal.valueOf(100 + (i % 10) * 10);
            row.income = BigDecimal.valueOf(12000 + i * 100);
            row.creditScore = 500 + (i % 200);
            row.age = 20 + (i % 40);
            row.didLeave = i <= 30;

            rows.add(row);
        }

        return rows;
    }

    @Test
    void evaluatesIndependentDatasets() {
        when(repository.findByProduct(Product.PERSONAL_LOAN))
                .thenReturn(sampleData());

        MlIndependentEvaluationService.EvaluationReport report =
                service.evaluate(Product.PERSONAL_LOAN);

        assertEquals(Product.PERSONAL_LOAN, report.product());

        assertEquals(60, report.trainingCount());
        assertEquals(20, report.validationCount());
        assertEquals(20, report.testCount());

        assertEquals(
                100,
                report.trainingCount()
                        + report.validationCount()
                        + report.testCount()
        );

        verify(repository).findByProduct(Product.PERSONAL_LOAN);
        verifyNoMoreInteractions(repository);
    }

    @Test
    void selectsThresholdFromValidationCandidates() {
        when(repository.findByProduct(Product.PERSONAL_LOAN))
                .thenReturn(sampleData());

        MlIndependentEvaluationService.EvaluationReport report =
                service.evaluate(Product.PERSONAL_LOAN);

        assertTrue(
                List.of(0.20, 0.30, 0.40, 0.50)
                        .contains(report.selectedThreshold())
        );

        assertEquals(
                report.selectedThreshold(),
                report.validationMetrics().threshold(),
                1e-10
        );

        assertEquals(
                report.selectedThreshold(),
                report.testMetrics().threshold(),
                1e-10
        );
    }

    @Test
    void producesValidConfusionMatrixAndMetrics() {
        when(repository.findByProduct(Product.PERSONAL_LOAN))
                .thenReturn(sampleData());

        MlIndependentEvaluationService.EvaluationReport report =
                service.evaluate(Product.PERSONAL_LOAN);

        ThresholdEvaluator.Result test = report.testMetrics();

        assertEquals(
                report.testCount(),
                test.tp() + test.tn() + test.fp() + test.fn()
        );

        assertTrue(test.accuracy() >= 0 && test.accuracy() <= 1);
        assertTrue(test.precision() >= 0 && test.precision() <= 1);
        assertTrue(test.recall() >= 0 && test.recall() <= 1);
        assertTrue(test.f1() >= 0 && test.f1() <= 1);

        assertEquals(
                0.70,
                report.majorityBaselineAccuracy(),
                1e-10
        );

        assertEquals(
                0.30,
                report.testChurnRate(),
                1e-10
        );
    }

    @Test
    void returnsReproducibleEvaluation() {
        List<CustomerPricingData> original = sampleData();
        List<CustomerPricingData> reversed = new ArrayList<>(original);

        Collections.reverse(reversed);

        when(repository.findByProduct(Product.PERSONAL_LOAN))
                .thenReturn(original, reversed);

        MlIndependentEvaluationService.EvaluationReport first =
                service.evaluate(Product.PERSONAL_LOAN);

        MlIndependentEvaluationService.EvaluationReport second =
                service.evaluate(Product.PERSONAL_LOAN);

        assertEquals(first.selectedThreshold(), second.selectedThreshold());
        assertEquals(first.validationMetrics(), second.validationMetrics());
        assertEquals(first.testMetrics(), second.testMetrics());
    }

    @Test
    void rejectsMissingProduct() {
        assertThrows(
                IllegalArgumentException.class,
                () -> service.evaluate(null)
        );

        verifyNoInteractions(repository);
    }

    @Test
    void rejectsInsufficientData() {
        when(repository.findByProduct(Product.PERSONAL_LOAN))
                .thenReturn(sampleData().subList(0, 20));

        assertThrows(
                IllegalArgumentException.class,
                () -> service.evaluate(Product.PERSONAL_LOAN)
        );
    }
}