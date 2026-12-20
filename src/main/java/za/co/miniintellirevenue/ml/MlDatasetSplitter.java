package za.co.miniintellirevenue.ml;

import za.co.miniintellirevenue.entity.CustomerPricingData;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

public final class MlDatasetSplitter {

    private MlDatasetSplitter() {
    }

    public record Split(
            List<CustomerPricingData> training,
            List<CustomerPricingData> validation,
            List<CustomerPricingData> test
    ) {
    }

    public static Split stratifiedSplit(
            List<CustomerPricingData> rows,
            long seed
    ) {
        if (rows == null || rows.size() < 40) {
            throw new IllegalArgumentException(
                    "At least 40 observations are required"
            );
        }

        List<CustomerPricingData> churn = new ArrayList<>();
        List<CustomerPricingData> retained = new ArrayList<>();

        for (CustomerPricingData row : rows) {
            if (row == null || row.id == null) {
                throw new IllegalArgumentException(
                        "Every observation must have a persisted ID"
                );
            }

            if (row.didLeave) {
                churn.add(row);
            } else {
                retained.add(row);
            }
        }

        if (churn.size() < 5 || retained.size() < 5) {
            throw new IllegalArgumentException(
                    "At least five observations per class are required"
            );
        }

        Comparator<CustomerPricingData> byId =
                Comparator.comparing(row -> row.id);

        churn.sort(byId);
        retained.sort(byId);

        java.util.Collections.shuffle(churn, new Random(seed));
        java.util.Collections.shuffle(retained, new Random(seed + 1));

        List<CustomerPricingData> training = new ArrayList<>();
        List<CustomerPricingData> validation = new ArrayList<>();
        List<CustomerPricingData> test = new ArrayList<>();

        distribute(churn, training, validation, test);
        distribute(retained, training, validation, test);

        java.util.Collections.shuffle(training, new Random(seed + 2));
        java.util.Collections.shuffle(validation, new Random(seed + 3));
        java.util.Collections.shuffle(test, new Random(seed + 4));

        return new Split(
                List.copyOf(training),
                List.copyOf(validation),
                List.copyOf(test)
        );
    }

    private static void distribute(
            List<CustomerPricingData> group,
            List<CustomerPricingData> training,
            List<CustomerPricingData> validation,
            List<CustomerPricingData> test
    ) {
        int size = group.size();

        int trainEnd = (int) Math.floor(size * 0.60);
        int validationEnd = trainEnd + (int) Math.floor(size * 0.20);

        training.addAll(group.subList(0, trainEnd));
        validation.addAll(group.subList(trainEnd, validationEnd));
        test.addAll(group.subList(validationEnd, size));
    }
}