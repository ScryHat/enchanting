package dev.waywardrealms.enchanting.menu;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.waywardrealms.enchanting.EnchantingService;
import dev.waywardrealms.enchanting.WaywardEnchanting;
import java.util.List;
import java.util.Optional;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record MenuState(int containerId, int activeSlot, Optional<Identifier> preview, List<Choice> choices)
        implements CustomPacketPayload {
    public static final Type<MenuState> TYPE = new Type<>(
            Identifier.fromNamespaceAndPath(WaywardEnchanting.MOD_ID, "menu_state"));
    private static final Codec<EnchantingService.Offer> OFFER_CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.intRange(0, EnchantingService.Status.values().length - 1)
                    .xmap(index -> EnchantingService.Status.values()[index], Enum::ordinal)
                    .fieldOf("status").forGetter(EnchantingService.Offer::status),
            Codec.INT.fieldOf("tier").forGetter(EnchantingService.Offer::targetTier),
            Codec.INT.fieldOf("levels").forGetter(EnchantingService.Offer::levels),
            Codec.unboundedMap(Identifier.CODEC, Codec.INT).fieldOf("materials").forGetter(EnchantingService.Offer::materials),
            ComponentSerialization.CODEC.listOf().fieldOf("requires").forGetter(EnchantingService.Offer::unmetRequirements)
    ).apply(instance, EnchantingService.Offer::new));
    public static final Codec<MenuState> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.INT.fieldOf("container").forGetter(MenuState::containerId),
            Codec.intRange(0, 2).fieldOf("slot").forGetter(MenuState::activeSlot),
            Identifier.CODEC.optionalFieldOf("preview").forGetter(MenuState::preview),
            Choice.CODEC.listOf().fieldOf("choices").forGetter(MenuState::choices)
    ).apply(instance, MenuState::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, MenuState> STREAM_CODEC =
            ByteBufCodecs.fromCodecWithRegistries(CODEC);

    public MenuState {
        choices = List.copyOf(choices);
    }

    public record Choice(Identifier enchantment, EnchantingService.Offer offer) {
        public static final Codec<Choice> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Identifier.CODEC.fieldOf("enchantment").forGetter(Choice::enchantment),
                OFFER_CODEC.fieldOf("offer").forGetter(Choice::offer)
        ).apply(instance, Choice::new));
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
