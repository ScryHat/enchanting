package dev.waywardrealms.enchanting.data;

import java.util.Optional;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.TooltipDisplay;

public record SlotsTooltip(ItemStack equipment, Optional<TooltipComponent> original) implements TooltipComponent {
    public static boolean visible(DataComponentGetter components) {
        TooltipDisplay display = components.getOrDefault(DataComponents.TOOLTIP_DISPLAY, TooltipDisplay.DEFAULT);
        return !display.hideTooltip() && display.shows(EnchantingComponents.CAPACITY)
                && display.shows(EnchantingComponents.SLOTS) && display.shows(DataComponents.ENCHANTMENTS)
                && (components.get(EnchantingComponents.CAPACITY) != null || components.get(EnchantingComponents.SLOTS) != null);
    }
}
