package dev.waywardrealms.enchanting.item;

import dev.waywardrealms.enchanting.WaywardEnchanting;
import java.util.function.BiConsumer;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;

public final class EnchantingItems {
    public static final Identifier ENCHANTMENT_SKILL_ID =
            Identifier.fromNamespaceAndPath(WaywardEnchanting.MOD_ID, "enchantment_skill");
    public static Item ENCHANTMENT_SKILL;

    private EnchantingItems() {
    }

    public static void register(BiConsumer<Identifier, Item> registry) {
        ENCHANTMENT_SKILL = new EnchantmentSkillItem(new Item.Properties()
                .setId(ResourceKey.create(Registries.ITEM, ENCHANTMENT_SKILL_ID)));
        registry.accept(ENCHANTMENT_SKILL_ID, ENCHANTMENT_SKILL);
    }
}
