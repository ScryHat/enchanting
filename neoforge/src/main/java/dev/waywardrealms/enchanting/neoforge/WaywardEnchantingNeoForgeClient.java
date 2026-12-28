package dev.waywardrealms.enchanting.neoforge;

import dev.waywardrealms.enchanting.WaywardEnchanting;
import dev.waywardrealms.enchanting.client.EnchantingClient;
import dev.waywardrealms.enchanting.client.EnchantmentSkillProperty;
import dev.waywardrealms.enchanting.client.WaywardEnchantingScreen;
import dev.waywardrealms.enchanting.client.SlotsClientTooltip;
import dev.waywardrealms.enchanting.data.SlotsTooltip;
import dev.waywardrealms.enchanting.menu.EnchantingMenus;
import dev.waywardrealms.enchanting.menu.MenuState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.event.RegisterSelectItemModelPropertyEvent;
import net.neoforged.neoforge.client.event.RegisterClientTooltipComponentFactoriesEvent;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;

@EventBusSubscriber(modid = WaywardEnchanting.MOD_ID, value = Dist.CLIENT)
public final class WaywardEnchantingNeoForgeClient {
    private WaywardEnchantingNeoForgeClient() {
    }

    @SubscribeEvent
    public static void itemProperties(RegisterSelectItemModelPropertyEvent event) {
        event.register(EnchantmentSkillProperty.ID, EnchantmentSkillProperty.TYPE);
    }

    @SubscribeEvent
    public static void screens(RegisterMenuScreensEvent event) {
        event.register(EnchantingMenus.ENCHANTING, WaywardEnchantingScreen::new);
    }

    @SubscribeEvent
    public static void packets(RegisterClientPayloadHandlersEvent event) {
        event.register(MenuState.TYPE, (state, context) -> EnchantingClient.receive(state));
    }

    @SubscribeEvent
    public static void tooltips(RegisterClientTooltipComponentFactoriesEvent event) {
        event.register(SlotsTooltip.class, SlotsClientTooltip::new);
    }
}
