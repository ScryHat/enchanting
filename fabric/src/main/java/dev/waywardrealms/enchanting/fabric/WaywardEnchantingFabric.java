package dev.waywardrealms.enchanting.fabric;

import dev.waywardrealms.enchanting.WaywardEnchanting;
import dev.waywardrealms.enchanting.data.EnchantingComponents;
import dev.waywardrealms.enchanting.data.EnchantingRules;
import dev.waywardrealms.enchanting.item.EnchantingItems;
import dev.waywardrealms.enchanting.menu.EnchantingMenus;
import dev.waywardrealms.enchanting.menu.MenuState;
import dev.waywardrealms.enchanting.menu.WaywardEnchantingMenu;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.SimpleSynchronousResourceReloadListener;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;

public final class WaywardEnchantingFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        EnchantingComponents.register((id, type) -> Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, id, type));
        EnchantingItems.register((id, item) -> Registry.register(BuiltInRegistries.ITEM, id, item));
        EnchantingMenus.register((id, type) -> Registry.register(BuiltInRegistries.MENU, id, type),
                new MenuType<>(WaywardEnchantingMenu::new, FeatureFlags.VANILLA_SET));
        PayloadTypeRegistry.clientboundPlay().register(MenuState.TYPE, MenuState.STREAM_CODEC);
        WaywardEnchantingMenu.setSender(ServerPlayNetworking::send);
        ResourceManagerHelper.get(PackType.SERVER_DATA).registerReloadListener(new SimpleSynchronousResourceReloadListener() {
            @Override
            public Identifier getFabricId() {
                return EnchantingRules.SETTINGS;
            }

            @Override
            public void onResourceManagerReload(ResourceManager manager) {
                EnchantingRules.reload(manager);
            }
        });
        WaywardEnchanting.initialize();
    }
}
