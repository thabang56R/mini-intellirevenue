package za.co.miniintellirevenue.ml;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MlCalibrationEvaluatorTest {

    @Test
    void perfectlyCalibratedExampleHasZeroError() {
        double[] probabilities = {0.0, 1.0};
        int[] labels = {0, 1};

        MlCalibrationEvaluator.CalibrationReport result =
                MlCalibrationEvaluator.evaluate(probabilities, labels);

        assertEquals(2, result.observations());
        assertEquals(5, result.bins().size());
        assertEquals(0.0, result.expectedCalibrationError(), 1e-9);
    }

    @Test
    void calculatesCalibrationErrorForSingleBand() {
        double[] probabilities = {0.25, 0.35};
        int[] labels = {1, 0};

        MlCalibrationEvaluator.CalibrationReport result =
                MlCalibrationEvaluator.evaluate(probabilities, labels);

        MlCalibrationEvaluator.CalibrationBin bin =
                result.bins().get(1);

        assertEquals(2, bin.observations());
        assertEquals(0.30, bin.averagePredictedProbability(), 1e-9);
        assertEquals(0.50, bin.actualChurnRate(), 1e-9);
        assertEquals(0.20, bin.absoluteError(), 1e-9);
        assertEquals(0.20, result.expectedCalibrationError(), 1e-9);
    }

    @Test
    void calculatesWeightedCalibrationErrorAcrossBands() {
        double[] probabilities = {0.1, 0.1, 0.5, 0.5};
        int[] labels = {0, 0, 1, 0};

        MlCalibrationEvaluator.CalibrationReport result =
                MlCalibrationEvaluator.evaluate(probabilities, labels);

        assertEquals(0.05, result.expectedCalibrationError(), 1e-9);
    }

    @Test
    void assignsBoundaryValuesToCorrectBands() {
        double[] probabilities = {0.0, 0.2, 0.4, 0.6, 0.8, 1.0};
        int[] labels = {0, 0, 0, 1, 1, 1};

        MlCalibrationEvaluator.CalibrationReport result =
                MlCalibrationEvaluator.evaluate(probabilities, labels);

        assertEquals(1, result.bins().get(0).observations());
        assertEquals(1, result.bins().get(1).observations());
        assertEquals(1, result.bins().get(2).observations());
        assertEquals(1, result.bins().get(3).observations());
        assertEquals(2, result.bins().get(4).observations());
    }

    @Test
    void emptyBandsHaveZeroError() {
        double[] probabilities = {0.05, 0.15};
        int[] labels = {0, 0};

        MlCalibrationEvaluator.CalibrationReport result =
                MlCalibrationEvaluator.evaluate(probabilities, labels);

        for (int i = 1; i < 5; i++) {
            assertEquals(0, result.bins().get(i).observations());
            assertEquals(0.0, result.bins().get(i).absoluteError(), 1e-9);
        }
    }

    @Test
    void rejectsInvalidProbabilities() {
        assertThrows(IllegalArgumentException.class,
                () -> MlCalibrationEvaluator.evaluate(
                        new double[]{Double.NaN},
                        new int[]{1}
                ));

        assertThrows(IllegalArgumentException.class,
                () -> MlCalibrationEvaluator.evaluate(
                        new double[]{-0.1},
                        new int[]{0}
                ));

        assertThrows(IllegalArgumentException.class,
                () -> MlCalibrationEvaluator.evaluate(
                        new double[]{1.1},
                        new int[]{1}
                ));
    }

    @Test
    void rejectsInvalidLabelsAndDatasetShapes() {
        assertThrows(IllegalArgumentException.class,
                () -> MlCalibrationEvaluator.evaluate(
                        new double[]{0.5},
                        new int[]{2}
                ));

        assertThrows(IllegalArgumentException.class,
                () -> MlCalibrationEvaluator.evaluate(
                        new double[]{0.2},
                        new int[]{0, 1}
                ));

        assertThrows(IllegalArgumentException.class,
                () -> MlCalibrationEvaluator.evaluate(
                        new double[]{},
                        new int[]{}
                ));

        assertThrows(IllegalArgumentException.class,
                () -> MlCalibrationEvaluator.evaluate(
                        null,
                        new int[]{1}
                ));
    }
}