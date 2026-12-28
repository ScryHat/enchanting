package dev.waywardrealms.enchanting.item;

import dev.waywardrealms.enchanting.data.EnchantingComponents;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

public final class EnchantmentSkillItem extends Item {
    public EnchantmentSkillItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
            Consumer<Component> tooltip, TooltipFlag flag) {
        if (!display.shows(EnchantingComponents.SKILL_ENCHANTMENT)) {
            return;
        }
        var identity = stack.get(EnchantingComponents.SKILL_ENCHANTMENT);
        if (identity == null) {
            tooltip.accept(Component.translatable("tooltip.wayward_realms_enchanting.skill_blank")
                    .withStyle(ChatFormatting.GRAY));
            return;
        }
        var registries = context.registries();
        Component description = registries == null ? null : registries.lookupOrThrow(Registries.ENCHANTMENT)
                .get(ResourceKey.create(Registries.ENCHANTMENT, identity))
                .map(holder -> holder.value().description()).orElse(null);
        tooltip.accept((description == null
                ? Component.translatable("tooltip.wayward_realms_enchanting.skill_unknown", identity.toString())
                : Component.translatable("tooltip.wayward_realms_enchanting.skill_identity", description))
                .withStyle(ChatFormatting.GRAY));
    }
}
