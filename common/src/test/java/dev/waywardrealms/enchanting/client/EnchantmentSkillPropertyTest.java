package dev.waywardrealms.enchanting.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

class EnchantmentSkillPropertyTest {
    private static final Identifier SHARPNESS = Identifier.withDefaultNamespace("sharpness");

    @Test
    void preservesTheSpecificKnownEnchantmentWithAnAvailableIcon() {
        assertEquals(SHARPNESS, EnchantmentSkillProperty.select(SHARPNESS,
                SHARPNESS::equals, SHARPNESS::equals));
    }

    @Test
    void blankAndUnknownIdentitiesDoNotRenderAnUnrelatedIcon() {
        assertNull(EnchantmentSkillProperty.select(null, id -> true, id -> true));
        assertNull(EnchantmentSkillProperty.select(Identifier.parse("example:unknown"),
                SHARPNESS::equals, id -> true));
    }

    @Test
    void missingIconRendersTheBlankBookEvenForAKnownEnchantment() {
        assertNull(EnchantmentSkillProperty.select(SHARPNESS, id -> true, id -> false));
    }
}
