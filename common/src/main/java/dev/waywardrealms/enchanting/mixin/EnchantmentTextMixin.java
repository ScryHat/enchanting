package dev.waywardrealms.enchanting.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.waywardrealms.enchanting.data.BoundSlots;
import dev.waywardrealms.enchanting.data.EnchantingComponents;
import dev.waywardrealms.enchanting.data.SlotsTooltip;
import java.util.function.Consumer;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ItemEnchantments.class)
abstract class EnchantmentTextMixin {
    @WrapOperation(method = "addToTooltip", at = @At(value = "INVOKE",
            target = "Ljava/util/function/Consumer;accept(Ljava/lang/Object;)V"))
    private void onlyExternalNames(Consumer<Component> consumer, Object line, Operation<Void> original,
            Item.TooltipContext context, Consumer<Component> lines, TooltipFlag flag, DataComponentGetter components) {
        if (SlotsTooltip.visible(components) && line instanceof Component text) {
            ItemEnchantments enchantments = (ItemEnchantments) (Object) this;
            BoundSlots slots = components.getOrDefault(EnchantingComponents.SLOTS, BoundSlots.EMPTY);
            for (var entry : enchantments.entrySet()) {
                var id = entry.getKey().unwrapKey().map(key -> key.identifier());
                if (id.isPresent() && (slots.first().equals(id) || slots.second().equals(id) || slots.third().equals(id))
                        && text.equals(Enchantment.getFullname(entry.getKey(), entry.getIntValue()))) {
                    return;
                }
            }
        }
        original.call(consumer, line);
    }
}
