package dev.waywardrealms.enchanting.data;

public final class EnchantmentTier {
    private EnchantmentTier() {
    }

    public static String label(int tier) {
        if (tier < 1) {
            throw new IllegalArgumentException("Enchantment tiers must be positive");
        }
        if (tier > 3999) {
            return Integer.toString(tier);
        }
        int[] values = {1000, 900, 500, 400, 100, 90, 50, 40, 10, 9, 5, 4, 1};
        String[] numerals = {"M", "CM", "D", "CD", "C", "XC", "L", "XL", "X", "IX", "V", "IV", "I"};
        StringBuilder result = new StringBuilder();
        for (int i = 0; i < values.length; i++) {
            while (tier >= values[i]) {
                result.append(numerals[i]);
                tier -= values[i];
            }
        }
        return result.toString();
    }
}
