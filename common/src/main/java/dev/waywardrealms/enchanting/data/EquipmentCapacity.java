package dev.waywardrealms.enchanting.data;

import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

public final class EquipmentCapacity {
    private EquipmentCapacity() {
    }

    public static boolean eligible(ItemStack stack) {
        return !stack.isEmpty() && stack.has(DataComponents.ENCHANTABLE);
    }

    public static int capacity(ItemStack stack) {
        return stack.getOrDefault(EnchantingComponents.CAPACITY, 1);
    }

    public static boolean canAddSlot(ItemStack stack) {
        int current = capacity(stack);
        return stack.getCount() == 1 && current >= 1 && current < 3 && EquipmentAccess.canEnchant(stack);
    }

    /** Recheck the caller's working copy. The Artificer owns payment and committing the result. */
    public static boolean tryAddSlot(ItemStack stack) {
        if (!canAddSlot(stack)) {
            return false;
        }
        stack.set(EnchantingComponents.CAPACITY, capacity(stack) + 1);
        return true;
    }

    public static void onCraft(ServerPlayer player, ItemStack result, List<ItemStack> ingredients) {
        if (!eligible(result) || result.has(EnchantingComponents.CAPACITY) || result.has(EnchantingComponents.SLOTS)) {
            return;
        }
        List<ItemStack> inputs = ingredients.stream().filter(stack -> !stack.isEmpty()).toList();
        if (inputs.size() == 2 && inputs.stream().allMatch(stack -> stack.is(result.getItem())
                && stack.has(EnchantingComponents.CAPACITY))) {
            result.set(EnchantingComponents.CAPACITY,
                    inputs.stream().mapToInt(EquipmentCapacity::capacity).min().orElseThrow());
            return;
        }
        EnchantingRules.current().weightsFor(BuiltInRegistries.ITEM.getKey(result.getItem())).ifPresent(weights -> {
            int roll = player.getRandom().nextInt(weights.one() + weights.two() + weights.three());
            result.set(EnchantingComponents.CAPACITY, weights.capacityForRoll(roll));
        });
    }
}
