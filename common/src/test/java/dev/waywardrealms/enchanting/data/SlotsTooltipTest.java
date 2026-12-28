package dev.waywardrealms.enchanting.data;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import java.util.LinkedHashSet;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.TooltipDisplay;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class SlotsTooltipTest {
    @BeforeAll
    static void bootstrapMinecraft() {
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    @Test
    void showsMarkedEquipmentBeforeAnyEnchantmentIsBound() {
        assertTrue(SlotsTooltip.visible(DataComponentMap.builder().set(EnchantingComponents.CAPACITY, 3).build()));
        assertFalse(SlotsTooltip.visible(DataComponentMap.EMPTY));
    }

    @Test
    void respectsWholeTooltipAndIndividualComponentVisibility() {
        var marked = DataComponentMap.builder().set(EnchantingComponents.CAPACITY, 2);
        assertFalse(SlotsTooltip.visible(marked.set(DataComponents.TOOLTIP_DISPLAY,
                new TooltipDisplay(true, new LinkedHashSet<>())).build()));
        for (var component : java.util.List.of(EnchantingComponents.CAPACITY, EnchantingComponents.SLOTS,
                DataComponents.ENCHANTMENTS)) {
            assertFalse(SlotsTooltip.visible(marked.set(DataComponents.TOOLTIP_DISPLAY,
                    TooltipDisplay.DEFAULT.withHidden(component, true)).build()));
        }
    }
}
