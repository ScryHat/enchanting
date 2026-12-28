package dev.waywardrealms.enchanting;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.anyInt;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import com.mojang.serialization.Lifecycle;
import dev.waywardrealms.enchanting.data.BoundSlots;
import dev.waywardrealms.enchanting.data.EnchantingComponents;
import dev.waywardrealms.enchanting.data.EnchantingRules;
import dev.waywardrealms.enchanting.data.EquipmentAccess;
import dev.waywardrealms.enchanting.data.EquipmentCapacity;
import dev.waywardrealms.enchanting.menu.WaywardEnchantingMenu;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.SharedConstants;
import net.minecraft.core.HolderSet;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.ServerAdvancementManager;
import net.minecraft.server.Bootstrap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.EntityEquipment;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.enchantment.Enchantment;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class EquipmentAccessTest {
    private static final Identifier SHARPNESS = Identifier.withDefaultNamespace("sharpness");
    private static Registry<Enchantment> enchantments;
    private ServerPlayer player;
    private ItemStack sword;
    private ItemStack lapis;

    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        BuiltInRegistries.DATA_COMPONENT_INITIALIZERS.build(VanillaRegistries.createLookup())
                .forEach(pending -> pending.apply());
        var registry = new MappedRegistry<>(Registries.ENCHANTMENT, Lifecycle.stable());
        var definition = Enchantment.definition(HolderSet.direct(Items.IRON_SWORD.builtInRegistryHolder()),
                1, 5, Enchantment.constantCost(1), Enchantment.constantCost(20), 1, EquipmentSlotGroup.MAINHAND);
        Registry.register(registry, SHARPNESS, Enchantment.enchantment(definition).build(SHARPNESS));
        enchantments = registry.freeze();
    }

    @BeforeEach
    void setup() {
        player = mock(ServerPlayer.class);
        when(player.registryAccess()).thenReturn(new RegistryAccess.ImmutableRegistryAccess(List.of(enchantments)));
        when(player.level()).thenReturn(mock(ServerLevel.class));
        player.experienceLevel = 10;
        doAnswer(call -> {
            player.experienceLevel += call.<Integer>getArgument(0);
            return null;
        }).when(player).giveExperienceLevels(anyInt());
        var inventory = mock(Inventory.class);
        when(player.getInventory()).thenReturn(inventory);
        lapis = new ItemStack(Items.LAPIS_LAZULI, 5);
        when(inventory.getItem(anyInt())).thenReturn(ItemStack.EMPTY);
        when(inventory.getItem(0)).thenReturn(lapis);
        sword = new ItemStack(Items.IRON_SWORD);
        sword.set(EnchantingComponents.CAPACITY, 3);
    }

    @AfterEach
    void resetRules() {
        EnchantingRules.reload(mock(ResourceManager.class));
    }

    private void settings(String costs) {
        var manager = mock(ResourceManager.class);
        var resource = new Resource(mock(PackResources.class), () -> new ByteArrayInputStream(
                ("{\"costs\":{" + costs + "}}").getBytes(StandardCharsets.UTF_8)));
        when(manager.getResource(EnchantingRules.SETTINGS)).thenReturn(Optional.of(resource));
        EnchantingRules.reload(manager);
    }

    private CompoundTag state() {
        var state = new CompoundTag();
        state.putInt("version", 1);
        state.putString("base", "minecraft:iron_sword");
        state.putString("gear", "wr:iron");
        state.putString("kind", "melee");
        state.putInt("tier", 2);
        state.putBoolean("locked", false);
        state.put("explicit", new ListTag());
        return state;
    }

    private void mark(CompoundTag state) {
        var custom = new CompoundTag();
        custom.putString("unrelated", "preserve");
        custom.put("wr_equipment", state);
        sword.set(DataComponents.CUSTOM_DATA, CustomData.of(custom));
    }

    @ParameterizedTest
    @ValueSource(strings = {"locked", "artifact", "version", "tier", "base", "gear", "locked_type",
            "no_locked", "explicit", "roll", "unique", "signature", "implicit", "kind", "not_compound"})
    void staleReadyQuoteCannotChargeOrAlterRestrictedEquipment(String issue) throws Exception {
        var data = state();
        mark(data);
        assertEquals(EnchantingService.Status.READY, EnchantingService.quote(player, sword, 1, SHARPNESS).status());
        switch (issue) {
            case "locked" -> data.putBoolean("locked", true);
            case "artifact" -> data.putString("kind", "artifact");
            case "version" -> data.putInt("version", 99);
            case "tier" -> data.putInt("tier", 6);
            case "base" -> data.putString("base", "minecraft:diamond_sword");
            case "gear" -> data.putString("gear", "bad id");
            case "locked_type" -> data.putInt("locked", 0);
            case "no_locked" -> data.remove("locked");
            case "explicit" -> data.remove("explicit");
            case "roll" -> data.getListOrEmpty("explicit").add(new CompoundTag());
            case "unique" -> data.putString("unique", "wr:sentinel");
            case "signature" -> data.put("signature", new CompoundTag());
            case "implicit" -> data.putString("implicit", "invalid");
            case "kind" -> data.putString("kind", "unknown");
        }
        mark(data);
        if (issue.equals("not_compound")) {
            sword.set(DataComponents.CUSTOM_DATA, CustomData.of(TagParser.parseCompoundFully("{wr_equipment:0}")));
        }
        var before = sword.copy();
        assertFalse(EquipmentAccess.canEnchant(sword));
        assertTrue(EnchantingService.catalog(player, sword).isEmpty());
        assertEquals(EnchantingService.Status.INVALID_ITEM, EnchantingService.quote(player, sword, 1, SHARPNESS).status());
        assertEquals(EnchantingService.Status.INVALID_ITEM, EnchantingService.apply(player, sword, 1, SHARPNESS).status());
        assertTrue(ItemStack.matches(before, sword));
        assertEquals(10, player.experienceLevel);
        assertEquals(5, lapis.getCount());
    }

    @Test
    void jewellerAddsOneSlotAtATimeWithoutChangingBindingsOrGear() {
        sword.remove(EnchantingComponents.CAPACITY);
        var unmarked = sword.copy();
        assertTrue(EquipmentCapacity.canAddSlot(sword));
        assertTrue(ItemStack.matches(unmarked, sword));
        assertTrue(EquipmentCapacity.tryAddSlot(sword));
        assertEquals(2, EquipmentCapacity.capacity(sword));

        var data = state();
        data.putBoolean("reinforced", true);
        mark(data);
        assertEquals(EnchantingService.Status.READY, EnchantingService.apply(player, sword, 1, SHARPNESS).status());
        var expected = sword.copy();
        expected.set(EnchantingComponents.CAPACITY, 3);
        assertTrue(EquipmentCapacity.tryAddSlot(sword));
        assertTrue(ItemStack.matches(expected, sword));
        assertFalse(EquipmentCapacity.canAddSlot(sword));
        assertFalse(EquipmentCapacity.tryAddSlot(sword));
        assertTrue(ItemStack.matches(expected, sword));
    }

    @Test
    void jewellerRechecksLocksAndRejectsIneligibleStacksWithoutMutation() {
        sword.set(EnchantingComponents.CAPACITY, 1);
        var data = state();
        mark(data);
        assertTrue(EquipmentCapacity.canAddSlot(sword));
        data.putBoolean("locked", true);
        mark(data);
        var locked = sword.copy();
        data.putBoolean("locked", false);
        data.putString("kind", "artifact");
        mark(data);
        var stacked = new ItemStack(Items.IRON_SWORD, 2);
        for (var input : List.of(locked, sword, stacked, ItemStack.EMPTY, lapis.copyWithCount(1))) {
            var before = input.copy();
            assertFalse(EquipmentCapacity.canAddSlot(input));
            assertFalse(EquipmentCapacity.tryAddSlot(input));
            assertTrue(ItemStack.matches(before, input));
        }
    }

    @Test
    void flatLevelsOverrideOnlyXpAndPreserveTheBindingDuringAnUpgrade() throws Exception {
        settings("\"fixed_levels\":3,\"levels_per_tier\":7");
        var data = state();
        data.getListOrEmpty("explicit").add(TagParser.parseCompoundFully(
                "{family:'wr:vitality',id:'wr:vitality_2',tier:2,value:3}"));
        mark(data);
        var custom = sword.get(DataComponents.CUSTOM_DATA);
        for (int tier = 1; tier <= 2; tier++) {
            var offer = EnchantingService.apply(player, sword, 1, SHARPNESS);
            assertEquals(EnchantingService.Status.READY, offer.status());
            assertEquals(3, offer.levels());
            assertEquals(tier, sword.getEnchantments().getLevel(enchantments.get(SHARPNESS).orElseThrow()));
            assertEquals(3, sword.get(EnchantingComponents.CAPACITY));
            assertEquals(BoundSlots.EMPTY.bind(1, SHARPNESS), sword.get(EnchantingComponents.SLOTS));
            assertEquals(custom, sword.get(DataComponents.CUSTOM_DATA));
        }
        assertEquals(4, player.experienceLevel);
        assertEquals(2, lapis.getCount());
        assertEquals(EnchantingService.Status.BOUND_SLOT, EnchantingService.quote(player, sword, 0, SHARPNESS).status());
    }

    @Test
    void standaloneUpgradeRechecksBothPaymentsWithoutMutation() {
        settings("\"levels_per_tier\":2");
        assertEquals(2, EnchantingService.apply(player, sword, 1, SHARPNESS).levels());
        assertFalse(sword.has(DataComponents.CUSTOM_DATA));
        var before = sword.copy();
        var quote = EnchantingService.quote(player, sword, 1, SHARPNESS);
        assertEquals(EnchantingService.Status.READY, quote.status());
        assertEquals(4, quote.levels());
        player.experienceLevel = 3;
        assertEquals(EnchantingService.Status.INSUFFICIENT_LEVELS,
                EnchantingService.apply(player, sword, 1, SHARPNESS).status());
        assertEquals(3, player.experienceLevel);
        assertEquals(4, lapis.getCount());
        player.experienceLevel = 4;
        lapis.setCount(1);
        assertEquals(EnchantingService.Status.INSUFFICIENT_MATERIALS,
                EnchantingService.apply(player, sword, 1, SHARPNESS).status());
        assertEquals(4, player.experienceLevel);
        assertEquals(1, lapis.getCount());
        assertTrue(ItemStack.matches(before, sword));
    }

    @Test
    void creativeCannotBypassReloadedAdvancementGate() {
        when(player.isCreative()).thenReturn(true);
        assertEquals(EnchantingService.Status.READY, EnchantingService.quote(player, sword, 0, SHARPNESS).status());
        var server = mock(MinecraftServer.class);
        when(player.level().getServer()).thenReturn(server);
        when(server.getAdvancements()).thenReturn(mock(ServerAdvancementManager.class));
        var manager = mock(ResourceManager.class);
        var rule = new Resource(mock(PackResources.class), () -> new ByteArrayInputStream(
                "{\"enchantments\":[\"minecraft:sharpness\"],\"advancements\":[\"wr:missing\"]}"
                        .getBytes(StandardCharsets.UTF_8)));
        when(manager.listResources(org.mockito.Mockito.eq("wayward_enchanting/enchantment_requirements"),
                org.mockito.Mockito.any())).thenReturn(Map.of(Identifier.parse("wr:gate.json"), rule));
        EnchantingRules.reload(manager);
        var before = sword.copy();
        assertEquals(EnchantingService.Status.LOCKED, EnchantingService.apply(player, sword, 0, SHARPNESS).status());
        assertTrue(ItemStack.matches(before, sword));
    }

    @Test
    void menuRejectsPriceChangesAndLocksBetweenPreviewAndConfirmation() {
        var inventory = new Inventory(player, new EntityEquipment());
        var menu = new WaywardEnchantingMenu(1, inventory);
        WaywardEnchantingMenu.setSender((owner, state) -> {});
        var slot = menu.getSlot(0);
        assertTrue(slot.mayPlace(sword));
        slot.set(sword);
        assertTrue(menu.clickMenuButton(player, WaywardEnchantingMenu.CHOOSE_BASE));
        settings("\"fixed_levels\":3");
        assertFalse(menu.clickMenuButton(player, WaywardEnchantingMenu.CONFIRM));
        var locked = state();
        locked.putBoolean("locked", true);
        mark(locked);
        assertFalse(slot.mayPlace(sword));
        assertFalse(menu.clickMenuButton(player, WaywardEnchantingMenu.CONFIRM));
        assertFalse(menu.clickMenuButton(player, WaywardEnchantingMenu.CHOOSE_BASE));
        assertFalse(sword.has(EnchantingComponents.SLOTS));
        assertEquals(3, sword.get(EnchantingComponents.CAPACITY));
        assertEquals(10, player.experienceLevel);
        assertEquals(5, lapis.getCount());
        mark(state());
        assertFalse(menu.clickMenuButton(player, WaywardEnchantingMenu.CONFIRM));
        assertTrue(menu.clickMenuButton(player, WaywardEnchantingMenu.CHOOSE_BASE));
        assertTrue(menu.clickMenuButton(player, WaywardEnchantingMenu.CONFIRM));
        assertTrue(menu.clickMenuButton(player, 0));
        assertTrue(menu.clickMenuButton(player, WaywardEnchantingMenu.CONFIRM));
        assertEquals(4, player.experienceLevel);
        assertEquals(2, lapis.getCount());
        assertEquals(3, sword.get(EnchantingComponents.CAPACITY));
        assertEquals(2, sword.getEnchantments().getLevel(enchantments.get(SHARPNESS).orElseThrow()));
    }

    @Test
    void invalidFixedCostsDoNotReplaceThePreviousSettings() {
        settings("\"fixed_levels\":0");
        for (String value : List.of("-1", "1001", "\"3\"", "null", "1.5")) {
            assertThrows(RuntimeException.class, () -> settings("\"fixed_levels\":" + value));
            assertEquals(0, EnchantingRules.current().costs().levelsFor(5));
        }
    }
}
