package za.co.miniintellirevenue.service;

import org.springframework.stereotype.Service;
import za.co.miniintellirevenue.entity.CustomerPricingData;
import za.co.miniintellirevenue.entity.MlModelSnapshot;
import za.co.miniintellirevenue.entity.Product;
import za.co.miniintellirevenue.ml.ThresholdEvaluator;
import za.co.miniintellirevenue.repository.CustomerPricingDataRepository;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

@Service
public class MlThresholdDiagnosticService {

    private static final double[] THRESHOLDS = {
            0.20, 0.30, 0.40, 0.50
    };

    private final CustomerPricingDataRepository data;
    private final MlTrainingService training;

    public MlThresholdDiagnosticService(
            CustomerPricingDataRepository data,
            MlTrainingService training
    ) {
        this.data = data;
        this.training = training;
    }

    public record DiagnosticReport(
            Product product,
            Long modelId,
            boolean baselineMatches,
            String message,
            List<ThresholdEvaluator.Result> results
    ) {
    }

    public DiagnosticReport evaluate(Product product) {

        MlModelSnapshot snapshot = training.latest(product);

        List<CustomerPricingData> rows =
                new ArrayList<>(data.findByProduct(product));

        int expectedTotal =
                snapshot.trainingCount + snapshot.testCount;

        if (rows.size() != expectedTotal) {
            return new DiagnosticReport(
                    product,
                    snapshot.id,
                    false,
                    "Customer dataset size differs from saved model",
                    List.of()
            );
        }

        // Reproduce the original training shuffle.
        // The repository's row order is not guaranteed,
        // so the baseline must be verified before use.
        Collections.shuffle(rows, new Random(27));

        int trainSize = (int) (rows.size() * 0.8);

        if (trainSize != snapshot.trainingCount
                || rows.size() - trainSize != snapshot.testCount) {
            return new DiagnosticReport(
                    product,
                    snapshot.id,
                    false,
                    "Training/test split size mismatch",
                    List.of()
            );
        }

        List<CustomerPricingData> testRows =
                rows.subList(trainSize, rows.size());

        double[] probabilities =
                new double[testRows.size()];

        int[] labels = new int[testRows.size()];

        for (int i = 0; i < testRows.size(); i++) {
            CustomerPricingData row = testRows.get(i);

            probabilities[i] = training.predict(
                    snapshot,
                    row.priceCharged.doubleValue(),
                    row.income.doubleValue(),
                    row.creditScore,
                    row.age
            );

            labels[i] = row.didLeave ? 1 : 0;
        }

        List<ThresholdEvaluator.Result> results =
                ThresholdEvaluator.evaluate(
                        probabilities,
                        labels,
                        THRESHOLDS
                );

        ThresholdEvaluator.Result baseline =
                results.get(results.size() - 1);

        boolean matches =
                baseline.tp() == snapshot.tp
                && baseline.tn() == snapshot.tn
                && baseline.fp() == snapshot.fp
                && baseline.fn() == snapshot.fn;

        if (!matches) {
            return new DiagnosticReport(
                    product,
                    snapshot.id,
                    false,
                    "Original held-out test split could not be verified",
                    List.of()
            );
        }

        return new DiagnosticReport(
                product,
                snapshot.id,
                true,
                "Baseline verified against saved confusion matrix",
                results
        );
    }
}