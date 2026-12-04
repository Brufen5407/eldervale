package net.mcreator.eldervale.inventory.mixin;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import net.mcreator.eldervale.inventory.BackpackData;
import net.mcreator.eldervale.inventory.BackpackRegistry;

/** No changes to the size or indices of the actual vanilla Inventory. */
@Mixin(Inventory.class)
public abstract class BackpackInventoryMixin {
    @Shadow @Final public Player player;

    @Inject(method = "add(Lnet/minecraft/world/item/ItemStack;)Z", at = @At("RETURN"), cancellable = true)
    private void eldervale$insertOverflow(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (player instanceof ServerPlayer p && !p.isCreative() && !p.isSpectator() && !stack.isEmpty()) {
            if (p.getData(BackpackRegistry.DATA).insertOverflow(stack) > 0) cir.setReturnValue(true);
        }
    }

    // Vanilla invokes dropAll when the inventory must be dropped (including death without keepInventory).
    @Inject(method = "dropAll()V", at = @At("TAIL"))
    private void eldervale$dropBackpack(CallbackInfo ci) {
        if (!(player instanceof ServerPlayer p)) return;
        var items = p.getData(BackpackRegistry.DATA).items();
        for (int i = 0; i < BackpackData.MAX_EXTRA; i++) {
            ItemStack stack = items.getStackInSlot(i);
            if (stack.isEmpty()) continue;
            items.setStackInSlot(i, ItemStack.EMPTY);
            if (!EnchantmentHelper.has(stack, EnchantmentEffectComponents.PREVENT_EQUIPMENT_DROP))
                p.drop(stack, true, false);
        }
    }
}
