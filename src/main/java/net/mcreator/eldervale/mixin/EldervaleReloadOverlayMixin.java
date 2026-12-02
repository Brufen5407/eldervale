package net.mcreator.eldervale.mixin;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.LoadingOverlay;
import net.minecraft.server.packs.resources.ReloadInstance;
import net.mcreator.eldervale.client.ui.loading.EldervaleLoadingArt;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Vanilla reload overlay, including later resource-pack reloads. No lifecycle interception. */
@Mixin(LoadingOverlay.class)
public abstract class EldervaleReloadOverlayMixin {
    @Shadow @Final private ReloadInstance reload;
    @Inject(method="render",at=@At("TAIL"),require=0)
    private void eldervale$draw(GuiGraphics g,int mouseX,int mouseY,float delta,CallbackInfo ci){
        EldervaleLoadingArt.resources(g,reload.getActualProgress());
    }
}
