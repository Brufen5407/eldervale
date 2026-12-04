package net.mcreator.eldervale.client.animation.mixin;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.mcreator.eldervale.client.animation.BendPart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HumanoidModel.class)
public abstract class ArmorBendMixin {
    @Inject(method="copyPropertiesTo(Lnet/minecraft/client/model/HumanoidModel;)V",at=@At("RETURN"))
    private void eldervale$copyArmor(HumanoidModel<?> target,CallbackInfo ci) {
        if (!((Object)this instanceof PlayerModel<?> player)) return;
        BendPart.copy(player.rightArm,target.rightArm);
        BendPart.copy(player.leftArm,target.leftArm);
        BendPart.copy(player.rightLeg,target.rightLeg);
        BendPart.copy(player.leftLeg,target.leftLeg);
    }
}
