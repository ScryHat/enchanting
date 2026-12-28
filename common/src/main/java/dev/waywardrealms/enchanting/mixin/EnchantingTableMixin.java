package dev.waywardrealms.enchanting.mixin;

import dev.waywardrealms.enchanting.menu.WaywardEnchantingMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EnchantingTableBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EnchantingTableBlock.class)
abstract class EnchantingTableMixin {
    @Inject(method = "getMenuProvider", at = @At("RETURN"), cancellable = true)
    private void replaceMenu(BlockState state, Level level, BlockPos position, CallbackInfoReturnable<MenuProvider> callback) {
        MenuProvider vanilla = callback.getReturnValue();
        if (vanilla != null) {
            callback.setReturnValue(new SimpleMenuProvider((id, inventory, player) ->
                    new WaywardEnchantingMenu(id, inventory, ContainerLevelAccess.create(level, position)),
                    vanilla.getDisplayName()));
        }
    }
}
