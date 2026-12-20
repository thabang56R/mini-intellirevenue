package za.co.miniintellirevenue.ml;

import java.util.ArrayList;
import java.util.List;

public final class MlCalibrationEvaluator {

    private static final int BIN_COUNT = 5;

    private MlCalibrationEvaluator() {
    }

    public record CalibrationBin(
            double lowerBound,
            double upperBound,
            int observations,
            double averagePredictedProbability,
            double actualChurnRate,
            double absoluteError
    ) {
    }

    public record CalibrationReport(
            int observations,
            double expectedCalibrationError,
            List<CalibrationBin> bins
    ) {
    }

    public static CalibrationReport evaluate(
            double[] probabilities,
            int[] labels
    ) {
        if (probabilities == null
                || labels == null
                || probabilities.length == 0
                || probabilities.length != labels.length) {
            throw new IllegalArgumentException(
                    "Invalid calibration evaluation data"
            );
        }

        int[] counts = new int[BIN_COUNT];
        int[] churnCounts = new int[BIN_COUNT];
        double[] probabilitySums = new double[BIN_COUNT];

        for (int i = 0; i < probabilities.length; i++) {
            double probability = probabilities[i];
            int label = labels[i];

            if (!Double.isFinite(probability)
                    || probability < 0
                    || probability > 1
                    || (label != 0 && label != 1)) {
                throw new IllegalArgumentException(
                        "Invalid probability or label"
                );
            }

            int binIndex = Math.min(
                    (int) (probability * BIN_COUNT),
                    BIN_COUNT - 1
            );

            counts[binIndex]++;
            churnCounts[binIndex] += label;
            probabilitySums[binIndex] += probability;
        }

        List<CalibrationBin> bins = new ArrayList<>();
        double expectedCalibrationError = 0;

        for (int i = 0; i < BIN_COUNT; i++) {
            double lowerBound = i / (double) BIN_COUNT;
            double upperBound = (i + 1) / (double) BIN_COUNT;

            int count = counts[i];

            double averageProbability =
                    count == 0
                            ? 0
                            : probabilitySums[i] / count;

            double actualChurnRate =
                    count == 0
                            ? 0
                            : churnCounts[i] / (double) count;

            double absoluteError =
                    count == 0
                            ? 0
                            : Math.abs(
                                    averageProbability - actualChurnRate
                            );

            expectedCalibrationError +=
                    count / (double) probabilities.length
                            * absoluteError;

            bins.add(
                    new CalibrationBin(
                            lowerBound,
                            upperBound,
                            count,
                            averageProbability,
                            actualChurnRate,
                            absoluteError
                    )
            );
        }

        return new CalibrationReport(
                probabilities.length,
                expectedCalibrationError,
                List.copyOf(bins)
        );
    }
}