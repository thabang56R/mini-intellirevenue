package za.co.miniintellirevenue.ml;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MlProbabilityMetricsTest {

    @Test
    void perfectRankingHasAucAndAveragePrecisionOfOne() {
        double[] probabilities = {0.9, 0.8, 0.2, 0.1};
        int[] labels = {1, 1, 0, 0};

        MlProbabilityMetrics.Metrics result =
                MlProbabilityMetrics.evaluate(probabilities, labels);

        assertEquals(1.0, result.rocAuc(), 1e-9);
        assertEquals(1.0, result.averagePrecision(), 1e-9);
        assertEquals(0.025, result.brierScore(), 1e-9);
        assertEquals(0.5, result.churnPrevalence(), 1e-9);
        assertEquals(4, result.observations());
        assertEquals(2, result.positives());
        assertEquals(2, result.negatives());
    }

    @Test
    void reversedRankingHasZeroAuc() {
        double[] probabilities = {0.1, 0.2, 0.8, 0.9};
        int[] labels = {1, 1, 0, 0};

        MlProbabilityMetrics.Metrics result =
                MlProbabilityMetrics.evaluate(probabilities, labels);

        assertEquals(0.0, result.rocAuc(), 1e-9);
        assertEquals(0.41666666666666663,
                result.averagePrecision(), 1e-9);
    }

    @Test
    void tiedPredictionsReceiveHalfCreditForAuc() {
        double[] probabilities = {0.5, 0.5, 0.5, 0.5};
        int[] labels = {1, 0, 1, 0};

        MlProbabilityMetrics.Metrics result =
                MlProbabilityMetrics.evaluate(probabilities, labels);

        assertEquals(0.5, result.rocAuc(), 1e-9);
        assertEquals(0.5, result.averagePrecision(), 1e-9);
        assertEquals(0.25, result.brierScore(), 1e-9);
    }

    @Test
    void mixedRankingProducesExpectedMetrics() {
        double[] probabilities = {0.9, 0.8, 0.7, 0.1};
        int[] labels = {1, 0, 1, 0};

        MlProbabilityMetrics.Metrics result =
                MlProbabilityMetrics.evaluate(probabilities, labels);

        assertEquals(0.75, result.rocAuc(), 1e-9);
        assertEquals(0.8333333333333333,
                result.averagePrecision(), 1e-9);
        assertEquals(0.1875, result.brierScore(), 1e-9);
    }

    @Test
    void rejectsInvalidProbabilities() {
        assertThrows(IllegalArgumentException.class,
                () -> MlProbabilityMetrics.evaluate(
                        new double[]{Double.NaN, 0.5},
                        new int[]{1, 0}
                ));

        assertThrows(IllegalArgumentException.class,
                () -> MlProbabilityMetrics.evaluate(
                        new double[]{1.2, 0.3},
                        new int[]{1, 0}
                ));
    }

    @Test
    void rejectsInvalidLabelsAndSingleClassData() {
        assertThrows(IllegalArgumentException.class,
                () -> MlProbabilityMetrics.evaluate(
                        new double[]{0.2, 0.8},
                        new int[]{0, 2}
                ));

        assertThrows(IllegalArgumentException.class,
                () -> MlProbabilityMetrics.evaluate(
                        new double[]{0.2, 0.8},
                        new int[]{1, 1}
                ));
    }

    @Test
    void rejectsMissingOrMismatchedData() {
        assertThrows(IllegalArgumentException.class,
                () -> MlProbabilityMetrics.evaluate(null, new int[]{1}));

        assertThrows(IllegalArgumentException.class,
                () -> MlProbabilityMetrics.evaluate(
                        new double[]{0.2},
                        new int[]{1, 0}
                ));

        assertThrows(IllegalArgumentException.class,
                () -> MlProbabilityMetrics.evaluate(
                        new double[]{},
                        new int[]{}
                ));
    }
}