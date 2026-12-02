package net.mcreator.eldervale.mixin;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexSorting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.server.packs.resources.ReloadInstance;
import net.neoforged.neoforge.client.loading.NeoForgeLoadingOverlay;
import net.mcreator.eldervale.client.ui.loading.EldervaleLoadingArt;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** NeoForge 21.1.x startup resource phase. The original renderer owns DisplayWindow and cleanup. */
@Mixin(value=NeoForgeLoadingOverlay.class,remap=false)
public abstract class EldervaleNeoForgeOverlayMixin {
    @Shadow @Final private ReloadInstance reload;
    private static boolean eldervale$failed=false;
    @Inject(method="render",at=@At("TAIL"),require=0,remap=false)
    private void eldervale$draw(GuiGraphics g,int mouseX,int mouseY,float delta,CallbackInfo ci){
        if(eldervale$failed||!EldervaleLoadingArt.prepareResourceBrand())return;
        // NeoForge renders in framebuffer coordinates and leaves that projection active.
        // Restore its projection after explicitly drawing our GUI-sized plate.
        RenderSystem.backupProjectionMatrix();
        try {
            RenderSystem.setProjectionMatrix(new Matrix4f().setOrtho(0F,g.guiWidth(),g.guiHeight(),0F,-1000F,1000F),VertexSorting.ORTHOGRAPHIC_Z);
            EldervaleLoadingArt.resources(g,reload.getActualProgress());
            g.flush();
        } catch(RuntimeException e) {
            eldervale$failed=true;
            System.err.println("[Eldervale] Startup art disabled; NeoForge will keep its normal loader: "+e.getMessage());
        } finally {
            RenderSystem.restoreProjectionMatrix();
            RenderSystem.setShaderColor(1F,1F,1F,1F);
        }
    }
}
