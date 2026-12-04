package net.mcreator.eldervale.client.animation.mixin;

import com.zigythebird.playeranim.util.RenderUtil;
import com.zigythebird.playeranimcore.bones.PlayerAnimBone;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.mcreator.eldervale.client.animation.BendPart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** PAL 1.1.6 stores bend radians; its 1.21.1 renderer does not deform limbs. */
@Mixin(value=RenderUtil.class,remap=false)
public abstract class PalBendBridgeMixin {
    @Inject(method="translatePartToBone",at=@At("RETURN"),remap=false)
    private static void eldervale$applyBend(ModelPart part,PlayerAnimBone bone,PartPose initialPose,CallbackInfo ci) {
        switch (bone.getName()) {
            case "right_arm","left_arm" -> BendPart.of(part).eldervale$setBend(bone.getBend(),4f);
            case "right_leg","left_leg" -> BendPart.of(part).eldervale$setBend(bone.getBend(),6f);
            default -> BendPart.of(part).eldervale$setBend(0,0);
        }
    }
}
