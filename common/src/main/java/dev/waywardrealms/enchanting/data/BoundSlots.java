package dev.waywardrealms.enchanting.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Optional;
import net.minecraft.resources.Identifier;

public record BoundSlots(Optional<Identifier> first, Optional<Identifier> second, Optional<Identifier> third) {
    public static final BoundSlots EMPTY = new BoundSlots(Optional.empty(), Optional.empty(), Optional.empty());
    public static final Codec<BoundSlots> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Identifier.CODEC.optionalFieldOf("first").forGetter(BoundSlots::first),
            Identifier.CODEC.optionalFieldOf("second").forGetter(BoundSlots::second),
            Identifier.CODEC.optionalFieldOf("third").forGetter(BoundSlots::third)
    ).apply(instance, BoundSlots::new));

    public Optional<Identifier> at(int slot) {
        return switch (slot) {
            case 0 -> first;
            case 1 -> second;
            case 2 -> third;
            default -> throw new IllegalArgumentException("Slot must be 0..2");
        };
    }

    public BoundSlots bind(int slot, Identifier enchantment) {
        if (at(slot).isPresent() && !at(slot).orElseThrow().equals(enchantment)) {
            throw new IllegalStateException("A bound enchantment cannot be replaced");
        }
        for (int i = 0; i < 3; i++) {
            if (i != slot && at(i).filter(enchantment::equals).isPresent()) {
                throw new IllegalStateException("An enchantment cannot occupy multiple slots");
            }
        }
        return new BoundSlots(slot == 0 ? Optional.of(enchantment) : first,
                slot == 1 ? Optional.of(enchantment) : second,
                slot == 2 ? Optional.of(enchantment) : third);
    }

    public int used() {
        return (int) List.of(first, second, third).stream().filter(Optional::isPresent).count();
    }
}
