package net.mcreator.eldervale.client.animation;

import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.phys.HitResult;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.mcreator.eldervale.network.EldervaleModVariables;
import net.mcreator.eldervale.animation.SkillMotionSignals;
import net.mcreator.eldervale.vfx.VfxEventPayload;
import net.mcreator.eldervale.vfx.VfxIds;

/** Cosmetic cues from actual server-authoritative casts/phases. One per player.
 * All access is on the client thread; expired, dead and replaced entities are discarded. */
@EventBusSubscriber(value = Dist.CLIENT)
public final class SkillMotionEvents {
    public enum Kind {
        BERSERKER_SLAM_PREPARE(30), BERSERKER_SLAM_IMPACT(10), BERSERKER_CHARGE(12),
        PALADIN_SHIELDS(14), PALADIN_ZONE(16),
        RANGER_DECOY(10), RANGER_ARROW_READY(9), RANGER_ARROW_SHOT(4), RANGER_ARROW_FINAL(8),
        MAGE_NOVA(14), MAGE_METEOR(19),
        ASSASSIN_STRIKE(10), ASSASSIN_SMOKE(11),
        MONK_ENTER(4), MONK_PUNCH(4), MONK_FINISH(8),
        MONK_MEDITATE_BEGIN(12), MONK_MEDITATE_PULSE(12), MONK_MEDITATE_END(10),
        WEREWOLF_TRANSFORM(18), WEREWOLF_RETURN(12), WEREWOLF_POUNCE_AIR(50), WEREWOLF_POUNCE_IMPACT(10),
        ALCHEMIST_BREW(12), ALCHEMIST_COMPOUND(14),
        SPELLBLADE_SLASH(12), SPELLBLADE_PHANTOM(16);
        public final int duration;
        Kind(int duration) { this.duration = duration; }
        private Sequence sequence() {
            return switch (this) {
                case BERSERKER_SLAM_PREPARE, BERSERKER_SLAM_IMPACT -> Sequence.SLAM;
                case RANGER_ARROW_READY, RANGER_ARROW_SHOT, RANGER_ARROW_FINAL -> Sequence.ARROWS;
                case MONK_ENTER, MONK_PUNCH, MONK_FINISH -> Sequence.BARRAGE;
                case MONK_MEDITATE_BEGIN, MONK_MEDITATE_PULSE, MONK_MEDITATE_END -> Sequence.MEDITATION;
                case WEREWOLF_TRANSFORM, WEREWOLF_RETURN -> Sequence.TRANSFORM;
                case WEREWOLF_POUNCE_AIR, WEREWOLF_POUNCE_IMPACT -> Sequence.POUNCE;
                default -> Sequence.NONE;
            };
        }
        private boolean continuation() {
            return switch (this) {
                case BERSERKER_SLAM_IMPACT, RANGER_ARROW_SHOT, RANGER_ARROW_FINAL,
                    MONK_PUNCH, MONK_FINISH, MONK_MEDITATE_PULSE, MONK_MEDITATE_END,
                    WEREWOLF_RETURN, WEREWOLF_POUNCE_IMPACT -> true;
                default -> false;
            };
        }
        private boolean terminal() {
            return switch (this) {
                case BERSERKER_SLAM_IMPACT, RANGER_ARROW_FINAL, MONK_FINISH,
                    MONK_MEDITATE_END, WEREWOLF_RETURN, WEREWOLF_POUNCE_IMPACT -> true;
                default -> false;
            };
        }
        private boolean launches() {
            return this == BERSERKER_SLAM_PREPARE || this == BERSERKER_CHARGE
                    || this == RANGER_ARROW_READY || this == WEREWOLF_POUNCE_AIR;
        }
    }

    /** Ownership outlives individual clips (e.g. the gap before a delayed impact). */
    private enum Sequence {
        NONE(0), SLAM(45), ARROWS(30), BARRAGE(50), MEDITATION(135), TRANSFORM(210), POUNCE(65);
        final int timeout;
        Sequence(int timeout) { this.timeout = timeout; }
    }
    public enum Action { NONE, SKILL, ATTACK, PUNCH, JUMP, VANILLA }
    public record Cue(Kind kind, int startTick, int endTick, boolean reverseHand) {}
    public record Frame(Cue cue, long revision, Action action, int actionTick, boolean swingVisible, boolean punchOffhand) {}
    private record Choice(Kind kind, boolean reverseHand) {}
    private static final TagKey<Item> ONE_HAND_SWORD = TagKey.create(Registries.ITEM,
            ResourceLocation.fromNamespaceAndPath("eldervale", "one_handed_swords"));
    private static final Map<AbstractClientPlayer, Playback> ACTIVE = new WeakHashMap<>();
    private static final Frame EMPTY = new Frame(null, 0, Action.NONE, Integer.MIN_VALUE, false, false);
    private static final class Playback {
        Cue cue;
        Sequence sequence = Sequence.NONE;
        int deadline, launchUntil = Integer.MIN_VALUE, scriptedSwingUntil = Integer.MIN_VALUE;
        InteractionHand scriptedHand;
        boolean initialized, wasGrounded, swinging, swingVisible;
        boolean punchOffhand, nextPunchOffhand;
        int swingTime, actionTick = Integer.MIN_VALUE;
        long revision;
        Action action = Action.NONE;
        void replace(Action next, int tick) {
            cue = null;
            sequence = Sequence.NONE;
            swingVisible = false;
            punchOffhand = false;
            if (next != Action.PUNCH) nextPunchOffhand = false;
            action = next;
            actionTick = tick;
            revision++;
        }
    }
    private SkillMotionEvents() {}

