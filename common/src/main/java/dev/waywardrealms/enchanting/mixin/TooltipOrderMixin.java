package dev.waywardrealms.enchanting.mixin;

import dev.waywardrealms.enchanting.client.SlotsClientTooltip;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(GuiGraphicsExtractor.class)
abstract class TooltipOrderMixin {
    @ModifyVariable(method = "setTooltipForNextFrameInternal", at = @At("HEAD"), argsOnly = true)
    private List<ClientTooltipComponent> equipmentBelowDetails(List<ClientTooltipComponent> components) {
        return SlotsClientTooltip.belowDetails(components);
    }
}
