package za.co.miniintellirevenue.ml;

import org.junit.jupiter.api.Test;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ThresholdEvaluatorTest {

    @Test
    void evaluatesConfusionMatrixAtDifferentThresholds() {
        double[] probabilities = {0.90, 0.60, 0.40, 0.10};
        int[] labels = {1, 0, 1, 0};

        List<ThresholdEvaluator.Result> results =
                ThresholdEvaluator.evaluate(
                        probabilities,
                        labels,
                        new double[]{0.30, 0.50}
                );

        assertEquals(2, results.size());

        ThresholdEvaluator.Result low = results.get(0);

        assertEquals(2, low.tp());
        assertEquals(1, low.fp());
        assertEquals(1, low.tn());
        assertEquals(0, low.fn());
        assertEquals(1.0, low.recall(), 0.000001);

        ThresholdEvaluator.Result high = results.get(1);

        assertEquals(1, high.tp());
        assertEquals(1, high.fp());
        assertEquals(1, high.fn());
        assertEquals(1, high.tn());
        assertEquals(0.5, high.recall(), 0.000001);
    }

    @Test
    void rejectsInvalidProbabilities() {
        assertThrows(
                IllegalArgumentException.class,
                () -> ThresholdEvaluator.evaluate(
                        new double[]{1.2},
                        new int[]{1},
                        new double[]{0.5}
                )
        );
    }

    @Test
    void rejectsInvalidThresholds() {
        assertThrows(
                IllegalArgumentException.class,
                () -> ThresholdEvaluator.evaluate(
                        new double[]{0.5},
                        new int[]{1},
                        new double[]{-0.1}
                )
        );
    }

    @Test
    void rejectsMismatchedInputs() {
        assertThrows(
                IllegalArgumentException.class,
                () -> ThresholdEvaluator.evaluate(
                        new double[]{0.5, 0.6},
                        new int[]{1},
                        new double[]{0.5}
                )
        );
    }
}
