package dev.waywardrealms.enchanting;

import dev.waywardrealms.enchanting.data.BoundSlots;
import dev.waywardrealms.enchanting.data.EnchantingComponents;
import dev.waywardrealms.enchanting.data.EnchantingRules;
import dev.waywardrealms.enchanting.data.EquipmentAccess;
import dev.waywardrealms.enchanting.data.EquipmentCapacity;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

public final class EnchantingService {
    private static final java.util.Set<Identifier> WARNED_MISSING = java.util.concurrent.ConcurrentHashMap.newKeySet();
    public enum Status {
        READY, INVALID_ITEM, INVALID_SLOT, UNKNOWN_ENCHANTMENT, BOUND_SLOT, INCOMPATIBLE,
        MAX_TIER, LOCKED, INSUFFICIENT_LEVELS, INSUFFICIENT_MATERIALS
    }

    public record Offer(Status status, int targetTier, int levels, Map<Identifier, Integer> materials,
            List<Component> unmetRequirements) {
        public Offer {
            materials = Map.copyOf(materials);
            unmetRequirements = List.copyOf(unmetRequirements);
        }

        public boolean selectable() {
            return status == Status.READY || status == Status.INSUFFICIENT_LEVELS
                    || status == Status.INSUFFICIENT_MATERIALS;
        }
    }

    private EnchantingService() {
    }

