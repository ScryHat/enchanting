package dev.waywardrealms.enchanting.mixin;

import dev.waywardrealms.enchanting.data.SlotsTooltip;
import java.util.Optional;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ItemStack.class)
abstract class ItemTooltipMixin {
    @Inject(method = "getTooltipImage", at = @At("RETURN"), cancellable = true)
    private void equipmentRows(CallbackInfoReturnable<Optional<TooltipComponent>> callback) {
        ItemStack stack = (ItemStack) (Object) this;
        if (SlotsTooltip.visible(stack)) {
            callback.setReturnValue(Optional.of(new SlotsTooltip(stack.copy(), callback.getReturnValue())));
        }
    }
}
