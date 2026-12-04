package net.mcreator.eldervale.client.animation.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.HumanoidArm;
import net.mcreator.eldervale.client.animation.BendPart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerModel.class)
public abstract class PlayerHandBendMixin {
    @Inject(method="translateToHand",at=@At("RETURN"))
    private void eldervale$followForearm(HumanoidArm arm,PoseStack pose,CallbackInfo ci) {
        PlayerModel<?> model=(PlayerModel<?>)(Object)this;
        ModelPart part=arm==HumanoidArm.RIGHT?model.rightArm:model.leftArm;
        BendPart bend=BendPart.of(part);
        float angle=bend.eldervale$getBend();
        if (Math.abs(angle)<0.0001f) return;
        float pivot=bend.eldervale$getBendPivot()/16f;
        pose.translate(0,pivot,0);
        pose.mulPose(Axis.XP.rotation(angle));
        pose.translate(0,-pivot,0);
    }
}
