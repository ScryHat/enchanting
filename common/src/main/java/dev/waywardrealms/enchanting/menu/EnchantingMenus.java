package dev.waywardrealms.enchanting.menu;

import dev.waywardrealms.enchanting.WaywardEnchanting;
import java.util.function.BiConsumer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.MenuType;

public final class EnchantingMenus {
    public static final Identifier ID = Identifier.fromNamespaceAndPath(WaywardEnchanting.MOD_ID, "enchanting");
    public static MenuType<WaywardEnchantingMenu> ENCHANTING;

    private EnchantingMenus() {
    }

    public static void register(BiConsumer<Identifier, MenuType<?>> registry, MenuType<WaywardEnchantingMenu> type) {
        ENCHANTING = type;
        registry.accept(ID, ENCHANTING);
    }
}
