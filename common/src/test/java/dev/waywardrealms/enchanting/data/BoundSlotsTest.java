package dev.waywardrealms.enchanting.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import com.mojang.serialization.JsonOps;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

class BoundSlotsTest {
    @Test
    void persistsSparseSlotsWithoutMovingTheChosenEnchantment() {
        Identifier sharpness = Identifier.withDefaultNamespace("sharpness");
        BoundSlots slots = BoundSlots.EMPTY.bind(2, sharpness);
        var json = BoundSlots.CODEC.encodeStart(JsonOps.INSTANCE, slots).getOrThrow();
        BoundSlots restored = BoundSlots.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow();
        assertEquals(slots, restored);
        assertEquals(1, restored.used());
        assertEquals(sharpness, restored.at(2).orElseThrow());
        assertEquals(true, restored.at(0).isEmpty());
    }

    @Test
    void preventsReplacementAndDuplicateBindingsButAllowsSameEnchantmentUpgrade() {
        Identifier sharpness = Identifier.withDefaultNamespace("sharpness");
        BoundSlots slots = BoundSlots.EMPTY.bind(0, sharpness);
        assertEquals(slots, slots.bind(0, sharpness));
        assertThrows(IllegalStateException.class, () -> slots.bind(0, Identifier.withDefaultNamespace("smite")));
        assertThrows(IllegalStateException.class, () -> slots.bind(1, sharpness));
        assertThrows(IllegalArgumentException.class, () -> slots.bind(3, sharpness));
    }
}
