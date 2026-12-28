package dev.waywardrealms.enchanting.data;

import java.util.random.RandomGenerator;

public record CapacityWeights(int one, int two, int three) {
    public CapacityWeights {
        long total = (long) one + two + three;
        if (one < 0 || two < 0 || three < 0 || total < 1 || total > Integer.MAX_VALUE) {
            throw new IllegalArgumentException("Slot weights must be nonnegative with a total of 1..2147483647");
        }
    }

    public int capacityForRoll(int roll) {
        int total = one + two + three;
        if (roll < 0 || roll >= total) {
            throw new IllegalArgumentException("Roll is outside the configured weight total");
        }
        return roll < one ? 1 : roll < one + two ? 2 : 3;
    }

    public int roll(RandomGenerator random) {
        return capacityForRoll(random.nextInt(one + two + three));
    }
}
