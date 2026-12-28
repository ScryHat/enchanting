package dev.waywardrealms.enchanting.client;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.Codec;
import dev.waywardrealms.enchanting.WaywardEnchanting;
import dev.waywardrealms.enchanting.data.EnchantingComponents;
import java.util.function.Predicate;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.properties.select.SelectItemModelProperty;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

public record EnchantmentSkillProperty() implements SelectItemModelProperty<Identifier> {
    public static final Identifier ID = Identifier.fromNamespaceAndPath(WaywardEnchanting.MOD_ID, "skill_enchantment");
    public static final Type<EnchantmentSkillProperty, Identifier> TYPE =
            Type.create(MapCodec.unit(new EnchantmentSkillProperty()), Identifier.CODEC);

    @Override
    public Identifier get(ItemStack stack, ClientLevel level, LivingEntity entity, int seed, ItemDisplayContext context) {
        var identity = stack.get(EnchantingComponents.SKILL_ENCHANTMENT);
        if (level == null) {
            return null;
        }
        return select(identity,
                id -> level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).get(id).isPresent(),
                id -> EnchantingIcons.find(id) != null);
    }

    static Identifier select(Identifier identity, Predicate<Identifier> knownEnchantment, Predicate<Identifier> hasIcon) {
        if (identity == null || !knownEnchantment.test(identity) || !hasIcon.test(identity)) {
            return null;
        }
        return identity;
    }

    @Override
    public Codec<Identifier> valueCodec() {
        return Identifier.CODEC;
    }

    @Override
    public Type<EnchantmentSkillProperty, Identifier> type() {
        return TYPE;
    }
}
