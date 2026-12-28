package dev.waywardrealms.enchanting.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import net.minecraft.client.renderer.item.ItemModels;
import net.minecraft.client.resources.model.cuboid.CuboidModel;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class EnchantmentSkillModelsTest {
    private static final String ASSETS = "/assets/wayward_realms_enchanting/";

    @BeforeAll
    static void registerVanillaModelCodecs() {
        ItemModels.bootstrap();
    }

    @Test
    void nativeSelectorDecodesEveryLayeredModelAndBlankFallback() throws IOException {
        var model = json("items/enchantment_skill.json").getAsJsonObject("model");
        var selector = EnchantmentSkillProperty.TYPE.switchCodec().codec()
                .parse(JsonOps.INSTANCE, model).getOrThrow();
        assertTrue(selector.cases().stream().anyMatch(entry ->
                entry.values().contains(net.minecraft.resources.Identifier.withDefaultNamespace("sharpness"))));
        ItemModels.CODEC.parse(JsonOps.INSTANCE, model.get("fallback")).getOrThrow();
        cuboid("enchantment_skill");
        for (var entry : model.getAsJsonArray("cases")) {
            var layers = entry.getAsJsonObject().getAsJsonObject("model").getAsJsonArray("models");
            assertEquals(2, layers.size());
            assertEquals("wayward_realms_enchanting:item/enchantment_skill",
                    layers.get(0).getAsJsonObject().get("model").getAsString());
            String path = layers.get(1).getAsJsonObject().get("model").getAsString().split(":")[1];
            var overlay = json("models/" + path + ".json");
            String icon = overlay.getAsJsonObject("textures").get("icon").getAsString().split(":")[1];
            assertEquals("enchantment/" + entry.getAsJsonObject().get("when").getAsString().split(":")[1], icon);
            assertNotNull(getClass().getResource(ASSETS + "textures/" + icon + ".png"));
            cuboid(path.substring("item/".length()));
        }
    }

    @Test
    void overlayUsesSavedPlacementOnBothSidesWithoutStretchingTheBook() throws IOException {
        checkPlanes("enchantment_skill_overlay", 8, 11);
        checkPlanes("enchantment_skill_overlay_efficiency", 9, 10);
    }

    @Test
    void existingEnchantmentIconsAreIncludedInTheNativeItemAtlas() throws IOException {
        try (var stream = getClass().getResourceAsStream("/assets/minecraft/atlases/items.json")) {
            assertNotNull(stream);
            var atlas = JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8))
                    .getAsJsonObject();
            var source = atlas.getAsJsonArray("sources").get(0).getAsJsonObject();
            assertEquals("minecraft:directory", source.get("type").getAsString());
            assertEquals("enchantment", source.get("source").getAsString());
            assertEquals("enchantment/", source.get("prefix").getAsString());
        }
    }

    private void checkPlanes(String name, int x, int y) throws IOException {
        cuboid(name);
        var model = json("models/item/" + name + ".json");
        var elements = model.getAsJsonArray("elements");
        assertEquals(2, elements.size());
        for (var element : elements) {
            var plane = element.getAsJsonObject();
            var from = plane.getAsJsonArray("from");
            var to = plane.getAsJsonArray("to");
            assertEquals(x, from.get(0).getAsDouble() * 3, 0.0001);
            assertEquals(y, 48 - to.get(1).getAsDouble() * 3, 0.0001);
            assertEquals(23, (to.get(0).getAsDouble() - from.get(0).getAsDouble()) * 3, 0.0001);
            assertEquals(23, (to.get(1).getAsDouble() - from.get(1).getAsDouble()) * 3, 0.0001);
            assertTrue(model.getAsJsonObject("display").has("ground"));
            assertTrue(model.getAsJsonObject("display").has("firstperson_righthand"));
            assertTrue(model.getAsJsonObject("display").has("thirdperson_righthand"));
        }
        assertTrue(elements.get(0).getAsJsonObject().getAsJsonArray("from").get(2).getAsDouble() > 8.5);
        assertTrue(elements.get(1).getAsJsonObject().getAsJsonArray("from").get(2).getAsDouble() < 7.5);
    }

    private void cuboid(String name) throws IOException {
        try (var reader = reader("models/item/" + name + ".json")) {
            assertNotNull(CuboidModel.fromStream(reader));
        }
    }

    private JsonObject json(String path) throws IOException {
        try (var reader = reader(path)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        }
    }

    private InputStreamReader reader(String path) {
        var stream = getClass().getResourceAsStream(ASSETS + path);
        assertNotNull(stream, path);
        return new InputStreamReader(stream, StandardCharsets.UTF_8);
    }
}
