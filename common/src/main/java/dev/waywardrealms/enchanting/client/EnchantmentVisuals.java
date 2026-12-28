package dev.waywardrealms.enchanting.client;

import dev.waywardrealms.enchanting.WaywardEnchanting;
import dev.waywardrealms.enchanting.data.EnchantmentTier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

public final class EnchantmentVisuals {
    private static final Identifier[] SLOT_FRAMES = {
        guiTexture("slot_copper"), guiTexture("slot_iron"), guiTexture("slot_diamond")
    };
    private static final Identifier LOCKED_FRAME = guiTexture("slot_locked");
    private static final Identifier SELECTED_FRAME = guiTexture("slot_selected_gold");
    private static final Identifier CLOTH = guiTexture("slot_cloth");
    private static final Identifier PARCHMENT = Identifier.fromNamespaceAndPath(WaywardEnchanting.MOD_ID, "purchase_parchment");

    private EnchantmentVisuals() {
    }

    public static int tier(ItemStack equipment, Identifier enchantment) {
        var level = Minecraft.getInstance().level;
        return level == null ? 0 : level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).get(enchantment)
                .map(holder -> equipment.getEnchantments().getLevel(holder)).orElse(0);
    }

    public static void icon(GuiGraphicsExtractor graphics, Font font, Identifier enchantment, int x, int y, int size) {
        Identifier texture = EnchantingIcons.find(enchantment);
        if (texture != null) {
            graphics.blit(RenderPipelines.GUI_TEXTURED, texture, x, y, 0, 0, size, size, 48, 48, 48, 48);
        } else {
            graphics.text(font, "?", x + size / 2 - 3, y + size / 2 - 4, 0xFFE7D8FF);
        }
    }

    public static void badge(GuiGraphicsExtractor graphics, Font font, int x, int y, int radius, int tier) {
        if (tier <= 0) {
            return;
        }
        diamond(graphics, x, y, radius, 0xFFE1B7FF);
        diamond(graphics, x, y, radius - 1, 0xFF8642BD);
        String label = EnchantmentTier.label(tier);
        // Advance widths include trailing spacing; center the rendered glyph bounds.
        var bounds = font.prepareText(label, 0, 0, 0xFFFFFFFF, false, 0).bounds();
        int width = bounds == null ? font.width(label) : bounds.width();
        int height = bounds == null ? font.lineHeight : bounds.height();
        float scale = Math.min(1.0F, (radius * 2 - 4.0F) / Math.max(1, width + height));
        graphics.pose().pushMatrix();
        graphics.pose().translate(x + 0.5F, y + 0.5F);
        graphics.pose().scale(scale);
        graphics.pose().translate(-width / 2.0F - (bounds == null ? 0 : bounds.left()),
                -height / 2.0F - (bounds == null ? 0 : bounds.top()));
        graphics.text(font, label, 0, 0, 0xFFFFFFFF, false);
        graphics.pose().popMatrix();
    }

    public static void slotCloth(GuiGraphicsExtractor graphics, int x, int y, int width) {
        graphics.blit(RenderPipelines.GUI_TEXTURED, CLOTH, x, y, 0, 0, width, 55, 120, 55, 120, 55);
    }

    public static void materialFrame(GuiGraphicsExtractor graphics, int x, int y, int radius, int slot,
            boolean hovered, boolean selected) {
        if (hovered && !selected) {
            diamond(graphics, x, y, radius + 2, 0x88E8D4FF);
        }
        slotSprite(graphics, SLOT_FRAMES[slot], x, y, radius, 35);
        if (selected) {
            slotSprite(graphics, SELECTED_FRAME, x, y, radius, 35);
        }
    }

    public static void frame(GuiGraphicsExtractor graphics, int x, int y, int radius, boolean hovered, boolean selected) {
        if (hovered || selected) {
            diamond(graphics, x, y, radius + 2, hovered ? 0x665F2799 : 0x444A236A);
        }
        diamond(graphics, x, y, radius, hovered ? 0xFFF0D7FF : selected ? 0xFFD4A0FF : 0xFF9670BA);
        diamond(graphics, x, y, radius - 2, 0xFF32223F);
        diamond(graphics, x, y, radius - 4, 0xFF251B30);
    }

    public static void lockedSlot(GuiGraphicsExtractor graphics, int x, int y, int radius, boolean hovered) {
        if (hovered) {
            diamond(graphics, x, y, radius + 1, 0x334F4F55);
        }
        slotSprite(graphics, LOCKED_FRAME, x, y, radius, 88);
    }

    private static void slotSprite(GuiGraphicsExtractor graphics, Identifier texture, int x, int y, int radius,
            int textureSize) {
        int size = radius * 2 + 1;
        graphics.blit(RenderPipelines.GUI_TEXTURED, texture, x - radius, y - radius,
                0, 0, size, size, textureSize, textureSize, textureSize, textureSize);
    }

    private static Identifier guiTexture(String name) {
        return Identifier.fromNamespaceAndPath(WaywardEnchanting.MOD_ID, "textures/gui/" + name + ".png");
    }

    public static void lock(GuiGraphicsExtractor graphics, int x, int y) {
        graphics.fill(x - 3, y - 5, x + 3, y + 1, 0xFF26212D);
        graphics.fill(x - 2, y - 4, x + 2, y, 0xFFE1D9E7);
        graphics.fill(x - 1, y - 3, x + 1, y, 0xFF4D4458);
        graphics.fill(x - 4, y, x + 4, y + 6, 0xFF29212F);
        graphics.fill(x - 3, y, x + 3, y + 5, 0xFFE1D9E7);
        graphics.fill(x, y + 1, x + 1, y + 4, 0xFF44344F);
    }

    public static boolean contains(double x, double y, int centerX, int centerY, int radius) {
        return Math.abs(x - centerX) + Math.abs(y - centerY) <= radius;
    }

    public static void plus(GuiGraphicsExtractor graphics, int x, int y, int radius, int color) {
        graphics.fill(x - radius, y, x + radius + 1, y + 1, color);
        graphics.fill(x, y - radius, x + 1, y + radius + 1, color);
    }

    public static void parchment(GuiGraphicsExtractor graphics, int x, int y, int width, int height) {
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, PARCHMENT, x, y, width, height);
    }

    public static void clippedBox(GuiGraphicsExtractor graphics, int x, int y, int width, int height, int color) {
        graphics.fill(x + 1, y, x + width - 1, y + height, color);
        graphics.fill(x, y + 1, x + width, y + height - 1, color);
    }

    public static void outlinedText(GuiGraphicsExtractor graphics, Font font, Component text,
            int x, int y, int color, int outline) {
        graphics.text(font, text, x - 1, y, outline, false);
        graphics.text(font, text, x + 1, y, outline, false);
        graphics.text(font, text, x, y - 1, outline, false);
        graphics.text(font, text, x, y + 1, outline, false);
        graphics.text(font, text, x, y, color, false);
    }

    public static void diamond(GuiGraphicsExtractor graphics, int x, int y, int radius, int color) {
        for (int row = -radius; row <= radius; row++) {
            int halfWidth = radius - Math.abs(row);
            graphics.fill(x - halfWidth, y + row, x + halfWidth + 1, y + row + 1, color);
        }
    }
}
