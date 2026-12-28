package dev.waywardrealms.enchanting.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.waywardrealms.enchanting.data.EnchantingComponents;
import dev.waywardrealms.enchanting.data.EquipmentCapacity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractCraftingMenu;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;

@Mixin({CraftingMenu.class, InventoryMenu.class})
abstract class CraftingTransferMixin {
    @WrapMethod(method = "quickMoveStack")
    private ItemStack transferCapacity(Player player, int index, Operation<ItemStack> original) {
        AbstractCraftingMenu menu = (AbstractCraftingMenu) (Object) this;
        if (!(player instanceof ServerPlayer serverPlayer) || index != menu.getResultSlot().index) {
            return original.call(player, index);
        }
        ItemStack preview = menu.getResultSlot().getItem();
        boolean alreadyMarked = preview.has(EnchantingComponents.CAPACITY);
        EquipmentCapacity.onCraft(serverPlayer, preview,
                menu.getInputGridSlots().stream().map(Slot::getItem).toList());
        ItemStack transferred = ItemStack.EMPTY;
        try {
            transferred = original.call(player, index);
            return transferred;
        } finally {
            // A full inventory must not leave the uncrafted preview permanently rolled.
            if (transferred.isEmpty() && !alreadyMarked) {
                preview.remove(EnchantingComponents.CAPACITY);
            }
        }
    }
}
