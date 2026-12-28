package dev.waywardrealms.enchanting.data;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.waywardrealms.enchanting.WaywardEnchanting;
import java.io.IOException;
import java.io.Reader;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;

public record EnchantingRules(Optional<CapacityWeights> defaults, Map<Identifier, CapacityWeights> items,
        List<UnlockRule> unlocks, Costs costs) {
    public static final Identifier SETTINGS = Identifier.fromNamespaceAndPath(
            WaywardEnchanting.MOD_ID, "enchanting/settings.json");
    private static volatile EnchantingRules current = new EnchantingRules(Optional.of(new CapacityWeights(50, 35, 15)),
            Map.of(), List.of(), Costs.DEFAULT);

    public EnchantingRules {
        items = Map.copyOf(items);
        unlocks = List.copyOf(unlocks);
    }

    public static EnchantingRules current() {
        return current;
    }

    public record Costs(int levelsPerTier, Optional<Integer> fixedLevels, Optional<Identifier> material, int countPerTier,
            Optional<Identifier> additionalMaterial, int additionalCountPerTier) {
        private static final Costs DEFAULT = new Costs(1, Optional.empty(),
                Optional.of(Identifier.withDefaultNamespace("lapis_lazuli")), 1, Optional.empty(), 0);

        public Costs {
            if (fixedLevels.filter(value -> value < 0 || value > 1000).isPresent()
                    || levelsPerTier < 0 || levelsPerTier > 1000 || countPerTier < 0 || countPerTier > 1000
                    || additionalCountPerTier < 0 || additionalCountPerTier > 1000) {
                throw new IllegalArgumentException("Enchanting costs must be within 0..1000");
            }
        }

        public int levelsFor(int targetTier) {
            return fixedLevels.orElseGet(() -> Math.multiplyExact(levelsPerTier, targetTier));
        }
    }

    public record UnlockRule(List<String> enchantments, int minTier, List<Identifier> advancements) {
        public UnlockRule {
            enchantments = List.copyOf(enchantments);
            advancements = List.copyOf(advancements);
            if (enchantments.isEmpty() || advancements.isEmpty() || minTier < 1) {
                throw new IllegalArgumentException("Unlock rules require selectors, advancements and a positive min_tier");
            }
        }
    }

    public static void reload(ResourceManager manager) {
        Optional<CapacityWeights> defaults = Optional.of(new CapacityWeights(50, 35, 15));
        Map<Identifier, CapacityWeights> overrides = new LinkedHashMap<>();
        Costs costs = Costs.DEFAULT;
        Optional<Resource> settings = manager.getResource(SETTINGS);
        if (settings.isPresent()) {
            JsonObject root = read(SETTINGS, settings.orElseThrow());
            defaults = root.has("default") ? Optional.of(weights(root.getAsJsonObject("default"))) : Optional.empty();
            if (root.has("items")) {
                for (var entry : root.getAsJsonObject("items").entrySet()) {
                    Identifier item = itemId(entry.getKey());
                    overrides.put(item, weights(entry.getValue().getAsJsonObject()));
                }
            }
            if (root.has("costs")) {
                JsonObject c = root.getAsJsonObject("costs");
                costs = new Costs(integer(c, "levels_per_tier", 1),
                        c.has("fixed_levels") ? Optional.of(integer(c, "fixed_levels", 0)) : Optional.empty(),
                        material(c, "material", "minecraft:lapis_lazuli"),
                        integer(c, "count_per_tier", 1), material(c, "additional_material", ""),
                        integer(c, "additional_count_per_tier", 0));
            }
        }
        List<UnlockRule> unlocks = new ArrayList<>();
        for (var entry : manager.listResources("wayward_enchanting/enchantment_requirements",
                id -> id.getPath().endsWith(".json")).entrySet()) {
            JsonObject object = read(entry.getKey(), entry.getValue());
            List<String> selectors = new ArrayList<>();
            for (JsonElement value : object.getAsJsonArray("enchantments")) {
                String selector = value.getAsString();
                if (!selector.equals("*")) {
                    Identifier.parse(selector.startsWith("#") ? selector.substring(1) : selector);
                }
                selectors.add(selector);
            }
            List<Identifier> advancements = new ArrayList<>();
            for (JsonElement value : object.getAsJsonArray("advancements")) {
                advancements.add(Identifier.parse(value.getAsString()));
            }
            unlocks.add(new UnlockRule(selectors, integer(object, "min_tier", 1), advancements));
        }
        current = new EnchantingRules(defaults, overrides, unlocks, costs);
        System.getLogger(WaywardEnchanting.MOD_ID).log(System.Logger.Level.INFO,
                "Loaded enchanting rules: " + overrides.size() + " crafting overrides, " + unlocks.size() + " unlock rules");
    }

    public Optional<CapacityWeights> weightsFor(Identifier item) {
        return Optional.ofNullable(items.get(item)).or(() -> defaults);
    }

    private static JsonObject read(Identifier id, Resource resource) {
        try (Reader reader = resource.openAsReader()) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        } catch (IOException | RuntimeException exception) {
            throw new IllegalArgumentException("Invalid enchanting resource " + id, exception);
        }
    }

    private static CapacityWeights weights(JsonObject object) {
        return new CapacityWeights(integer(object, "one", 0), integer(object, "two", 0), integer(object, "three", 0));
    }

    private static int integer(JsonObject object, String key, int fallback) {
        if (!object.has(key)) {
            return fallback;
        }
        JsonElement element = object.get(key);
        if (!element.isJsonPrimitive() || !element.getAsJsonPrimitive().isNumber()) {
            throw new IllegalArgumentException(key + " must be an integer");
        }
        return new BigDecimal(element.getAsString()).intValueExact();
    }

    private static Optional<Identifier> material(JsonObject object, String key, String fallback) {
        String value = object.has(key) ? object.get(key).getAsString() : fallback;
        return value.isEmpty() ? Optional.empty() : Optional.of(itemId(value));
    }

    private static Identifier itemId(String value) {
        Identifier id = Identifier.parse(value);
        if (!BuiltInRegistries.ITEM.containsKey(id)) {
            throw new IllegalArgumentException("Unknown enchanting item: " + id);
        }
        return id;
    }
}
