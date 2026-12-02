package net.mcreator.eldervale.mixin;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ReceivingLevelScreen;
import net.mcreator.eldervale.client.ui.loading.EldervaleLoadingArt;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ReceivingLevelScreen.class)
public abstract class EldervaleReceivingLevelMixin {
    @Inject(method="render",at=@At("HEAD"),cancellable=true,require=0)
    private void eldervale$draw(GuiGraphics g,int mouseX,int mouseY,float delta,CallbackInfo ci){
        // No real percentage on this vanilla screen, so never invent one.
        EldervaleLoadingArt.world(g,-1);
        ci.cancel();
    }
}
