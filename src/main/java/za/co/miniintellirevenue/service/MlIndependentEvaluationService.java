package za.co.miniintellirevenue.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import za.co.miniintellirevenue.entity.CustomerPricingData;
import za.co.miniintellirevenue.entity.Product;
import za.co.miniintellirevenue.ml.LogisticRegressionModel;
import za.co.miniintellirevenue.ml.MlDatasetSplitter;
import za.co.miniintellirevenue.ml.MlCalibrationEvaluator;
import za.co.miniintellirevenue.ml.MlProbabilityMetrics;
import za.co.miniintellirevenue.ml.ThresholdEvaluator;
import za.co.miniintellirevenue.repository.CustomerPricingDataRepository;

import java.util.List;

@Service
public class MlIndependentEvaluationService {

    private static final long SEED = 27L;

    private static final double[] THRESHOLDS = {
            0.20, 0.30, 0.40, 0.50
    };

    private final CustomerPricingDataRepository data;

    public MlIndependentEvaluationService(
            CustomerPricingDataRepository data
    ) {
        this.data = data;
    }

    public record EvaluationReport(
            Product product,
            int trainingCount,
            int validationCount,
            int testCount,
            double selectedThreshold,
            ThresholdEvaluator.Result validationMetrics,
            ThresholdEvaluator.Result testMetrics,
            double majorityBaselineAccuracy,
            double testChurnRate,
            MlProbabilityMetrics.Metrics probabilityMetrics,
            MlCalibrationEvaluator.CalibrationReport calibrationMetrics,
            double trainingChurnRate,
            double baselineBrierScore,
            String message
    ) {
    }

    @Transactional(readOnly = true)
    public EvaluationReport evaluate(Product product) {

        if (product == null) {
            throw new IllegalArgumentException(
                    "Product is required"
            );
        }

        List<CustomerPricingData> rows =
                data.findByProduct(product);

        MlDatasetSplitter.Split split =
                MlDatasetSplitter.stratifiedSplit(rows, SEED);

        List<CustomerPricingData> training =
                split.training();

        List<CustomerPricingData> validation =
                split.validation();

        List<CustomerPricingData> test =
                split.test();

        double[] mean = new double[4];
        double[] std = new double[4];

        for (CustomerPricingData row : training) {
            double[] features = MlTrainingService.features(row);

            for (int j = 0; j < 4; j++) {
                mean[j] += features[j] / training.size();
            }
        }

        for (CustomerPricingData row : training) {
            double[] features = MlTrainingService.features(row);

            for (int j = 0; j < 4; j++) {
                std[j] += Math.pow(
                        features[j] - mean[j], 2
                ) / training.size();
            }
        }

        for (int j = 0; j < 4; j++) {
            std[j] = Math.max(
                    1e-9,
                    Math.sqrt(std[j])
            );
        }

        double[][] trainingFeatures =
                new double[training.size()][4];

        int[] trainingLabels =
                new int[training.size()];

        int trainingChurnCount = 0;

        for (int i = 0; i < training.size(); i++) {
            CustomerPricingData row = training.get(i);

            trainingFeatures[i] =
                    MlTrainingService.normalize(
                            MlTrainingService.features(row),
                            mean,
                            std
                    );

            trainingLabels[i] = row.didLeave ? 1 : 0;
            trainingChurnCount += trainingLabels[i];
        }

        double trainingChurnRate =
                trainingChurnCount / (double) training.size();

        LogisticRegressionModel model =
                new LogisticRegressionModel();

        model.train(
                trainingFeatures,
                trainingLabels,
                1000,
                0.01
        );

        double[] validationProbabilities =
                predictProbabilities(
                        model,
                        validation,
                        mean,
                        std
                );

        int[] validationLabels = labels(validation);

        List<ThresholdEvaluator.Result> validationResults =
                ThresholdEvaluator.evaluate(
                        validationProbabilities,
                        validationLabels,
                        THRESHOLDS
                );

        ThresholdEvaluator.Result selected =
                validationResults.get(0);

        for (ThresholdEvaluator.Result candidate :
                validationResults) {

            if (candidate.f1() > selected.f1()) {
                selected = candidate;
            }
        }

        double selectedThreshold = selected.threshold();

        double[] testProbabilities =
                predictProbabilities(
                        model,
                        test,
                        mean,
                        std
                );

        int[] testLabels = labels(test);

        ThresholdEvaluator.Result testMetrics =
                ThresholdEvaluator.evaluate(
                        testProbabilities,
                        testLabels,
                        new double[]{selectedThreshold}
                ).get(0);

        MlProbabilityMetrics.Metrics probabilityMetrics =
                MlProbabilityMetrics.evaluate(
                        testProbabilities,
                        testLabels
                );

        MlCalibrationEvaluator.CalibrationReport calibrationMetrics =
                MlCalibrationEvaluator.evaluate(
                        testProbabilities,
                        testLabels
                );

        int churnCount = 0;
        double baselineSquaredError = 0;

        for (int label : testLabels) {
            if (label == 1) {
                churnCount++;
            }

            double error = trainingChurnRate - label;
            baselineSquaredError += error * error;
        }

        int retainedCount = testLabels.length - churnCount;

        double majorityBaselineAccuracy =
                Math.max(
                        churnCount,
                        retainedCount
                ) / (double) testLabels.length;

        double testChurnRate =
                churnCount / (double) testLabels.length;

        double baselineBrierScore =
                baselineSquaredError / testLabels.length;

        return new EvaluationReport(
                product,
                training.size(),
                validation.size(),
                test.size(),
                selectedThreshold,
                selected,
                testMetrics,
                majorityBaselineAccuracy,
                testChurnRate,
                probabilityMetrics,
                calibrationMetrics,
                trainingChurnRate,
                baselineBrierScore,
                "Exploratory evaluation using synthetic customer data. "
                        + "Threshold selected on validation data; "
                        + "test data used only for final evaluation. "
                        + "Probability and calibration metrics evaluated on the test set. "
                        + "No model snapshot was persisted."
        );
    }

    private double[] predictProbabilities(
            LogisticRegressionModel model,
            List<CustomerPricingData> rows,
            double[] mean,
            double[] std
    ) {
        double[] probabilities = new double[rows.size()];

        for (int i = 0; i < rows.size(); i++) {
            double[] features =
                    MlTrainingService.features(rows.get(i));

            double[] normalized =
                    MlTrainingService.normalize(
                            features,
                            mean,
                            std
                    );

            probabilities[i] = model.predict(normalized);
        }

        return probabilities;
    }

    private int[] labels(List<CustomerPricingData> rows) {
        int[] result = new int[rows.size()];

        for (int i = 0; i < rows.size(); i++) {
            result[i] = rows.get(i).didLeave ? 1 : 0;
        }

        return result;
    }
}