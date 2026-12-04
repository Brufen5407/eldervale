package net.mcreator.eldervale.client.animation.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.geom.ModelPart;
import net.mcreator.eldervale.client.animation.BendMesh;
import net.mcreator.eldervale.client.animation.BendPart;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Mixin(ModelPart.class)
public abstract class ModelPartBendMixin implements BendPart {
    @Shadow @Final private List<ModelPart.Cube> cubes;
    @Unique private float eldervale$bend;
    @Unique private float eldervale$pivot;

    @Override public void eldervale$setBend(float radians,float pivot) {
        eldervale$bend = Float.isFinite(radians) ? Math.max(-2.10f, Math.min(2.10f,radians)) : 0;
        eldervale$pivot = pivot;
    }
    @Override public float eldervale$getBend() { return eldervale$bend; }
    @Override public float eldervale$getBendPivot() { return eldervale$pivot; }

    @Inject(method="resetPose",at=@At("HEAD"))
    private void eldervale$reset(CallbackInfo ci) { eldervale$bend=0; }

    @Inject(method="copyFrom",at=@At("RETURN"))
    private void eldervale$copy(ModelPart source,CallbackInfo ci) {
        BendPart part=BendPart.of(source);
        eldervale$setBend(part.eldervale$getBend(),part.eldervale$getBendPivot());
    }

    @Inject(method="compile",at=@At("HEAD"),cancellable=true)
    private void eldervale$compile(PoseStack.Pose pose,VertexConsumer out,int light,int overlay,int color,CallbackInfo ci) {
        if (Math.abs(eldervale$bend)<0.0001f) return;
        for (ModelPart.Cube cube:cubes) BendMesh.render(cube,pose,out,light,overlay,color,eldervale$bend,eldervale$pivot);
        ci.cancel();
    }
}
