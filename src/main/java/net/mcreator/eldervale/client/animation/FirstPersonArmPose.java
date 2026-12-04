package net.mcreator.eldervale.client.animation;

import com.zigythebird.playeranimcore.bones.PlayerAnimBone;
import net.minecraft.util.Mth;

/** Camera-relative retargeting of the already playing PAL clip. No separate
 * animation clock, gameplay event or camera transformation is introduced. */
public final class FirstPersonArmPose {
    private static final float RAD = (float) Math.PI / 180F;
    private FirstPersonArmPose() {}

    public static PlayerAnimBone adapt(PlayerAnimBone source, boolean action) {
        String name = source.getName();
        if ("body".equals(name)) {
            // PAL applies this bone to the entire model. Only arm motion is
            // wanted here: no root shake, torso roll or whole-body translation.
            return new PlayerAnimBone(name);
        }
        if (!"right_arm".equals(name) && !"left_arm".equals(name)) return source;
        PlayerAnimBone arm = new PlayerAnimBone(name).copyOtherBone(source);
        float sign = "right_arm".equals(name) ? 1F : -1F;
        // Move the shoulder slightly forward and up (in model pixels). Keep
        // the hands in the lower part of the view instead of at the hip.
        arm.setPosX(Mth.clamp(source.getPosX() * .45F, -2.2F, 2.2F));
        arm.setPosY(1.7F + Mth.clamp(source.getPosY() * .42F, -1.6F, 1.6F));
        arm.setPosZ(-4.3F + Mth.clamp(source.getPosZ() * .45F, -2.4F, 1.9F));
        // Keep the existing movement/gesture but compress the extreme angles
        // of a third-person slash or overhead wind-up for the closer view.
        float rawPitch = source.getRotX() / RAD;
        float pitch = Mth.clamp((action ? -57F : -63F) + rawPitch * (action ? .61F : .36F), -119F, -26F);
        float yaw = Mth.clamp(source.getRotY() / RAD * .53F, -49F, 49F);
        float roll = Mth.clamp(source.getRotZ() / RAD * .47F, -46F, 46F);
        arm.setRotX(pitch * RAD);
        arm.setRotY(yaw * RAD);
        arm.setRotZ((roll + sign * 2F) * RAD);
        // Keep the forearm in front of the eye instead of folding it backward
        // through the near clipping plane. Existing bend deformation still
        // carries the held item through PlayerHandBendMixin.
        float bend = Mth.clamp(source.getBend() / RAD * .73F, -76F, 12F);
        bend = Mth.clamp(bend, -151F - pitch, -18F - pitch);
        arm.setBend(bend * RAD);
        return arm;
    }
}
