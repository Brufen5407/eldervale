package net.mcreator.eldervale.client.combat;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.HitResult;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.InputEvent;
import net.mcreator.eldervale.gameplay.AttackCooldown;

@EventBusSubscriber(modid = "eldervale", value = Dist.CLIENT)
public final class AttackCooldownClientEvents {
    private AttackCooldownClientEvents() {
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onAttackInput(InputEvent.InteractionKeyMappingTriggered event) {
        // Handles the attack keybinding, even if rebound to another key/button.
        if (!event.isAttack()) {
            return;
        }

        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null || mc.hitResult == null) {
            return;
        }

        // Allow both initial and continuous block-breaking input; never gate mining.
        if (mc.hitResult.getType() == HitResult.Type.BLOCK) {
            return;
        }

        // Entity attacks and empty swings. Suppress both prediction and the hand
        // animation before Minecraft can send an attack or reset the local charge.
        if (AttackCooldown.requiresFullCharge(player) && !AttackCooldown.isReady(player)) {
            event.setSwingHand(false);
            event.setCanceled(true);
        }
    }
}
