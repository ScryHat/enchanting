package dev.waywardrealms.enchanting.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import com.google.gson.JsonPrimitive;
import com.mojang.serialization.JsonOps;
import io.netty.buffer.Unpooled;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class SkillEnchantmentTest {
    @ParameterizedTest
    @ValueSource(strings = {"minecraft:sharpness", "example:unknown"})
    void identitySurvivesPersistenceAndNetworkSynchronization(String value) {
        var identity = Identifier.parse(value);
        var component = EnchantingComponents.SKILL_ENCHANTMENT;
        var encoded = component.codecOrThrow().encodeStart(JsonOps.INSTANCE, identity).getOrThrow();
        assertEquals(new JsonPrimitive(value), encoded);
        assertEquals(identity, component.codecOrThrow().parse(JsonOps.INSTANCE, encoded).getOrThrow());
        var buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), RegistryAccess.EMPTY);
        try {
            component.streamCodec().encode(buffer, identity);
            assertEquals(identity, component.streamCodec().decode(buffer));
            assertEquals(0, buffer.readableBytes());
        } finally {
            buffer.release();
        }
    }
}
