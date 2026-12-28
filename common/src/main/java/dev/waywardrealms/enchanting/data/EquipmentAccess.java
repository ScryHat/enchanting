package dev.waywardrealms.enchanting.data;

import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.ByteTag;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

/** Read-only boundary for Core's wr_equipment v1 wire format. Unmarked stacks need no Core installation. */
public final class EquipmentAccess {
    private static final Set<String> KINDS = Set.of("armor", "robe", "melee", "magic", "shield");

    private EquipmentAccess() {
    }

    public static boolean canEnchant(ItemStack stack) {
        if (!EquipmentCapacity.eligible(stack)) {
            return false;
        }
        var custom = stack.get(DataComponents.CUSTOM_DATA);
        if (custom == null) {
            return true;
        }
        var state = custom.copyTag().get("wr_equipment");
        return state == null || state instanceof CompoundTag data
                && permits(data, BuiltInRegistries.ITEM.getKey(stack.getItem()));
    }

    private static boolean permits(CompoundTag data, Identifier base) {
        if (!IntTag.valueOf(1).equals(data.get("version")) || !ByteTag.ZERO.equals(data.get("locked"))
                || !KINDS.contains(data.getStringOr("kind", ""))
                || !base.toString().equals(data.getStringOr("base", "")) || !hasId(data, "gear")
                || !(data.get("tier") instanceof IntTag tier) || tier.value() < 1 || tier.value() > 5
                || !(data.get("explicit") instanceof ListTag rolls) || rolls.size() > 2) {
            return false;
        }
        if (data.contains("implicit") && !validRoll(data.get("implicit"), tier.value())) {
            return false;
        }
        if ((data.contains("unique") || data.contains("signature"))
                && (!hasId(data, "unique") || !validRoll(data.get("signature"), tier.value()) || rolls.size() != 2)) {
            return false;
        }
        Set<String> families = new HashSet<>();
        for (Tag roll : rolls) {
            if (!(roll instanceof CompoundTag explicit) || !validRoll(explicit, tier.value())
                    || !families.add(explicit.getStringOr("family", ""))) {
                return false;
            }
        }
        return true;
    }

    private static boolean validRoll(Tag tag, int maxTier) {
        return tag instanceof CompoundTag roll && hasId(roll, "family") && hasId(roll, "id")
                && roll.get("tier") instanceof IntTag tier && tier.value() >= 1 && tier.value() <= maxTier
                && roll.get("value") instanceof IntTag;
    }

    private static boolean hasId(CompoundTag data, String key) {
        String value = data.getStringOr(key, "");
        int colon = value.indexOf(':');
        return colon > 0 && colon < value.length() - 1 && Identifier.tryParse(value) != null;
    }
}
