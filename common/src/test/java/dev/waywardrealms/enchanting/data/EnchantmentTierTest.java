package dev.waywardrealms.enchanting.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class EnchantmentTierTest {
    @ParameterizedTest
    @CsvSource({"1,I", "2,II", "3,III", "4,IV", "5,V", "6,VI", "9,IX", "10,X", "14,XIV", "40,XL", "4000,4000"})
    void formatsTierBadgesWithoutTruncatingAtFive(int tier, String expected) {
        assertEquals(expected, EnchantmentTier.label(tier));
    }

    @Test
    void rejectsNonpositiveTiers() {
        assertThrows(IllegalArgumentException.class, () -> EnchantmentTier.label(0));
        assertThrows(IllegalArgumentException.class, () -> EnchantmentTier.label(-1));
    }
}
