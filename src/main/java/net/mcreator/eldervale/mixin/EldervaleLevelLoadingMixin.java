package net.mcreator.eldervale.mixin;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.server.level.progress.StoringChunkProgressListener;
import net.mcreator.eldervale.client.ui.loading.EldervaleLoadingArt;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelLoadingScreen.class)
public abstract class EldervaleLevelLoadingMixin {
    @Shadow @Final private StoringChunkProgressListener progressListener;
    @Inject(method="render",at=@At("HEAD"),cancellable=true,require=0)
    private void eldervale$draw(GuiGraphics g,int mouseX,int mouseY,float delta,CallbackInfo ci){
        EldervaleLoadingArt.world(g,progressListener.getProgress());
        ci.cancel();
    }
}
