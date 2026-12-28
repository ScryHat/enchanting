package dev.waywardrealms.enchanting.fabric;

import dev.waywardrealms.enchanting.client.EnchantingClient;
import dev.waywardrealms.enchanting.client.EnchantmentSkillProperty;
import dev.waywardrealms.enchanting.fabric.mixin.SelectItemModelPropertiesAccessor;
import dev.waywardrealms.enchanting.client.WaywardEnchantingScreen;
import dev.waywardrealms.enchanting.client.SlotsClientTooltip;
import dev.waywardrealms.enchanting.data.SlotsTooltip;
import dev.waywardrealms.enchanting.menu.EnchantingMenus;
import dev.waywardrealms.enchanting.menu.MenuState;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.ClientTooltipComponentCallback;
import net.minecraft.client.gui.screens.MenuScreens;

public final class WaywardEnchantingFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        SelectItemModelPropertiesAccessor.enchanting$properties()
                .put(EnchantmentSkillProperty.ID, EnchantmentSkillProperty.TYPE);
        MenuScreens.register(EnchantingMenus.ENCHANTING, WaywardEnchantingScreen::new);
        ClientTooltipComponentCallback.EVENT.register(data -> data instanceof SlotsTooltip slots
                ? new SlotsClientTooltip(slots) : null);
        ClientPlayNetworking.registerGlobalReceiver(MenuState.TYPE,
                (state, context) -> EnchantingClient.receive(state));
    }
}
