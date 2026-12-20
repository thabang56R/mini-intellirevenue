package za.co.miniintellirevenue.ml;

import java.util.ArrayList;
import java.util.List;

public final class ThresholdEvaluator {

    private ThresholdEvaluator() {
    }

    public record Result(
            double threshold,
            int tp,
            int tn,
            int fp,
            int fn,
            double accuracy,
            double precision,
            double recall,
            double f1
    ) {
    }

    public static List<Result> evaluate(
            double[] probabilities,
            int[] actualLabels,
            double[] thresholds
    ) {
        if (probabilities == null || actualLabels == null
                || thresholds == null
                || probabilities.length == 0
                || probabilities.length != actualLabels.length) {
            throw new IllegalArgumentException(
                    "Invalid evaluation data"
            );
        }

        for (int i = 0; i < probabilities.length; i++) {
            if (!Double.isFinite(probabilities[i])
                    || probabilities[i] < 0
                    || probabilities[i] > 1
                    || (actualLabels[i] != 0
                        && actualLabels[i] != 1)) {
                throw new IllegalArgumentException(
                        "Invalid probability or label"
                );
            }
        }

        List<Result> results = new ArrayList<>();

        for (double threshold : thresholds) {
            if (!Double.isFinite(threshold)
                    || threshold < 0
                    || threshold > 1) {
                throw new IllegalArgumentException(
                        "Threshold must be between 0 and 1"
                );
            }

            int tp = 0;
            int tn = 0;
            int fp = 0;
            int fn = 0;

            for (int i = 0; i < probabilities.length; i++) {
                boolean predictedChurn =
                        probabilities[i] >= threshold;

                boolean actualChurn = actualLabels[i] == 1;

                if (predictedChurn && actualChurn) {
                    tp++;
                } else if (predictedChurn) {
                    fp++;
                } else if (actualChurn) {
                    fn++;
                } else {
                    tn++;
                }
            }

            double accuracy =
                    (tp + tn) / (double) probabilities.length;

            double precision =
                    tp + fp == 0 ? 0 : tp / (double) (tp + fp);

            double recall =
                    tp + fn == 0 ? 0 : tp / (double) (tp + fn);

            double f1 =
                    2 * tp + fp + fn == 0
                            ? 0
                            : 2.0 * tp / (2 * tp + fp + fn);

            results.add(new Result(
                    threshold,
                    tp,
                    tn,
                    fp,
                    fn,
                    accuracy,
                    precision,
                    recall,
                    f1
            ));
        }

        return results;
    }
}