    public static List<Holder.Reference<Enchantment>> catalog(ServerPlayer player, ItemStack equipment) {
        if (!EquipmentAccess.canEnchant(equipment)) {
            return List.of();
        }
        return player.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).listElements()
                .filter(holder -> holder.value().canEnchant(equipment))
                .sorted(java.util.Comparator.comparing(holder -> holder.key().identifier().toString())).toList();
    }

    public static Offer quote(ServerPlayer player, ItemStack equipment, int slot, Identifier enchantmentId) {
        if (!EquipmentAccess.canEnchant(equipment)) {
            return invalid(Status.INVALID_ITEM);
        }
        if (slot < 0 || slot >= EquipmentCapacity.capacity(equipment)) {
            return invalid(Status.INVALID_SLOT);
        }
        var enchantment = player.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).get(enchantmentId);
        if (enchantment.isEmpty()) {
            return invalid(Status.UNKNOWN_ENCHANTMENT);
        }
        Holder<Enchantment> holder = enchantment.orElseThrow();
        BoundSlots slots = equipment.getOrDefault(EnchantingComponents.SLOTS, BoundSlots.EMPTY);
        if (slots.at(slot).filter(id -> !id.equals(enchantmentId)).isPresent()) {
            return invalid(Status.BOUND_SLOT);
        }
        for (int other = 0; other < 3; other++) {
            if (other != slot && slots.at(other).filter(enchantmentId::equals).isPresent()) {
                return invalid(Status.BOUND_SLOT);
            }
        }
        int existing = equipment.getEnchantments().getLevel(holder);
        if (existing > 0 && slots.at(slot).isEmpty()) {
            return invalid(Status.BOUND_SLOT);
        }
        if (!holder.value().canEnchant(equipment) || equipment.getEnchantments().keySet().stream()
                .anyMatch(other -> !other.equals(holder) && !Enchantment.areCompatible(other, holder))) {
            return invalid(Status.INCOMPATIBLE);
        }
        if (existing >= holder.value().getMaxLevel()) {
            return new Offer(Status.MAX_TIER, existing, 0, Map.of(), List.of());
        }
        int target = existing + 1;
        EnchantingRules.Costs costs = EnchantingRules.current().costs();
        int levels = costs.levelsFor(target);
        Map<Identifier, Integer> materials = new LinkedHashMap<>();
        addCost(materials, costs.material(), costs.countPerTier(), target);
        addCost(materials, costs.additionalMaterial(), costs.additionalCountPerTier(), target);
        List<Component> missing = unmet(player, holder, enchantmentId, target);
        Status status = !missing.isEmpty() ? Status.LOCKED
                : !player.isCreative() && player.experienceLevel < levels ? Status.INSUFFICIENT_LEVELS
                : !player.isCreative() && materials.entrySet().stream().anyMatch(
                        cost -> inventoryCount(player, cost.getKey()) < cost.getValue())
                        ? Status.INSUFFICIENT_MATERIALS : Status.READY;
        return new Offer(status, target, levels, materials, missing);
    }

    public static Offer apply(ServerPlayer player, ItemStack equipment, int slot, Identifier enchantmentId) {
        Offer offer = quote(player, equipment, slot, enchantmentId);
        if (offer.status() != Status.READY) {
            return offer;
        }
        var holder = player.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).get(enchantmentId).orElseThrow();
        BoundSlots bindings = equipment.getOrDefault(EnchantingComponents.SLOTS, BoundSlots.EMPTY).bind(slot, enchantmentId);
        if (!player.isCreative()) {
            player.giveExperienceLevels(-offer.levels());
            for (var cost : offer.materials().entrySet()) {
                int remaining = cost.getValue();
                for (int i = 0; i < 36 && remaining > 0; i++) {
                    ItemStack stack = player.getInventory().getItem(i);
                    if (stack.is(net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(cost.getKey()))) {
                        int taken = Math.min(remaining, stack.getCount());
                        stack.shrink(taken);
                        remaining -= taken;
                    }
                }
            }
        }
        equipment.set(EnchantingComponents.CAPACITY, EquipmentCapacity.capacity(equipment));
        equipment.set(EnchantingComponents.SLOTS, bindings);
        EnchantmentHelper.updateEnchantments(equipment, mutable -> mutable.set(holder, offer.targetTier()));
        player.getInventory().setChanged();
        return offer;
    }

    private static List<Component> unmet(ServerPlayer player, Holder<Enchantment> enchantment,
            Identifier id, int target) {
        Map<Identifier, Component> missing = new LinkedHashMap<>();
        var server = player.level().getServer();
        for (EnchantingRules.UnlockRule rule : EnchantingRules.current().unlocks()) {
            if (target < rule.minTier() || rule.enchantments().stream().noneMatch(selector -> selector.equals("*")
                    || selector.equals(id.toString()) || selector.startsWith("#")
                    && enchantment.is(TagKey.create(Registries.ENCHANTMENT, Identifier.parse(selector.substring(1)))))) {
                continue;
            }
            for (Identifier advancementId : rule.advancements()) {
                var advancement = server.getAdvancements().get(advancementId);
                if (advancement == null && WARNED_MISSING.add(advancementId)) {
                    System.getLogger(WaywardEnchanting.MOD_ID).log(System.Logger.Level.WARNING,
                            "Missing advancement " + advancementId + "; matching enchantments remain locked");
                }
                if (advancement == null || !player.getAdvancements().getOrStartProgress(advancement).isDone()) {
                    Component title = advancement == null ? Component.literal(advancementId.toString())
                            : advancement.value().display().map(display -> display.getTitle())
                                    .orElseGet(() -> Component.literal(advancementId.toString()));
                    missing.putIfAbsent(advancementId, title);
                }
            }
        }
        return new ArrayList<>(missing.values());
    }

    private static int inventoryCount(ServerPlayer player, Identifier item) {
        int count = 0;
        for (int i = 0; i < 36; i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.is(net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(item))) {
                count += stack.getCount();
            }
        }
        return count;
    }

    private static void addCost(Map<Identifier, Integer> costs, Optional<Identifier> material, int count, int tier) {
        if (count > 0) {
            material.ifPresent(item -> costs.merge(item, Math.multiplyExact(count, tier), Math::addExact));
        }
    }

    private static Offer invalid(Status status) {
        return new Offer(status, 0, 0, Map.of(), List.of());
    }
}
