package net.mcreator.eldervale.animation;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.mcreator.eldervale.vfx.VfxEventPayload;
import net.mcreator.eldervale.vfx.VfxIds;

/** Existing S2C VFX envelope, but reserved for animation only. No particle/sound effect,
 * new packet registration, RNG consumption, attribute or gameplay mutation. */
public final class SkillMotionSignals {
    public static final int EVENT_ID = 1000;
    public static final int MONK_ENTER = 1, MONK_PUNCH = 2,
            WEREWOLF_ENTER = 3, WEREWOLF_EXIT = 4, ASSASSIN_STRIKE = 5;
    private SkillMotionSignals() {}

    public static void send(ServerPlayer player, int action, int detail) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player,
                new VfxEventPayload(EVENT_ID, VfxIds.START, action, player.getId(), 0,
                        player.getX(), player.getY(), player.getZ(), detail, 0F, 0F, 0F));
    }
}
