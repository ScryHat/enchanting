package dev.waywardrealms.enchanting.mixin;

import dev.waywardrealms.enchanting.data.EquipmentCapacity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.ResultSlot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ResultSlot.class)
abstract class ResultSlotMixin {
    @Shadow @Final private Player player;
    @Shadow @Final private CraftingContainer craftSlots;

    @Inject(method = "remove", at = @At("RETURN"))
    private void assignTakenCapacity(int amount, CallbackInfoReturnable<ItemStack> callback) {
        if (player instanceof ServerPlayer serverPlayer) {
            EquipmentCapacity.onCraft(serverPlayer, callback.getReturnValue(), craftSlots.getItems());
        }
    }
}
