package net.mcreator.eldervale.gameplay;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;

@EventBusSubscriber(modid = "eldervale")
public final class AttackCooldown {
    // Designer toggle. Keep the same value in the client and the server builds.
    public static final boolean ENABLED = true;

    private AttackCooldown() {
    }

    public static boolean requiresFullCharge(Player player) {
        return ENABLED
            && !player.isCreative()
            && !player.isSpectator()
            && !player.isAutoSpinAttack();
    }

    public static boolean isReady(Player player) {
        // Player.attack uses the same half-tick sample to calculate vanilla melee damage.
        // Reading the native charge also includes the effective ATTACK_SPEED attribute,
        // with equipment and temporary passives. Do not start a parallel timer.
        return player.getAttackStrengthScale(0.5F) >= 1.0F;
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onAttackEntity(AttackEntityEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }

        // Cancel before Player.attack calculates damage or triggers crit/sweep/hit effects.
        // Do not reset the attack ticker on rejected attempts.
        // CombatDamage.skillHit(), projectiles and other direct damage paths stay independent.
        if (requiresFullCharge(player) && !isReady(player)) {
            event.setCanceled(true);
        }
    }
}
