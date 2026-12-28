package dev.waywardrealms.enchanting.client;

import dev.waywardrealms.enchanting.data.BoundSlots;
import dev.waywardrealms.enchanting.data.EnchantingComponents;
import dev.waywardrealms.enchanting.data.EquipmentCapacity;
import dev.waywardrealms.enchanting.data.SlotsTooltip;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;

public final class SlotsClientTooltip implements ClientTooltipComponent {
    private final ItemStack stack;
    private final Optional<ClientTooltipComponent> original;

    public SlotsClientTooltip(SlotsTooltip tooltip) {
        this(tooltip.equipment(), tooltip.original().map(ClientTooltipComponent::create));
    }

    private SlotsClientTooltip(ItemStack stack, Optional<ClientTooltipComponent> original) {
        this.stack = stack;
        this.original = original;
    }

    public static List<ClientTooltipComponent> belowDetails(List<ClientTooltipComponent> components) {
        List<ClientTooltipComponent> result = new ArrayList<>();
        List<ClientTooltipComponent> rows = new ArrayList<>();
        for (ClientTooltipComponent component : components) {
            if (component instanceof SlotsClientTooltip slots) {
                slots.original.ifPresent(result::add);
                rows.add(new SlotsClientTooltip(slots.stack, Optional.empty()));
            } else {
                result.add(component);
            }
        }
        result.addAll(rows);
        return result;
    }

    @Override
    public int getHeight(Font font) {
        return original.map(component -> component.getHeight(font)).orElse(0) + 17 + 30 * 3;
    }

    @Override
    public int getWidth(Font font) {
        int width = font.width(heading());
        for (int i = 0; i < 3; i++) {
            width = Math.max(width, 36 + font.width(name(i)));
        }
        return Math.max(width, original.map(component -> component.getWidth(font)).orElse(0));
    }

    @Override
    public void extractText(GuiGraphicsExtractor graphics, Font font, int x, int y) {
        if (original.isPresent()) {
            original.orElseThrow().extractText(graphics, font, x, y);
        }
        y += original.map(component -> component.getHeight(font)).orElse(0);
        graphics.text(font, heading(), x, y + 2, 0xFFE0D7BF);
        for (int i = 0; i < 3; i++) {
            graphics.text(font, name(i), x + 36, y + 26 + i * 30,
                    i < EquipmentCapacity.capacity(stack) ? 0xFFE7D8FF : 0xFF9B91A5);
        }
    }

    @Override
    public void extractImage(Font font, int x, int y, int width, int height, GuiGraphicsExtractor graphics) {
        if (original.isPresent()) {
            original.orElseThrow().extractImage(font, x, y, width, height, graphics);
        }
        y += original.map(component -> component.getHeight(font)).orElse(0) + 17;
        for (int i = 0; i < 3; i++) {
            int centerY = y + 14 + i * 30;
            if (i >= EquipmentCapacity.capacity(stack)) {
                EnchantmentVisuals.lockedSlot(graphics, x + 14, centerY, 12, false);
                continue;
            }
            EnchantmentVisuals.materialFrame(graphics, x + 14, centerY, 12, i, false, false);
            Optional<Identifier> enchantment = binding(i);
            if (enchantment.isPresent()) {
                Identifier id = enchantment.orElseThrow();
                EnchantmentVisuals.icon(graphics, font, id, x + 4, centerY - 10, 20);
                EnchantmentVisuals.badge(graphics, font, x + 23, centerY - 8, 8, EnchantmentVisuals.tier(stack, id));
            } else {
                EnchantmentVisuals.plus(graphics, x + 14, centerY, 2, 0xFFB7A1CA);
            }
        }
    }

    private Component heading() {
        return Component.translatable("tooltip.wayward_realms_enchanting.slots",
                stack.getOrDefault(EnchantingComponents.SLOTS, BoundSlots.EMPTY).used(), EquipmentCapacity.capacity(stack));
    }

    private Optional<Identifier> binding(int slot) {
        return stack.getOrDefault(EnchantingComponents.SLOTS, BoundSlots.EMPTY).at(slot);
    }

    private Component name(int slot) {
        if (slot >= EquipmentCapacity.capacity(stack)) {
            return Component.translatable("gui.wayward_realms_enchanting.locked_slot");
        }
        Optional<Identifier> binding = binding(slot);
        if (binding.isEmpty()) {
            return Component.translatable("tooltip.wayward_realms_enchanting.empty");
        }
        var level = Minecraft.getInstance().level;
        if (level != null) {
            var enchantment = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).get(binding.orElseThrow());
            if (enchantment.isPresent()) {
                var holder = enchantment.orElseThrow();
                return Enchantment.getFullname(holder, Math.max(1, stack.getEnchantments().getLevel(holder)));
            }
        }
        return Component.literal(binding.orElseThrow().toString());
    }
}
