package dev.waywardrealms.enchanting.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.Test;

class CapacityWeightsTest {
    @Test
    void partitionsEveryRollAccordingToConfiguredWeights() {
        CapacityWeights weights = new CapacityWeights(50, 35, 15);
        int[] counts = new int[4];
        for (int roll = 0; roll < 100; roll++) {
            counts[weights.capacityForRoll(roll)]++;
        }
        assertEquals(50, counts[1]);
        assertEquals(35, counts[2]);
        assertEquals(15, counts[3]);
    }

    @Test
    void handlesZeroWeightTiersAndLargestValidTotal() {
        assertEquals(3, new CapacityWeights(0, 0, 100).capacityForRoll(0));
        assertEquals(3, new CapacityWeights(0, 0, Integer.MAX_VALUE).capacityForRoll(Integer.MAX_VALUE - 1));
        assertEquals(2, new CapacityWeights(0, 1, 0).capacityForRoll(0));
    }

    @Test
    void rejectsNegativeZeroOverflowAndOutOfRangeRolls() {
        assertThrows(IllegalArgumentException.class, () -> new CapacityWeights(-1, 2, 0));
        assertThrows(IllegalArgumentException.class, () -> new CapacityWeights(0, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> new CapacityWeights(Integer.MAX_VALUE, 1, 0));
        assertThrows(IllegalArgumentException.class, () -> new CapacityWeights(1, 0, 0).capacityForRoll(1));
        assertThrows(IllegalArgumentException.class, () -> new CapacityWeights(1, 0, 0).capacityForRoll(-1));
    }
}
