# Wayward Realms Enchanting

An independent enchanting table for Minecraft Java Edition **26.2** on
Fabric and NeoForge. Choose compatible enchantments, bind them to up to
three equipment slots and upgrade them in place. The server checks payment
and advancement requirements on confirmation. No other Wayward Realms mod
or datapack is required.

## Build and install

Use JDK 25. Run `./gradlew build` (Windows: `gradlew.bat build`) to test
the shared code and build both loaders. Install the non-sources JAR from
`fabric/build/libs/` or `neoforge/build/libs/` on both client and server.
Use Fabric Loader 0.19.3 or later with Fabric API, or NeoForge 26.2.0.95
or later in the 26.2 series.

## Release policy

Enchanting is **unreleased**. Non-main branch pushes, tags and pull requests run
read-only checks. Pushes to `main` run the same Java 25 Gradle build and
shared tests for Fabric and NeoForge before calling ScryHat's shared publisher.

Merge the shared catalog changes first. Only a root `release.json` declares
release intent. For an approved release, update `mod_version` in
`gradle.properties` and add the manifest with exactly three fields:
`version`, `channel` and a plain-text `changelog`. Use `x.y.z` for `stable`
or `x.y.z-beta.N` for `beta`. The version must match both built JAR descriptors
exactly; the publisher does not inject it. Without a manifest, a version
change alone does not publish a release or update the catalog.

## Data and resource packs

The mod ID is `wayward_realms_enchanting`. Equipment uses `enchantment_capacity`
(1–3, default 1) and `bound_slots` in this namespace. Crafted equipment rolls
capacity once. The optional `minecraft:custom_data.wr_equipment` v1 integration
rejects locked gear, passive artifacts and malformed state. Optional Artificer
callers can use `dev.waywardrealms.enchanting.data.EquipmentCapacity.canAddSlot`
and `tryAddSlot` on a working copy; the caller owns payment and commit.

Override `data/wayward_realms_enchanting/enchanting/settings.json` to adjust
crafting weights and costs. For example:

```json
{
  "default": {"one": 50, "two": 35, "three": 15},
  "items": {},
  "costs": {
    "fixed_levels": 3,
    "levels_per_tier": 1,
    "material": "minecraft:lapis_lazuli",
    "count_per_tier": 1
  }
}
```

Omit `fixed_levels` for tier-scaled XP. Materials scale with target tier.
Add cumulative gates under
`data/<namespace>/wayward_enchanting/enchantment_requirements/*.json`:

```json
{"enchantments":["minecraft:sharpness"],"min_tier":2,"advancements":["example:sharpness_2"]}
```

Missing required advancements keep matching upgrades locked. With no gate
files, no advancements are required.

The Enchantment Skill book displays the associated enchantment:

```mcfunction
/give @s wayward_realms_enchanting:enchantment_skill[wayward_realms_enchanting:skill_enchantment="minecraft:sharpness"]
```

Original 48×48 rune PNGs live under `common/src/main/runes/`. Override them
in a resource pack at `assets/wayward_realms_enchanting/textures/enchantment/<id>.png`
(for example `sharpness.png`). This updates both the table and book.
Unassigned or unknown identities use the blank book.

See [notices and distribution terms](NOTICE.md).
