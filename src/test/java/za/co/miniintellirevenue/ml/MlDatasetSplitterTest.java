package za.co.miniintellirevenue.ml;

import org.junit.jupiter.api.Test;
import za.co.miniintellirevenue.entity.CustomerPricingData;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

class MlDatasetSplitterTest {

    private List<CustomerPricingData> sampleData() {
        List<CustomerPricingData> rows = new ArrayList<>();

        for (long id = 1; id <= 100; id++) {
            CustomerPricingData row = new CustomerPricingData();
            row.id = id;
            row.didLeave = id <= 30;
            rows.add(row);
        }

        return rows;
    }

    private List<Long> ids(List<CustomerPricingData> rows) {
        return rows.stream()
                .map(row -> row.id)
                .collect(Collectors.toList());
    }

    @Test
    void producesReproducibleSplitsRegardlessOfInputOrder() {
        List<CustomerPricingData> original = sampleData();
        List<CustomerPricingData> reversed = new ArrayList<>(original);

        Collections.reverse(reversed);

        MlDatasetSplitter.Split first =
                MlDatasetSplitter.stratifiedSplit(original, 27);

        MlDatasetSplitter.Split second =
                MlDatasetSplitter.stratifiedSplit(reversed, 27);

        assertEquals(ids(first.training()), ids(second.training()));
        assertEquals(ids(first.validation()), ids(second.validation()));
        assertEquals(ids(first.test()), ids(second.test()));
    }

    @Test
    void preservesAllObservationsWithoutOverlap() {
        MlDatasetSplitter.Split split =
                MlDatasetSplitter.stratifiedSplit(sampleData(), 27);

        List<Long> allIds = new ArrayList<>();

        allIds.addAll(ids(split.training()));
        allIds.addAll(ids(split.validation()));
        allIds.addAll(ids(split.test()));

        Set<Long> uniqueIds = new HashSet<>(allIds);

        assertEquals(100, allIds.size());
        assertEquals(100, uniqueIds.size());

        assertEquals(60, split.training().size());
        assertEquals(20, split.validation().size());
        assertEquals(20, split.test().size());
    }

    @Test
    void preservesClassBalanceAcrossSplits() {
        MlDatasetSplitter.Split split =
                MlDatasetSplitter.stratifiedSplit(sampleData(), 27);

        assertEquals(18, countChurn(split.training()));
        assertEquals(6, countChurn(split.validation()));
        assertEquals(6, countChurn(split.test()));

        assertEquals(42, countRetained(split.training()));
        assertEquals(14, countRetained(split.validation()));
        assertEquals(14, countRetained(split.test()));
    }

    @Test
    void rejectsInsufficientData() {
        List<CustomerPricingData> rows =
                sampleData().subList(0, 20);

        assertThrows(
                IllegalArgumentException.class,
                () -> MlDatasetSplitter.stratifiedSplit(rows, 27)
        );
    }

    @Test
    void rejectsInsufficientClassRepresentation() {
        List<CustomerPricingData> rows = sampleData();

        for (CustomerPricingData row : rows) {
            row.didLeave = row.id <= 3;
        }

        assertThrows(
                IllegalArgumentException.class,
                () -> MlDatasetSplitter.stratifiedSplit(rows, 27)
        );
    }

    @Test
    void rejectsMissingIds() {
        List<CustomerPricingData> rows = sampleData();
        rows.get(0).id = null;

        assertThrows(
                IllegalArgumentException.class,
                () -> MlDatasetSplitter.stratifiedSplit(rows, 27)
        );
    }

    private long countChurn(List<CustomerPricingData> rows) {
        return rows.stream()
                .filter(row -> row.didLeave)
                .count();
    }

    private long countRetained(List<CustomerPricingData> rows) {
        return rows.stream()
                .filter(row -> !row.didLeave)
                .count();
    }
}