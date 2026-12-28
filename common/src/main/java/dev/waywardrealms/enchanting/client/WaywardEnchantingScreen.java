package dev.waywardrealms.enchanting.client;

import dev.waywardrealms.enchanting.EnchantingService;
import dev.waywardrealms.enchanting.data.BoundSlots;
import dev.waywardrealms.enchanting.data.EnchantmentTier;
import dev.waywardrealms.enchanting.data.EnchantingComponents;
import dev.waywardrealms.enchanting.data.EquipmentAccess;
import dev.waywardrealms.enchanting.data.EquipmentCapacity;
import dev.waywardrealms.enchanting.menu.MenuState;
import dev.waywardrealms.enchanting.menu.WaywardEnchantingMenu;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.EnchantmentScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.object.book.BookModel;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.EnchantmentMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import org.lwjgl.glfw.GLFW;

public final class WaywardEnchantingScreen extends AbstractContainerScreen<WaywardEnchantingMenu> {
    private static final Identifier BOOK = Identifier.withDefaultNamespace("textures/entity/enchantment/enchanting_table_book.png");
    private static final Identifier TABLETOP = Identifier.withDefaultNamespace("textures/block/enchanting_table_top.png");
    private static final int CHOICES_PER_PAGE = 6;
    private static final int[][] CHOICE_OFFSETS = {
        {-18, 18}, {18, 18}, {0, 36}, {-18, 54}, {18, 54}, {0, 72}
    };
    private final EnchantmentScreen bookAnimation;
    private BookModel book;
    private boolean choosing;
    private int page;

