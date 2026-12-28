package dev.waywardrealms.enchanting.client;

import dev.waywardrealms.enchanting.menu.MenuState;
import dev.waywardrealms.enchanting.menu.WaywardEnchantingMenu;
import net.minecraft.client.Minecraft;

public final class EnchantingClient {
    private EnchantingClient() {
    }

    public static void receive(MenuState state) {
        Minecraft client = Minecraft.getInstance();
        client.execute(() -> {
            if (client.player != null && client.player.containerMenu instanceof WaywardEnchantingMenu menu) {
                menu.receive(state);
            }
        });
    }
}