    private static Choice choice(Kind k) { return k == null ? null : new Choice(k, false); }
    private static Choice select(VfxEventPayload e) {
        int phase = e.phase();
        boolean start = phase == VfxIds.START, impact = phase == VfxIds.IMPACT, pulse = phase == VfxIds.PULSE;
        return switch (e.vfxId()) {
            case VfxIds.BERSERKER_SLAM -> choice(start ? Kind.BERSERKER_SLAM_PREPARE : impact ? Kind.BERSERKER_SLAM_IMPACT : null);
            case VfxIds.BERSERKER_CHARGE -> choice(start ? Kind.BERSERKER_CHARGE : null);
            case VfxIds.PALADIN_SHIELDS -> choice(start ? Kind.PALADIN_SHIELDS : null);
            case VfxIds.PALADIN_ZONE -> choice(start ? Kind.PALADIN_ZONE : null);
            case VfxIds.RANGER_DECOY -> choice(start ? Kind.RANGER_DECOY : null);
            case VfxIds.RANGER_ARROWS -> choice(start ? Kind.RANGER_ARROW_READY :
                    pulse ? (e.param() >= 2F ? Kind.RANGER_ARROW_FINAL : Kind.RANGER_ARROW_SHOT) : null);
            case VfxIds.MAGE_NOVA -> choice(start ? Kind.MAGE_NOVA : null);
            // Meteor IMPACT describes the meteor target/fall at cast time, not another cast.
            case VfxIds.MAGE_METEOR -> choice(start ? Kind.MAGE_METEOR : null);
            case VfxIds.ASSASSIN_SMOKE -> choice(start ? Kind.ASSASSIN_SMOKE : null);
            case VfxIds.MONK_MEDITATION -> choice(start ? Kind.MONK_MEDITATE_BEGIN :
                    pulse ? Kind.MONK_MEDITATE_PULSE : phase == VfxIds.END ? Kind.MONK_MEDITATE_END : null);
            case VfxIds.WEREWOLF_POUNCE -> choice(start ? Kind.WEREWOLF_POUNCE_AIR : impact ? Kind.WEREWOLF_POUNCE_IMPACT : null);
            // Only the throw, never the later splash/fuse/target explosion.
            case VfxIds.ALCHEMIST_BREW -> choice(start ? Kind.ALCHEMIST_BREW : null);
            case VfxIds.ALCHEMIST_COMPOUND -> choice(start ? Kind.ALCHEMIST_COMPOUND : null);
            // Per-target IMPACT packets must not restart the player's animation.
            case VfxIds.SPELLBLADE_SLASH -> choice(start ? Kind.SPELLBLADE_SLASH : null);
            case VfxIds.SPELLBLADE_PHANTOM -> choice(start ? Kind.SPELLBLADE_PHANTOM : null);
            // Actual transformation, teleport/strike and each fist (even missed hits).
            case SkillMotionSignals.EVENT_ID -> !start ? null : switch (e.arg()) {
                case SkillMotionSignals.MONK_ENTER -> choice(Kind.MONK_ENTER);
                case SkillMotionSignals.MONK_PUNCH -> {
                    int punch = (int)e.param();
                    yield punch < 0 || punch > 4 ? null : new Choice(punch == 4 ? Kind.MONK_FINISH : Kind.MONK_PUNCH, (punch & 1) != 0);
                }
                case SkillMotionSignals.WEREWOLF_ENTER -> choice(Kind.WEREWOLF_TRANSFORM);
                case SkillMotionSignals.WEREWOLF_EXIT -> choice(Kind.WEREWOLF_RETURN);
                case SkillMotionSignals.ASSASSIN_STRIKE -> choice(Kind.ASSASSIN_STRIKE);
                default -> null;
            };
            default -> null;
        };
    }

