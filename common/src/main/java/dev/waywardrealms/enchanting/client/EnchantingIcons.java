package dev.waywardrealms.enchanting.client;

import dev.waywardrealms.enchanting.WaywardEnchanting;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

public final class EnchantingIcons {
    private EnchantingIcons() {
    }

    public static Identifier find(Identifier enchantment) {
        String path = enchantment.getNamespace().equals("minecraft") ? enchantment.getPath()
                : enchantment.getNamespace() + "/" + enchantment.getPath();
        Identifier icon = Identifier.fromNamespaceAndPath(WaywardEnchanting.MOD_ID, "textures/enchantment/" + path + ".png");
        return Minecraft.getInstance().getResourceManager().getResource(icon).isPresent() ? icon : null;
    }
}
