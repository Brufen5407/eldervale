package net.mcreator.eldervale.client.animation.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.mcreator.eldervale.client.animation.BendPart;
import net.mcreator.eldervale.client.animation.MotionRenderContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerRenderer.class)
public abstract class VanillaHandMixin {
    // The vanilla first-person arm remains vanilla; third-person hand layers
    // use PlayerModel.translateToHand instead.
    @Inject(method="renderHand",at=@At("HEAD"))
    private void eldervale$beginVanillaHand(PoseStack pose,MultiBufferSource buffers,int light,AbstractClientPlayer player,ModelPart arm,ModelPart sleeve,CallbackInfo ci) {
        MotionRenderContext.enterVanillaHand();
        BendPart.of(arm).eldervale$setBend(0,0);
        BendPart.of(sleeve).eldervale$setBend(0,0);
    }
    @Inject(method="renderHand",at=@At("RETURN"))
    private void eldervale$endVanillaHand(PoseStack pose,MultiBufferSource buffers,int light,AbstractClientPlayer player,ModelPart arm,ModelPart sleeve,CallbackInfo ci) {
        MotionRenderContext.exitVanillaHand();
    }
    @Inject(method="renderHand",at=@At(value="INVOKE",target="Lnet/minecraft/client/model/geom/ModelPart;render(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;II)V",ordinal=0),require=0)
    private void eldervale$clearVanillaHand(PoseStack pose,MultiBufferSource buffers,int light,AbstractClientPlayer player,ModelPart arm,ModelPart sleeve,CallbackInfo ci) {
        BendPart.of(arm).eldervale$setBend(0,0);
        BendPart.of(sleeve).eldervale$setBend(0,0);
    }
}
