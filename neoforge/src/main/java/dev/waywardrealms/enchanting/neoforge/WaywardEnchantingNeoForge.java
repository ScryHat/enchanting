package dev.waywardrealms.enchanting.neoforge;

import dev.waywardrealms.enchanting.WaywardEnchanting;
import dev.waywardrealms.enchanting.data.EnchantingComponents;
import dev.waywardrealms.enchanting.data.EnchantingRules;
import dev.waywardrealms.enchanting.item.EnchantingItems;
import dev.waywardrealms.enchanting.menu.EnchantingMenus;
import dev.waywardrealms.enchanting.menu.MenuState;
import dev.waywardrealms.enchanting.menu.WaywardEnchantingMenu;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AddServerReloadListenersEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

@Mod(WaywardEnchanting.MOD_ID)
public final class WaywardEnchantingNeoForge {
    public WaywardEnchantingNeoForge(IEventBus modBus) {
        modBus.addListener(this::register);
        modBus.addListener(this::network);
        NeoForge.EVENT_BUS.addListener(this::reload);
        WaywardEnchantingMenu.setSender(PacketDistributor::sendToPlayer);
        WaywardEnchanting.initialize();
    }

    private void register(RegisterEvent event) {
        event.register(Registries.ITEM, registry -> EnchantingItems.register(registry::register));
        event.register(Registries.DATA_COMPONENT_TYPE, registry -> EnchantingComponents.register(registry::register));
        event.register(Registries.MENU, registry -> EnchantingMenus.register(registry::register,
                new MenuType<>(WaywardEnchantingMenu::new, FeatureFlags.VANILLA_SET)));
    }

    private void reload(AddServerReloadListenersEvent event) {
        event.addListener(EnchantingRules.SETTINGS, (ResourceManagerReloadListener) EnchantingRules::reload);
    }

    private void network(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(MenuState.TYPE, MenuState.STREAM_CODEC);
    }
}