    public WaywardEnchantingScreen(WaywardEnchantingMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 176, 204);
        bookAnimation = new EnchantmentScreen(new EnchantmentMenu(0, inventory), inventory, Component.empty());
    }

    @Override
    protected void init() {
        super.init();
        book = new BookModel(minecraft.getEntityModels().bakeLayer(ModelLayers.BOOK));
        bookAnimation.init(width, height);
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        bookAnimation.getMenu().getSlot(0).set(menu.equipment().copy());
        // Vanilla opens the book only when its animation menu has an offer.
        bookAnimation.getMenu().costs[0] = EquipmentAccess.canEnchant(menu.equipment()) ? 1 : 0;
        bookAnimation.tickBook();
        if (menu.equipment().isEmpty()) {
            choosing = false;
        }
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fill(leftPos, topPos + 101, leftPos + 176, topPos + 119, 0xFFC6C6C6);
        graphics.fill(leftPos, topPos + 101, leftPos + 176, topPos + 103, 0xFFFFFFFF);
        graphics.blit(RenderPipelines.GUI_TEXTURED, INVENTORY_LOCATION,
                leftPos, topPos + 117, 0, 83, 176, 83, 256, 256);
        float progress = minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        graphics.book(book, BOOK, 34,
                Mth.lerp(progress, bookAnimation.oOpen, bookAnimation.open),
                Mth.lerp(progress, bookAnimation.oFlip, bookAnimation.flip),
                leftPos + 2, topPos + 12, leftPos + 52, topPos + 62);
        graphics.blit(RenderPipelines.GUI_TEXTURED, TABLETOP,
                leftPos + 15, topPos + 69, 0, 0, 24, 24, 16, 16, 16, 16);
        EnchantmentVisuals.slotCloth(graphics, leftPos + 56, topPos + 18, 120);
        for (int i = 0; i < 3; i++) {
            int x = leftPos + slotX(i);
            int y = topPos + 45;
            boolean eligible = EquipmentAccess.canEnchant(menu.equipment());
            boolean locked = eligible && i >= EquipmentCapacity.capacity(menu.equipment());
            boolean hovered = slotHit(mouseX - leftPos, mouseY - topPos, i);
            if (locked) {
                EnchantmentVisuals.lockedSlot(graphics, x, y, 17, hovered);
                Component label = Component.translatable("gui.wayward_realms_enchanting.locked_slot");
                var lines = font.split(label, 36);
                for (int line = 0; line < lines.size(); line++) {
                    var text = lines.get(line);
                    graphics.text(font, text, x - font.width(text) / 2, y + 30 + line * font.lineHeight,
                            0xFFB4A8C1, false);
                }
            } else {
                EnchantmentVisuals.materialFrame(graphics, x, y, 17, i, eligible && hovered,
                        eligible && (choosing || menu.view().preview().isPresent()) && menu.view().activeSlot() == i);
                var bound = menu.equipment().getOrDefault(EnchantingComponents.SLOTS, BoundSlots.EMPTY).at(i);
                MenuState.Choice preview = menu.view().activeSlot() == i ? selected() : null;
                boolean prospective = preview != null && preview.offer().status() != EnchantingService.Status.MAX_TIER;
                Identifier enchantment = prospective ? preview.enchantment() : bound.orElse(null);
                if (eligible && enchantment != null) {
                    EnchantmentVisuals.icon(graphics, font, enchantment, x - 10, y - 10, 20);
                    EnchantmentVisuals.badge(graphics, font, x + 9, y - 9, 8,
                            prospective ? preview.offer().targetTier() : EnchantmentVisuals.tier(menu.equipment(), enchantment));
                    if (prospective) {
                        Component label = Component.translatable("gui.wayward_realms_enchanting.preview");
                        graphics.text(font, label, x - font.width(label) / 2, y + 30, 0xFFCAB2DF, false);
                    }
                } else {
                    EnchantmentVisuals.plus(graphics, x, y, 3, eligible ? 0xFFE7D8FF : 0xFF71637E);
                }
            }
        }
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        graphics.text(font, playerInventoryTitle, 8, 106, 0xFF404040, false);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
        if (menu.view().preview().isPresent()) {
            confirmation(graphics, mouseX, mouseY);
        } else if (choosing) {
            catalog(graphics, mouseX, mouseY);
        }
        if (!choosing && menu.view().preview().isEmpty()) {
            slotTooltip(graphics, mouseX, mouseY);
        }
    }

    private void catalog(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        List<MenuState.Choice> choices = menu.view().choices();
        int pages = Math.max(1, (choices.size() + CHOICES_PER_PAGE - 1) / CHOICES_PER_PAGE);
        page = Math.min(page, pages - 1);
        if (choices.isEmpty()) {
            Component label = Component.translatable("gui.wayward_realms_enchanting.no_choices");
            graphics.text(font, label, leftPos + catalogX() - font.width(label) / 2,
                    topPos + 45 + 36, 0xFFB4A8C1, false);
        }
        for (int i = 0; i < CHOICES_PER_PAGE; i++) {
            int index = page * CHOICES_PER_PAGE + i;
            if (index >= choices.size()) {
                break;
            }
            MenuState.Choice choice = choices.get(index);
            int x = leftPos + choiceX(i);
            int y = topPos + choiceY(i);
            boolean hovered = choiceHit(mouseX - leftPos, mouseY - topPos, i);
            EnchantmentVisuals.frame(graphics, x, y, 18, hovered, false);
            EnchantmentVisuals.icon(graphics, font, choice.enchantment(), x - 10, y - 10, 20);
            if (hovered) {
                graphics.setTooltipForNextFrame(font, choiceTooltip(choice), java.util.Optional.empty(), mouseX, mouseY);
            }
        }
        if (page > 0) {
            catalogArrow(graphics, -1, mouseX, mouseY);
        }
        if (page + 1 < pages) {
            catalogArrow(graphics, 1, mouseX, mouseY);
        }
    }

    private void catalogArrow(GuiGraphicsExtractor graphics, int direction, int mouseX, int mouseY) {
        int x = leftPos + catalogX() + direction * 36;
        int y = topPos + 45 + 36;
        EnchantmentVisuals.frame(graphics, x, y, 18,
                EnchantmentVisuals.contains(mouseX, mouseY, x, y, 18), false);
        for (int row = -5; row <= 5; row++) {
            int point = x + direction * (4 - Math.abs(row));
            graphics.fill(point - 1, y + row, point + 2, y + row + 1, 0xFFE1B7FF);
        }
    }

    private void confirmation(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        MenuState.Choice choice = selected();
        if (choice == null) {
            return;
        }
        EnchantingService.Offer offer = choice.offer();
        ScreenRectangle bounds = confirmationBounds(offer);
        EnchantmentVisuals.parchment(graphics, bounds.left(), bounds.top(), bounds.width(), bounds.height());
        if (offer.status() == EnchantingService.Status.MAX_TIER) {
            Component label = Component.translatable("gui.wayward_realms_enchanting.max_tier");
            var lines = font.split(label, bounds.width() - 24);
            int y = bounds.top() + (bounds.height() - lines.size() * font.lineHeight) / 2;
            for (var line : lines) {
                graphics.text(font, line, bounds.left() + (bounds.width() - font.width(line)) / 2,
                        y, 0xFF503420, false);
                y += font.lineHeight;
            }
            return;
        }
        Component enchantmentTitle = minecraft.player.registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
                .get(choice.enchantment()).<Component>map(holder -> holder.value().description())
                .orElseGet(() -> Component.literal(choice.enchantment().toString()));
        String visibleTitle = font.plainSubstrByWidth(enchantmentTitle.getString(), bounds.width() - 28);
        graphics.text(font, visibleTitle, bounds.left() + 14,
                bounds.top() + 8, 0xFF503420, false);
        if (font.width(enchantmentTitle) > bounds.width() - 28 && mouseX >= bounds.left() + 14
                && mouseX < bounds.right() - 14 && mouseY >= bounds.top() + 8
                && mouseY < bounds.top() + 8 + font.lineHeight) {
            graphics.setTooltipForNextFrame(font, enchantmentTitle, mouseX, mouseY);
        }
        confirmationCosts(graphics, offer, bounds, mouseX, mouseY);
        if (!offer.unmetRequirements().isEmpty()) {
            String requirement = Component.translatable("gui.wayward_realms_enchanting.requires",
                    offer.unmetRequirements().getFirst()).getString();
            graphics.text(font, font.plainSubstrByWidth(requirement, bounds.width() - 24),
                    bounds.left() + 12, bounds.top() + 38, 0xFF9D2525, false);
            if (mouseX >= bounds.left() + 12 && mouseX < bounds.right() - 12
                    && mouseY >= bounds.top() + 36 && mouseY < bounds.top() + 48) {
                graphics.setTooltipForNextFrame(font, offer.unmetRequirements().stream()
                        .<Component>map(title -> Component.translatable("gui.wayward_realms_enchanting.requires", title)
                                .withStyle(ChatFormatting.RED)).toList(),
                        java.util.Optional.empty(), mouseX, mouseY);
            }
        }
        boolean ready = offer.status() == EnchantingService.Status.READY;
        Component confirmLabel = offer.status() == EnchantingService.Status.LOCKED
                ? Component.translatable("gui.wayward_realms_enchanting.locked")
                : offer.targetTier() > 1
                        ? Component.translatable("gui.wayward_realms_enchanting.upgrade_tier",
                                EnchantmentTier.label(offer.targetTier()))
                        : Component.translatable("gui.wayward_realms_enchanting.enchant");
        confirmationButton(graphics, confirmationButtonBounds(bounds, offer, true),
                confirmLabel.copy().withStyle(ChatFormatting.BOLD),
                true, ready, mouseX, mouseY);
        confirmationButton(graphics, confirmationButtonBounds(bounds, offer, false),
                Component.translatable("gui.cancel").withStyle(ChatFormatting.BOLD),
                false, true, mouseX, mouseY);
    }

    private void confirmationCosts(GuiGraphicsExtractor graphics, EnchantingService.Offer offer,
            ScreenRectangle bounds, int mouseX, int mouseY) {
        Component cost = Component.translatable("gui.wayward_realms_enchanting.cost");
        Component levels = Component.translatable("gui.wayward_realms_enchanting.level_count", offer.levels());
        var materials = offer.materials().entrySet().stream().sorted(java.util.Map.Entry.comparingByKey()).toList();
        int width = font.width(cost) + 5 + font.width(levels);
        for (var material : materials) {
            width += 23 + font.width(Component.literal(Integer.toString(material.getValue())).withStyle(ChatFormatting.BOLD));
        }
        int rowX = bounds.left() + (bounds.width() - width) / 2;
        int rowY = bounds.top() + 24;
        graphics.text(font, cost, rowX, rowY, 0xFF503420, false);
        int x = rowX + font.width(cost) + 5;
        EnchantmentVisuals.outlinedText(graphics, font, levels, x, rowY,
                !minecraft.player.isCreative() && minecraft.player.experienceLevel < offer.levels() ? 0xFFFF7777 : 0xFF80FF20,
                0xFF201A12);
        x += font.width(levels) + 5;
        for (var material : materials) {
            ItemStack item = new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(material.getKey()));
            graphics.item(item, x, rowY - 4);
            Component quantity = Component.literal(Integer.toString(material.getValue())).withStyle(ChatFormatting.BOLD);
            int available = inventoryCount(item);
            EnchantmentVisuals.outlinedText(graphics, font, quantity, x + 18, rowY,
                    !minecraft.player.isCreative() && available < material.getValue() ? 0xFFFF7777 : 0xFFFFF1D2, 0xFF503420);
            if (mouseX >= x && mouseX < x + 18 + font.width(quantity)
                    && mouseY >= rowY - 4 && mouseY < rowY + 12) {
                graphics.setTooltipForNextFrame(font, Component.translatable("gui.wayward_realms_enchanting.material_cost",
                        material.getValue(), item.getHoverName(), available), mouseX, mouseY);
            }
            x += 23 + font.width(quantity);
        }
    }

    private ScreenRectangle confirmationBounds(EnchantingService.Offer offer) {
        boolean maximum = offer.status() == EnchantingService.Status.MAX_TIER;
        int panelWidth = maximum ? Math.min(imageWidth - 8, Math.max(80,
                font.width(Component.translatable("gui.wayward_realms_enchanting.max_tier")) + 24)) : 136;
        int panelHeight = maximum ? Math.max(36, 24 + font.lineHeight * font.split(
                Component.translatable("gui.wayward_realms_enchanting.max_tier"), panelWidth - 24).size())
                : 85 + (offer.unmetRequirements().isEmpty() ? 0 : 12);
        int x = Mth.clamp(leftPos + slotX(menu.view().activeSlot()) - panelWidth / 2,
                4, Math.max(4, width - panelWidth - 4));
        int y = Mth.clamp(topPos + 45 + 17 + 2, 4, Math.max(4, height - panelHeight - 4));
        return new ScreenRectangle(x, y, panelWidth, panelHeight);
    }

    private static ScreenRectangle confirmationButtonBounds(ScreenRectangle panel, EnchantingService.Offer offer,
            boolean confirm) {
        return new ScreenRectangle(panel.left() + 10,
                panel.top() + (confirm ? 40 : 58) + (offer.unmetRequirements().isEmpty() ? 0 : 12),
                panel.width() - 20, 16);
    }

    private static boolean contains(ScreenRectangle bounds, double x, double y) {
        return x >= bounds.left() && x < bounds.right() && y >= bounds.top() && y < bounds.bottom();
    }

    private void confirmationButton(GuiGraphicsExtractor graphics, ScreenRectangle bounds, Component label,
            boolean confirm, boolean enabled, int mouseX, int mouseY) {
        boolean hovered = enabled && contains(bounds, mouseX, mouseY);
        int x = bounds.left();
        int y = bounds.top();
        EnchantmentVisuals.clippedBox(graphics, x, y, bounds.width(), bounds.height(), 0xFF202C27);
        EnchantmentVisuals.clippedBox(graphics, x + 1, y + 1, bounds.width() - 2, bounds.height() - 2,
                !enabled ? 0xFF747B70 : confirm ? hovered ? 0xFF68B64F : 0xFF529E41
                        : hovered ? 0xFF526C78 : 0xFF3D515C);
        graphics.fill(x + 2, y + 1, bounds.right() - 2, y + 2,
                !enabled ? 0xFF959D90 : confirm ? 0xFF91D377 : 0xFF718792);
        graphics.fill(x + 2, bounds.bottom() - 2, bounds.right() - 2, bounds.bottom() - 1, 0xFF26362C);
        int keyWidth = confirm ? 14 : 24;
        int labelX = x + (bounds.width() - font.width(label) - 6 - keyWidth) / 2;
        graphics.text(font, label, labelX, y + 4, enabled ? 0xFFFFFFFF : 0xFFC4C9C0);
        int keyX = labelX + font.width(label) + 6;
        int keyY = y + 2;
        EnchantmentVisuals.clippedBox(graphics, keyX, keyY, keyWidth, 12, 0xFF202526);
        EnchantmentVisuals.clippedBox(graphics, keyX + 1, keyY + 1, keyWidth - 2, 10, 0xFFE6E5DC);
        graphics.fill(keyX + 2, keyY + 9, keyX + keyWidth - 2, keyY + 11, 0xFF9A9E99);
        if (confirm) {
            graphics.fill(keyX + 9, keyY + 3, keyX + 10, keyY + 7, 0xFF333832);
            graphics.fill(keyX + 3, keyY + 6, keyX + 10, keyY + 7, 0xFF333832);
            graphics.fill(keyX + 4, keyY + 5, keyX + 5, keyY + 8, 0xFF333832);
        } else {
            graphics.text(font, "Esc", keyX + 3, keyY + 2, 0xFF333832, false);
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double x = event.x() - leftPos;
        double y = event.y() - topPos;
        if (event.button() != 0) {
            return choosing || menu.view().preview().isPresent() || super.mouseClicked(event, doubleClick);
        }
        if (menu.view().preview().isPresent()) {
            MenuState.Choice choice = selected();
            if (choice != null) {
                ScreenRectangle bounds = confirmationBounds(choice.offer());
                if (choice.offer().status() != EnchantingService.Status.MAX_TIER
                        && contains(confirmationButtonBounds(bounds, choice.offer(), true), event.x(), event.y())) {
                    confirm();
                } else if (!contains(bounds, event.x(), event.y())
                        || choice.offer().status() != EnchantingService.Status.MAX_TIER
                        && contains(confirmationButtonBounds(bounds, choice.offer(), false), event.x(), event.y())) {
                    dismiss();
                }
            }
            return true;
        }
        if (choosing) {
            int pages = Math.max(1, (menu.view().choices().size() + CHOICES_PER_PAGE - 1) / CHOICES_PER_PAGE);
            page = Math.min(page, pages - 1);
            if (page > 0 && catalogArrowHit(x, y, -1)) {
                page--;
                return true;
            }
            if (page + 1 < pages && catalogArrowHit(x, y, 1)) {
                page++;
                return true;
            }
            for (int i = 0; i < CHOICES_PER_PAGE; i++) {
                int index = page * CHOICES_PER_PAGE + i;
                if (index < menu.view().choices().size() && choiceHit(x, y, i)) {
                    var choice = menu.view().choices().get(index);
                    if (choice.offer().selectable()) {
                        var registry = minecraft.player.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
                        registry.get(choice.enchantment()).ifPresent(holder -> {
                            send(WaywardEnchantingMenu.CHOOSE_BASE + registry.getId(holder.value()));
                        });
                    }
                    return true;
                }
            }
        }
        for (int slot = 0; slot < 3; slot++) {
            if (slotHit(x, y, slot)) {
                if (EquipmentAccess.canEnchant(menu.equipment()) && slot < EquipmentCapacity.capacity(menu.equipment())) {
                    send(slot);
                    choosing = true;
                    page = 0;
                }
                return true;
            }
        }
        if (choosing) {
            if (!contains(catalogBounds(), event.x(), event.y())) {
                dismiss();
            }
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == GLFW.GLFW_KEY_ESCAPE && (choosing || menu.view().preview().isPresent())) {
            dismiss();
            return true;
        }
        if ((event.key() == GLFW.GLFW_KEY_SPACE || event.key() == GLFW.GLFW_KEY_ENTER)
                && menu.view().preview().isPresent()) {
            confirm();
            return true;
        }
        return super.keyPressed(event);
    }

    private void confirm() {
        MenuState.Choice choice = selected();
        if (choice != null && choice.offer().status() == EnchantingService.Status.READY) {
            send(WaywardEnchantingMenu.CONFIRM);
            choosing = false;
        }
    }

    private void dismiss() {
        choosing = false;
        send(WaywardEnchantingMenu.CANCEL);
    }

    private void send(int action) {
        minecraft.gameMode.handleInventoryButtonClick(menu.containerId, action);
    }

    private MenuState.Choice selected() {
        return menu.view().choices().stream()
                .filter(choice -> menu.view().preview().filter(choice.enchantment()::equals).isPresent())
                .findFirst().orElse(null);
    }

    private Component enchantmentName(MenuState.Choice choice) {
        return minecraft.player.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).get(choice.enchantment())
                .<Component>map(holder -> Enchantment.getFullname(holder, Math.max(1, choice.offer().targetTier())))
                .orElseGet(() -> Component.literal(choice.enchantment().toString()));
    }

    private int catalogX() {
        return Mth.clamp(slotX(menu.view().activeSlot()), 56 - leftPos, width - leftPos - 57);
    }

    private ScreenRectangle catalogBounds() {
        return new ScreenRectangle(leftPos + catalogX() - 56, topPos + 45 - 24, 113, 116);
    }

    private int choiceX(int index) {
        return catalogX() + CHOICE_OFFSETS[index][0];
    }

    private int choiceY(int index) {
        return 45 + CHOICE_OFFSETS[index][1];
    }

    private boolean catalogArrowHit(double x, double y, int direction) {
        return EnchantmentVisuals.contains(x, y, catalogX() + direction * 36, 45 + 36, 18);
    }

    private static int slotX(int slot) {
        return 78 + slot * 38;
    }

    private boolean slotHit(double x, double y, int slot) {
        int centerX = slotX(slot);
        int dx = Math.abs((int) Math.floor(x) - centerX);
        int dy = Math.abs((int) Math.floor(y) - 45);
        return dx <= 17 && dy <= 17 && dx + dy <= 18
                || slot < EquipmentCapacity.capacity(menu.equipment())
                && menu.equipment().getOrDefault(EnchantingComponents.SLOTS, BoundSlots.EMPTY).at(slot).isPresent()
                && EnchantmentVisuals.contains(x, y, centerX + 9, 36, 8);
    }

    private boolean choiceHit(double x, double y, int index) {
        return EnchantmentVisuals.contains(x, y, choiceX(index), choiceY(index), 18);
    }

    private int inventoryCount(ItemStack item) {
        int count = 0;
        for (int i = 0; i < 36; i++) {
            ItemStack owned = minecraft.player.getInventory().getItem(i);
            if (owned.is(item.getItem())) {
                count += owned.getCount();
            }
        }
        return count;
    }

    private List<Component> choiceTooltip(MenuState.Choice choice) {
        List<Component> tooltip = new ArrayList<>();
        tooltip.add(enchantmentName(choice));
        if (choice.offer().status() == EnchantingService.Status.LOCKED) {
            tooltip.add(Component.translatable("gui.wayward_realms_enchanting.locked").withStyle(ChatFormatting.RED));
        } else if (choice.offer().status() == EnchantingService.Status.MAX_TIER) {
            tooltip.add(Component.translatable("gui.wayward_realms_enchanting.max_tier"));
        } else if (choice.offer().status() == EnchantingService.Status.INCOMPATIBLE
                || choice.offer().status() == EnchantingService.Status.BOUND_SLOT) {
            tooltip.add(Component.translatable("gui.wayward_realms_enchanting.unavailable").withStyle(ChatFormatting.RED));
        }
        if (choice.offer().targetTier() > 0 && choice.offer().status() != EnchantingService.Status.MAX_TIER) {
            tooltip.add(Component.translatable("gui.wayward_realms_enchanting.levels", choice.offer().levels())
                    .withStyle(!minecraft.player.isCreative() && minecraft.player.experienceLevel < choice.offer().levels()
                            ? ChatFormatting.RED : ChatFormatting.GREEN));
            for (var material : choice.offer().materials().entrySet().stream()
                    .sorted(java.util.Map.Entry.comparingByKey()).toList()) {
                ItemStack item = new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(material.getKey()));
                int count = inventoryCount(item);
                tooltip.add(Component.translatable("gui.wayward_realms_enchanting.material_cost",
                        material.getValue(), item.getHoverName(), count)
                        .withStyle(count < material.getValue() ? ChatFormatting.RED : ChatFormatting.GRAY));
            }
        }
        for (Component unmet : choice.offer().unmetRequirements()) {
            tooltip.add(Component.translatable("gui.wayward_realms_enchanting.requires", unmet).withStyle(ChatFormatting.RED));
        }
        return tooltip;
    }

    private void slotTooltip(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        for (int i = 0; i < 3; i++) {
            if (!slotHit(mouseX - leftPos, mouseY - topPos, i)) {
                continue;
            }
            List<Component> tooltip = new ArrayList<>();
            if (!EquipmentAccess.canEnchant(menu.equipment())) {
                tooltip.add(Component.translatable("gui.wayward_realms_enchanting.insert_item"));
            } else if (i >= EquipmentCapacity.capacity(menu.equipment())) {
                tooltip.add(Component.translatable("gui.wayward_realms_enchanting.locked_slot").withStyle(ChatFormatting.GRAY));
                tooltip.add(Component.translatable("gui.wayward_realms_enchanting.capacity",
                        EquipmentCapacity.capacity(menu.equipment())));
            } else {
                var binding = menu.equipment().getOrDefault(EnchantingComponents.SLOTS, BoundSlots.EMPTY).at(i);
                if (binding.isPresent()) {
                    var holder = minecraft.player.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).get(binding.orElseThrow());
                    tooltip.add(holder.<Component>map(enchantment -> Enchantment.getFullname(enchantment,
                            EnchantmentVisuals.tier(menu.equipment(), binding.orElseThrow())))
                            .orElseGet(() -> Component.literal(binding.orElseThrow().toString())));
                } else {
                    tooltip.add(Component.translatable("gui.wayward_realms_enchanting.open_slot"));
                }
                tooltip.add(Component.translatable("gui.wayward_realms_enchanting."
                        + (binding.isPresent() ? "upgrade_hint" : "browse")));
            }
            graphics.setTooltipForNextFrame(font, tooltip, java.util.Optional.empty(), mouseX, mouseY);
            return;
        }
    }
}