    public static void onVfx(VfxEventPayload event) {
        Choice choice = select(event);
        if (choice == null) return;
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null || !(level.getEntity(event.entityId()) instanceof AbstractClientPlayer player)
                || !player.isAlive() || player.isSpectator()) return;
        Playback playback = ACTIVE.computeIfAbsent(player, ignored -> new Playback());
        Kind kind = choice.kind();
        int tick = player.tickCount;
        // A server-generated fist is not a new independent basic attack, even if
        // its original barrage animation has already been cancelled. The server
        // sends this signal before the corresponding vanilla swing packet.
        if (kind == Kind.MONK_PUNCH || kind == Kind.MONK_FINISH) {
            playback.scriptedHand = choice.reverseHand() ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
            playback.scriptedSwingUntil = tick + 1;
        }
        // Read any input that happened before this packet, then apply the packet.
        sample(player, playback);
        if (blocked(player)) return;
        if (kind.continuation()) {
            // No delayed impact, pulse or return may retake ownership from a newer action.
            if (playback.sequence != kind.sequence() || tick >= playback.deadline) return;
            if (kind.terminal()) playback.sequence = Sequence.NONE;
        } else {
            playback.replace(Action.SKILL, tick);
            playback.sequence = kind.sequence();
            playback.deadline = tick + kind.sequence().timeout;
            if (kind.launches()) playback.launchUntil = tick + 5;
        }
        playback.cue = new Cue(kind, tick, tick + kind.duration, choice.reverseHand());
        playback.action = Action.SKILL;
        playback.actionTick = tick;
        playback.swingVisible = false;
        playback.revision++;
    }

    private static boolean blocked(AbstractClientPlayer player) {
        return incompatible(player) || !player.getPersistentData().getString("PlayerCurrentAnimation").isEmpty();
    }

    public static boolean swordSwing(AbstractClientPlayer player) {
        if (player.swingingArm != InteractionHand.MAIN_HAND) return false;
        var stack = player.getMainHandItem();
        if (!(stack.getItem() instanceof SwordItem) && !stack.is(ONE_HAND_SWORD)) return false;
        return meleeSwing(player);
    }

    private static boolean meleeSwing(AbstractClientPlayer player) {
        Minecraft mc = Minecraft.getInstance();
        return player.swingingArm == InteractionHand.MAIN_HAND && (player != mc.player
                || mc.hitResult == null || mc.hitResult.getType() != HitResult.Type.BLOCK);
    }

    private static boolean monkPunch(AbstractClientPlayer player) {
        return "monk".equals(player.getData(EldervaleModVariables.PLAYER_VARIABLES).PLAYER_CLASS)
                && player.getMainHandItem().isEmpty() && meleeSwing(player);
    }

    private static void sample(AbstractClientPlayer player, Playback state) {
        int tick = player.tickCount;
        if (state.cue != null && tick >= state.cue.endTick()) state.cue = null;
        if (state.sequence != Sequence.NONE && tick >= state.deadline) state.sequence = Sequence.NONE;
        boolean ground = player.onGround();
        boolean takeoff = state.initialized && state.wasGrounded && !ground
                && (player.getDeltaMovement().y > 0.04 || player.getY() - player.yo > 0.035);
        boolean swing = player.swinging && (!state.swinging || player.swingTime < state.swingTime);
        state.initialized = true;
        state.wasGrounded = ground;
        state.swinging = player.swinging;
        state.swingTime = player.swingTime;
        if (!player.swinging) state.swingVisible = false;
        if (blocked(player)) {
            if (state.action != Action.NONE || state.cue != null || state.sequence != Sequence.NONE)
                state.replace(Action.NONE, tick);
            return;
        }
        // Walking/running/idle are contextual loops, not new explicit actions.
        // A skill's own launch must not cancel its pose as a normal jump.
        if (takeoff && tick > state.launchUntil) state.replace(Action.JUMP, tick);
        if (swing) {
            if (tick <= state.scriptedSwingUntil && player.swingingArm == state.scriptedHand) {
                state.swingVisible = false;
                return;
            }
            if (monkPunch(player)) {
                // Only the visual side alternates. The server still receives
                // the one normal main-hand attack; no extra hits or mana costs.
                state.replace(Action.PUNCH, tick);
                boolean freeOffhand = player.getOffhandItem().isEmpty();
                state.punchOffhand = freeOffhand && state.nextPunchOffhand;
                state.nextPunchOffhand = freeOffhand && !state.punchOffhand;
            } else {
                boolean custom = swordSwing(player) || player.getData(EldervaleModVariables.PLAYER_VARIABLES).werewolf_mode;
                state.replace(custom ? Action.ATTACK : Action.VANILLA, tick);
            }
            state.swingVisible = true;
        }
    }

    public static Frame frame(AbstractClientPlayer player) {
        if (player.level() != Minecraft.getInstance().level || !player.isAlive() || player.isSpectator()) {
            clear(player);
            return EMPTY;
        }
        Playback state = ACTIVE.computeIfAbsent(player, ignored -> new Playback());
        sample(player, state);
        return new Frame(state.cue, state.revision, state.action, state.actionTick, state.swingVisible, state.punchOffhand);
    }

    public static Cue active(AbstractClientPlayer player) { return frame(player).cue(); }

    // Observe all tracked players even when PAL is not rendering them (e.g. a
    // werewolf or invisible player). Rendering also samples for same-tick cues.
    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) { clearAll(); return; }
        if (mc.isPaused()) return;
        for (AbstractClientPlayer player : mc.level.players()) frame(player);
    }

    public static boolean incompatible(AbstractClientPlayer player) {
        return !player.isAlive() || player.isSpectator() || player.isPassenger()
                || player.isSleeping() || player.isSwimming() || player.isInWater()
                || player.isInLava() || player.isFallFlying() || player.onClimbable() || player.getAbilities().flying;
    }

    public static void clear(AbstractClientPlayer player) { ACTIVE.remove(player); }
    public static void clearAll() { ACTIVE.clear(); }
}
