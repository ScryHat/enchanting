package dev.waywardrealms.enchanting.menu;

import dev.waywardrealms.enchanting.EnchantingService;
import dev.waywardrealms.enchanting.data.BoundSlots;
import dev.waywardrealms.enchanting.data.EnchantingComponents;
import dev.waywardrealms.enchanting.data.EquipmentAccess;
import dev.waywardrealms.enchanting.data.EquipmentCapacity;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.BiConsumer;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;

public final class WaywardEnchantingMenu extends AbstractContainerMenu {
    public static final int CANCEL = 10;
    public static final int CONFIRM = 11;
    public static final int CHOOSE_BASE = 100;
    private static BiConsumer<ServerPlayer, MenuState> sender;
    private final Player owner;
    private final ContainerLevelAccess access;
    private final Container equipment = new SimpleContainer(1) {
        @Override
        public void setChanged() {
            super.setChanged();
            WaywardEnchantingMenu.this.slotsChanged(this);
        }
    };
    private int activeSlot;
    private Optional<Identifier> preview = Optional.empty();
    private ItemStack previewEquipment = ItemStack.EMPTY;
    private MenuState lastSent;
    private MenuState clientState;

    public WaywardEnchantingMenu(int id, Inventory inventory) {
        this(id, inventory, ContainerLevelAccess.NULL);
    }

    public WaywardEnchantingMenu(int id, Inventory inventory, ContainerLevelAccess access) {
        super(EnchantingMenus.ENCHANTING, id);
        this.owner = inventory.player;
        this.access = access;
        clientState = new MenuState(id, 0, Optional.empty(), List.of());
        addSlot(new Slot(equipment, 0, 19, 73) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return EquipmentAccess.canEnchant(stack);
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }
        });
        addStandardInventorySlots(inventory, 8, 118);
    }

    public static void setSender(BiConsumer<ServerPlayer, MenuState> sender) {
        WaywardEnchantingMenu.sender = Objects.requireNonNull(sender);
    }

    public ItemStack equipment() {
        return equipment.getItem(0);
    }

    public MenuState view() {
        return clientState;
    }

    public void receive(MenuState state) {
        if (state.containerId() == containerId) {
            clientState = state;
        }
    }

    @Override
    public void slotsChanged(Container container) {
        preview = Optional.empty();
        previewEquipment = ItemStack.EMPTY;
    }

    @Override
    public void broadcastChanges() {
        super.broadcastChanges();
        if (owner instanceof ServerPlayer player) {
            if (preview.isPresent() && !ItemStack.isSameItemSameComponents(equipment(), previewEquipment)) {
                preview = Optional.empty();
                previewEquipment = ItemStack.EMPTY;
            }
            if (activeSlot >= EquipmentCapacity.capacity(equipment())) {
                activeSlot = 0;
            }
            List<MenuState.Choice> choices = EnchantingService.catalog(player, equipment()).stream()
                    .map(holder -> new MenuState.Choice(holder.key().identifier(),
                            EnchantingService.quote(player, equipment(), activeSlot, holder.key().identifier())))
                    .filter(choice -> choice.offer().selectable()
                            || preview.filter(choice.enchantment()::equals).isPresent())
                    .toList();
            MenuState next = new MenuState(containerId, activeSlot, preview, choices);
            if (!next.equals(lastSent)) {
                Objects.requireNonNull(sender, "Menu network sender is not registered").accept(player, next);
                lastSent = next;
            }
        }
    }

    @Override
    public boolean clickMenuButton(Player player, int action) {
        if (!(player instanceof ServerPlayer serverPlayer) || player != owner || !stillValid(player)) {
            return false;
        }
        if (action != CANCEL && !EquipmentAccess.canEnchant(equipment())) {
            broadcastChanges();
            return false;
        }
        if (action >= 0 && action < EquipmentCapacity.capacity(equipment()) && action < 3) {
            activeSlot = action;
            preview = equipment().getOrDefault(EnchantingComponents.SLOTS, BoundSlots.EMPTY).at(activeSlot);
            previewEquipment = preview.isPresent() ? equipment().copy() : ItemStack.EMPTY;
        } else if (action == CANCEL) {
            preview = Optional.empty();
            previewEquipment = ItemStack.EMPTY;
        } else if (action == CONFIRM) {
            if (preview.isEmpty() || !ItemStack.isSameItemSameComponents(equipment(), previewEquipment)) {
                return false;
            }
            Identifier selected = preview.orElseThrow();
            var current = EnchantingService.quote(serverPlayer, equipment(), activeSlot, selected);
            if (lastSent == null || lastSent.activeSlot() != activeSlot || !lastSent.preview().equals(preview)
                    || !lastSent.choices().contains(new MenuState.Choice(selected, current))) {
                broadcastChanges();
                return false;
            }
            EnchantingService.Offer applied = EnchantingService.apply(serverPlayer, equipment(), activeSlot, selected);
            if (applied.status() != EnchantingService.Status.READY) {
                broadcastChanges();
                return false;
            }
            serverPlayer.awardStat(Stats.ENCHANT_ITEM);
            equipment.setChanged();
            access.execute((level, position) -> level.playSound(null, position, SoundEvents.ENCHANTMENT_TABLE_USE,
                    SoundSource.BLOCKS, 1.0F, 1.0F));
        } else if (action >= CHOOSE_BASE) {
            var enchantment = player.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).get(action - CHOOSE_BASE);
            if (enchantment.isEmpty()) {
                return false;
            }
            Identifier id = enchantment.orElseThrow().key().identifier();
            var offer = EnchantingService.quote(serverPlayer, equipment(), activeSlot, id);
            if (!offer.selectable()) {
                return false;
            }
            preview = Optional.of(id);
            previewEquipment = equipment().copy();
        } else {
            return false;
        }
        broadcastChanges();
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (index < 0 || index >= slots.size()) {
            return ItemStack.EMPTY;
        }
        Slot source = slots.get(index);
        ItemStack stack = source.getItem();
        if (stack.isEmpty()) {
            return ItemStack.EMPTY;
        }
        ItemStack previous = stack.copy();
        if (index == 0 ? !moveItemStackTo(stack, 1, slots.size(), true)
                : !EquipmentAccess.canEnchant(stack) || !moveItemStackTo(stack, 0, 1, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            source.setByPlayer(ItemStack.EMPTY);
        } else {
            source.setChanged();
        }
        source.onTake(player, stack);
        return previous;
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(access, player, Blocks.ENCHANTING_TABLE);
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        if (player instanceof ServerPlayer) {
            clearContainer(player, equipment);
        }
    }
}
