package dev.waywardrealms.enchanting.data;

import com.mojang.serialization.Codec;
import dev.waywardrealms.enchanting.WaywardEnchanting;
import java.util.function.BiConsumer;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.Identifier;

public final class EnchantingComponents {
    public static final DataComponentType<Identifier> SKILL_ENCHANTMENT = DataComponentType.<Identifier>builder()
            .persistent(Identifier.CODEC).networkSynchronized(Identifier.STREAM_CODEC).build();
    public static final DataComponentType<Integer> CAPACITY = DataComponentType.<Integer>builder()
            .persistent(Codec.intRange(1, 3)).networkSynchronized(ByteBufCodecs.VAR_INT).build();
    public static final DataComponentType<BoundSlots> SLOTS = DataComponentType.<BoundSlots>builder()
            .persistent(BoundSlots.CODEC).build();

    private EnchantingComponents() {
    }

    public static void register(BiConsumer<Identifier, DataComponentType<?>> registry) {
        registry.accept(Identifier.fromNamespaceAndPath(WaywardEnchanting.MOD_ID, "skill_enchantment"), SKILL_ENCHANTMENT);
        registry.accept(Identifier.fromNamespaceAndPath(WaywardEnchanting.MOD_ID, "enchantment_capacity"), CAPACITY);
        registry.accept(Identifier.fromNamespaceAndPath(WaywardEnchanting.MOD_ID, "bound_slots"), SLOTS);
    }
}
