package za.co.miniintellirevenue.ml;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class MlProbabilityMetrics {

    private MlProbabilityMetrics() {
    }

    public record Metrics(
            double rocAuc,
            double averagePrecision,
            double brierScore,
            double churnPrevalence,
            int observations,
            int positives,
            int negatives
    ) {
    }

    private record Observation(double probability, int label) {
    }

    public static Metrics evaluate(
            double[] probabilities,
            int[] labels
    ) {
        if (probabilities == null || labels == null
                || probabilities.length == 0
                || probabilities.length != labels.length) {
            throw new IllegalArgumentException(
                    "Invalid probability evaluation data"
            );
        }

        List<Observation> observations = new ArrayList<>();

        int positives = 0;
        double brierSum = 0;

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

            observations.add(
                    new Observation(probability, label)
            );

            positives += label;

            double error = probability - label;
            brierSum += error * error;
        }

        int negatives = labels.length - positives;

        if (positives == 0 || negatives == 0) {
            throw new IllegalArgumentException(
                    "Both churn and non-churn observations are required"
            );
        }

        observations.sort(
                Comparator.comparingDouble(
                        Observation::probability
                ).reversed()
        );

        double concordantPairs = 0;
        int negativesBelow = negatives;

        int index = 0;

        while (index < observations.size()) {
            int end = index;
            double score = observations.get(index).probability();

            int groupPositives = 0;
            int groupNegatives = 0;

            while (end < observations.size()
                    && Double.compare(
                            observations.get(end).probability(),
                            score
                    ) == 0) {

                if (observations.get(end).label() == 1) {
                    groupPositives++;
                } else {
                    groupNegatives++;
                }

                end++;
            }

            negativesBelow -= groupNegatives;

            concordantPairs +=
                    (double) groupPositives * negativesBelow;

            concordantPairs +=
                    0.5 * groupPositives * groupNegatives;

            index = end;
        }

        double rocAuc =
                concordantPairs / ((double) positives * negatives);

        double averagePrecision = 0;
        int truePositives = 0;
        int falsePositives = 0;

        index = 0;

        while (index < observations.size()) {
            int end = index;
            double score = observations.get(index).probability();

            int groupPositives = 0;
            int groupNegatives = 0;

            while (end < observations.size()
                    && Double.compare(
                            observations.get(end).probability(),
                            score
                    ) == 0) {

                if (observations.get(end).label() == 1) {
                    groupPositives++;
                } else {
                    groupNegatives++;
                }

                end++;
            }

            truePositives += groupPositives;
            falsePositives += groupNegatives;

            double precision =
                    truePositives
                            / (double) (truePositives + falsePositives);

            double recallIncrease =
                    groupPositives / (double) positives;

            averagePrecision +=
                    precision * recallIncrease;

            index = end;
        }

        return new Metrics(
                rocAuc,
                averagePrecision,
                brierSum / labels.length,
                positives / (double) labels.length,
                labels.length,
                positives,
                negatives
        );
    }
}