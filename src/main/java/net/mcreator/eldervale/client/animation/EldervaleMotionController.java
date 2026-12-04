package net.mcreator.eldervale.client.animation;

import com.zigythebird.playeranim.animation.PlayerAnimResources;
import com.zigythebird.playeranim.animation.PlayerAnimationController;
import com.zigythebird.playeranimcore.animation.Animation;
import com.zigythebird.playeranimcore.animation.AnimationController;
import com.zigythebird.playeranimcore.animation.AnimationData;
import com.zigythebird.playeranimcore.animation.RawAnimation;
import com.zigythebird.playeranimcore.animation.layered.modifier.SpeedModifier;
import com.zigythebird.playeranimcore.api.firstPerson.FirstPersonMode;
import com.zigythebird.playeranimcore.api.firstPerson.FirstPersonConfiguration;
import com.zigythebird.playeranimcore.bones.PlayerAnimBone;
import com.zigythebird.playeranimcore.enums.PlayState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Items;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;

/**
 * Cosmetic client-only controller. Never edits player attributes, movement, damage,
 * hitboxes, skill timers or server NBT. Each player owns its own controller.
 */
public final class EldervaleMotionController extends PlayerAnimationController {
    public static final boolean FIRST_PERSON_ENABLED = true;
    private final Motion motion;
    private final Map<String, Blend> blends = new HashMap<>();

    public EldervaleMotionController(AbstractClientPlayer player) {
        this(player, new Motion(player));
    }

    private EldervaleMotionController(AbstractClientPlayer player, Motion motion) {
        super(player, motion::handle);
        this.motion = motion;
        addModifierLast(motion.speed);
        // PAL 1.1.6 for MC 1.21.1 renders just the configured arms/items of
        // the player model. The real camera remains completely untouched.
        setFirstPersonModeHandler(controller -> {
            // PAL's first-person pass flag is render-thread scoped, not an
            // entity flag. Don't suppress other players' existing pose if
            // their model happens to be processed during the same pass.
            if (player != Minecraft.getInstance().player)
                return FirstPersonMode.isFirstPersonPass() ? FirstPersonMode.VANILLA : FirstPersonMode.NONE;
            return FIRST_PERSON_ENABLED && motion.firstPersonEligible()
                    ? FirstPersonMode.THIRD_PERSON_MODEL : FirstPersonMode.NONE;
        });
        setFirstPersonConfiguration(new FirstPersonConfiguration(true, true, true, true, true));
        setFirstPersonFollowsCamera(true);
        setFirstPersonTransitionLength(0);
    }

    private enum Clip {
        NONE("", false), IDLE("idle", true), WALK("walk", true), WALK_BACK("walk_back", true),
        RUN("run", true), TAKEOFF("jump_takeoff", false), AIR("jump_air", true),
        LAND("jump_land", false), ATTACK("attack", false), ATTACK_LEFT("attack_left", false),
        MONK_BASIC_PUNCH("monk_basic_punch", false), MONK_BASIC_PUNCH_LEFT("monk_basic_punch_left", false),
        BERSERKER_SLAM_PREPARE("berserker_slam_prepare", false), BERSERKER_SLAM_PREPARE_LEFT("berserker_slam_prepare_left", false),
        BERSERKER_SLAM_IMPACT("berserker_slam_impact", false), BERSERKER_SLAM_IMPACT_LEFT("berserker_slam_impact_left", false),
        BERSERKER_CHARGE("berserker_charge", false), BERSERKER_CHARGE_LEFT("berserker_charge_left", false),
        PALADIN_SHIELDS("paladin_shields", false), PALADIN_SHIELDS_LEFT("paladin_shields_left", false),
        PALADIN_ZONE("paladin_zone", false), PALADIN_ZONE_LEFT("paladin_zone_left", false),
        RANGER_DECOY("ranger_decoy", false), RANGER_DECOY_LEFT("ranger_decoy_left", false),
        RANGER_ARROW_READY("ranger_arrow_ready", false), RANGER_ARROW_READY_LEFT("ranger_arrow_ready_left", false),
        RANGER_ARROW_SHOT("ranger_arrow_shot", false), RANGER_ARROW_SHOT_LEFT("ranger_arrow_shot_left", false),
        RANGER_ARROW_FINAL("ranger_arrow_final", false), RANGER_ARROW_FINAL_LEFT("ranger_arrow_final_left", false),
        MAGE_NOVA("mage_nova", false), MAGE_NOVA_LEFT("mage_nova_left", false),
        MAGE_METEOR("mage_meteor", false), MAGE_METEOR_LEFT("mage_meteor_left", false),
        ASSASSIN_STRIKE("assassin_strike", false), ASSASSIN_STRIKE_LEFT("assassin_strike_left", false),
        ASSASSIN_SMOKE("assassin_smoke", false), ASSASSIN_SMOKE_LEFT("assassin_smoke_left", false),
        MONK_ENTER("monk_enter", false), MONK_ENTER_LEFT("monk_enter_left", false),
        MONK_PUNCH("monk_punch", false), MONK_PUNCH_LEFT("monk_punch_left", false),
        MONK_FINISH("monk_finish", false), MONK_FINISH_LEFT("monk_finish_left", false),
        MONK_MEDITATE_BEGIN("monk_meditate_begin", false), MONK_MEDITATE_BEGIN_LEFT("monk_meditate_begin_left", false),
        MONK_MEDITATE_PULSE("monk_meditate_pulse", false), MONK_MEDITATE_PULSE_LEFT("monk_meditate_pulse_left", false),
        MONK_MEDITATE_END("monk_meditate_end", false), MONK_MEDITATE_END_LEFT("monk_meditate_end_left", false),
        WEREWOLF_TRANSFORM("werewolf_transform", false), WEREWOLF_TRANSFORM_LEFT("werewolf_transform_left", false),
        WEREWOLF_RETURN("werewolf_return", false), WEREWOLF_RETURN_LEFT("werewolf_return_left", false),
        WEREWOLF_POUNCE_AIR("werewolf_pounce_air", false), WEREWOLF_POUNCE_AIR_LEFT("werewolf_pounce_air_left", false),
        WEREWOLF_POUNCE_IMPACT("werewolf_pounce_impact", false), WEREWOLF_POUNCE_IMPACT_LEFT("werewolf_pounce_impact_left", false),
        ALCHEMIST_BREW("alchemist_brew", false), ALCHEMIST_BREW_LEFT("alchemist_brew_left", false),
        ALCHEMIST_COMPOUND("alchemist_compound", false), ALCHEMIST_COMPOUND_LEFT("alchemist_compound_left", false),
        SPELLBLADE_SLASH("spellblade_slash", false), SPELLBLADE_SLASH_LEFT("spellblade_slash_left", false),
        SPELLBLADE_PHANTOM("spellblade_phantom", false), SPELLBLADE_PHANTOM_LEFT("spellblade_phantom_left", false);

        final ResourceLocation id;
        final boolean loop;
        Clip(String path, boolean loop) {
            this.id = path.isEmpty() ? null : ResourceLocation.fromNamespaceAndPath("eldervale", "motion/" + path);
            this.loop = loop;
        }
        boolean attack() { return this == ATTACK || this == ATTACK_LEFT || punch(); }
        boolean punch() { return this == MONK_BASIC_PUNCH || this == MONK_BASIC_PUNCH_LEFT; }
        boolean skill() { return ordinal() >= BERSERKER_SLAM_PREPARE.ordinal(); }

    }

    private static final class Motion {
        final AbstractClientPlayer player;
        final SpeedModifier speed = new SpeedModifier(1);
        final EnumMap<Clip, Animation> loaded = new EnumMap<>(Clip.class);
        final EnumMap<Clip, RawAnimation> raw = new EnumMap<>(Clip.class);
        Clip selected = Clip.NONE;
        SkillMotionEvents.Cue lastSkillCue;
        int epoch = 0, cutEpoch = -1;
        long lastRevision = -1;
        int lastTick = Integer.MIN_VALUE, airborneTicks = 0, landingTicks = 0;
        int attackTicks = 0;
        boolean wasGrounded = true, initialized = false;
        boolean risingJump = false;
        double oldX, oldZ, moveSpeed;
        float attackRate = 1;

        Motion(AbstractClientPlayer player) { this.player = player; }

        private boolean hardFallback() {
            return SkillMotionEvents.incompatible(player) || !player.getPersistentData().getString("PlayerCurrentAnimation").isEmpty();
        }

        private boolean fallback() {
            return hardFallback() || player.isCrouching() || player.isUsingItem();
        }

        private boolean firstPersonEligible() {
            // Return to vanilla for maps, eating, blocking, bow/spyglass use,
            // swimming/riding and other incompatible states. A skill can still
            // play normally in third person while this fallback is active.
            if (player != Minecraft.getInstance().player || selected == Clip.NONE
                    || hardFallback() || player.isUsingItem()) return false;
            if (player.getMainHandItem().is(Items.FILLED_MAP) || player.getOffhandItem().is(Items.FILLED_MAP)) return false;
            // If a non-custom swing took ownership use the default hand renderer.
            var frame = SkillMotionEvents.frame(player);
            return !(frame.action() == SkillMotionEvents.Action.VANILLA && frame.swingVisible());
        }

        private Clip skillClip(SkillMotionEvents.Cue cue) {
            boolean left = (player.getMainArm() == HumanoidArm.LEFT) ^ cue.reverseHand();
            return Clip.valueOf(cue.kind().name() + (left ? "_LEFT" : ""));
        }

        private void switchTo(AnimationController controller, Clip clip, boolean restart) {
            if (selected == clip && !restart) return;
            Clip previous = selected;
            selected = clip;
            epoch++;
            // Every replacement starts from zero; explicit actions cut instead
            // of blending from the previous action. Only locomotion may blend.
            if (restart || previous.skill() || previous.attack() || clip.skill() || clip.attack()
                    || clip == Clip.TAKEOFF || previous == Clip.TAKEOFF || clip == Clip.NONE)
                cutEpoch = epoch;
            controller.forceAnimationReset();
        }

        private void sampleTick(AnimationController controller) {
            SkillMotionEvents.Frame frame = SkillMotionEvents.frame(player);
            SkillMotionEvents.Cue cue = frame.cue();
            int tick = player.tickCount;
            boolean newTick = tick != lastTick;
            boolean newAction = frame.revision() != lastRevision;
            if (!newTick && !newAction && cue == lastSkillCue) return;
            lastRevision = frame.revision();
            boolean ground = player.onGround();
            if (newTick) {
                lastTick = tick;
                double x = player.getX(), z = player.getZ();
                if (!initialized) {
                    initialized = true;
                    oldX = x; oldZ = z; wasGrounded = ground;
                }
                double distance = Math.hypot(x - oldX, z - oldZ);
                oldX = x; oldZ = z;
                if (!Double.isFinite(distance) || distance > 1.5) {
                    distance = 0;
                    attackTicks = 0;
                    landingTicks = 0;
                }
                moveSpeed += (distance - moveSpeed) * 0.55;

                if (!ground) {
                    if (wasGrounded || airborneTicks == 0) {
                        double vertical = player.getDeltaMovement().y;
                        risingJump = vertical > 0.04 || player.getY() - player.yo > 0.035;
                    }
                    airborneTicks++;
                    landingTicks = 0;
                } else {
                    if (!wasGrounded && airborneTicks >= 2) landingTicks = 6;
                    else if (landingTicks > 0) landingTicks--;
                    airborneTicks = 0;
                    risingJump = false;
                }
                wasGrounded = ground;

                if (attackTicks > 0) attackTicks--;
            }

            // Cues are sampled even within the same game tick. Only a genuinely
            // new action (or the next phase of the current owner) can restart.
            if (hardFallback()) {
                lastSkillCue = null;
                attackTicks = 0;
                landingTicks = 0;
                switchTo(controller, Clip.NONE, false);
                speed.speed = 1;
                return;
            }
            if (cue != null) {
                Clip chosen = skillClip(cue);
                boolean restart = cue != lastSkillCue;
                lastSkillCue = cue;
                attackTicks = 0;
                landingTicks = 0;
                risingJump = false;
                switchTo(controller, chosen, restart);
                speed.speed = 1;
                return;
            }
            lastSkillCue = null;

            if (fallback()) {
                attackTicks = 0;
                landingTicks = 0;
                switchTo(controller, Clip.NONE, false);
                speed.speed = 1;
                return;
            }

            if (newAction) {
                // A new jump/vanilla action also cancels a previous basic attack.
                attackTicks = 0;
                landingTicks = 0;
                risingJump = frame.action() == SkillMotionEvents.Action.JUMP;
                if (frame.action() == SkillMotionEvents.Action.ATTACK || frame.action() == SkillMotionEvents.Action.PUNCH) {
                    int age = Math.max(0, tick - frame.actionTick());
                    double as = player.getAttributeValue(Attributes.ATTACK_SPEED);
                    if (!Double.isFinite(as) || as <= 0) as = 4;
                    int duration = Mth.clamp((int)Math.round(20.0 / as), 3, 14);
                    attackTicks = Math.max(0, duration - age);
                    boolean punch = frame.action() == SkillMotionEvents.Action.PUNCH;
                    attackRate = (punch ? 7.2f : 17.6f) / duration;
                    if (attackTicks > 0) {
                        boolean left = (player.getMainArm() == HumanoidArm.LEFT) ^ (punch && frame.punchOffhand());
                        Clip chosen = punch ? (left ? Clip.MONK_BASIC_PUNCH_LEFT : Clip.MONK_BASIC_PUNCH)
                                : (left ? Clip.ATTACK_LEFT : Clip.ATTACK);
                        switchTo(controller, chosen, true);
                    }
                }
            }

            if (attackTicks > 0) {
                speed.speed = attackRate;
                return;
            }

            // An old scripted Monk swing cannot reappear as a new basic animation.
            // Preserve ordinary vanilla actions for tools/bows/non-sword swings.
            if (frame.swingVisible() && player.swinging && frame.action() == SkillMotionEvents.Action.VANILLA) {
                switchTo(controller, Clip.NONE, false);
                speed.speed = 1;
                return;
            }

            if (!ground) {
                switchTo(controller, risingJump && airborneTicks <= 4 ? Clip.TAKEOFF : Clip.AIR, false);
                speed.speed = 1;
                return;
            }
            if (landingTicks > 0) {
                switchTo(controller, Clip.LAND, false);
                speed.speed = 1;
                return;
            }
            boolean moving = moveSpeed > (selected == Clip.WALK || selected == Clip.WALK_BACK || selected == Clip.RUN
                    ? 0.014 : 0.026) || player.walkAnimation.speed() > 0.13f;
            if (!moving) {
                switchTo(controller, Clip.IDLE, false);
                speed.speed = 1;
            } else {
                double bodyYaw = Math.toRadians(player.yBodyRot);
                var velocity = player.getDeltaMovement();
                double forward = -Math.sin(bodyYaw) * velocity.x + Math.cos(bodyYaw) * velocity.z;
                boolean running = player.isSprinting();
                switchTo(controller, running ? Clip.RUN : forward < -0.035 ? Clip.WALK_BACK : Clip.WALK, false);
                float nominal = running ? 0.28f : 0.20f;
                speed.speed = Mth.clamp((float)moveSpeed / nominal, 0.60f, 2.25f);
            }
        }

        PlayState handle(AnimationController controller, AnimationData state, AnimationController.AnimationSetter setter) {
            sampleTick(controller);
            if (selected == Clip.NONE) return PlayState.STOP;
            // Do not block legacy special animations if the user later enables them.
            if (!player.getPersistentData().getString("PlayerCurrentAnimation").isEmpty()) return PlayState.STOP;
            Animation anim = PlayerAnimResources.getAnimation(selected.id);
            if (anim == null) return PlayState.STOP;
            // Rebuild caches on resource reload; don't capture assets before PAL loads them.
            if (loaded.get(selected) != anim) {
                loaded.put(selected, anim);
                raw.put(selected, RawAnimation.begin().then(anim,
                        selected.loop ? Animation.LoopType.LOOP : Animation.LoopType.PLAY_ONCE));
            }
            return setter.setAnimation(raw.get(selected));
        }
    }

    private static final class Blend {
        PlayerAnimBone last, from;
        int epoch;
        float start, lastSeen;
    }

    private static PlayerAnimBone copy(PlayerAnimBone bone) {
        return new PlayerAnimBone(bone.getName()).copyOtherBone(bone);
    }

    private static float lerp(float a, float b, float t) { return a + (b - a) * t; }
    private static float angle(float a, float b, float t) {
        float delta = (float)Math.atan2(Math.sin(b - a), Math.cos(b - a));
        return a + delta * t;
    }

    @Override
    public PlayerAnimBone get3DTransform(PlayerAnimBone bone) {
        if (MotionRenderContext.isVanillaHand()) return bone;
        PlayerAnimBone target = super.get3DTransform(bone);
        if (!isActive()) return target;
        float now = getPlayer().tickCount + Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false);
        Blend track = blends.computeIfAbsent(target.getName(), key -> new Blend());
        if (track.last == null || now < track.lastSeen || now - track.lastSeen > 5) {
            track.last = copy(target);
            track.from = null;
            track.epoch = motion.epoch;
        } else if (track.epoch != motion.epoch) {
            track.from = motion.cutEpoch == motion.epoch ? null : copy(track.last);
            track.start = now;
            track.epoch = motion.epoch;
        }
        if (track.from != null) {
            float duration = 2.5f;
            float t = Mth.clamp((now - track.start) / duration, 0, 1);
            t = t * t * (3 - 2 * t);
            PlayerAnimBone from = track.from;
            // Head rotation is deliberately untouched: it follows the actual view.
            if (!"head".equals(target.getName())) {
                target.setRotX(angle(from.getRotX(), target.getRotX(), t));
                target.setRotY(angle(from.getRotY(), target.getRotY(), t));
                target.setRotZ(angle(from.getRotZ(), target.getRotZ(), t));
            }
            target.setPosX(lerp(from.getPosX(), target.getPosX(), t));
            target.setPosY(lerp(from.getPosY(), target.getPosY(), t));
            target.setPosZ(lerp(from.getPosZ(), target.getPosZ(), t));
            target.setBend(lerp(from.getBend(), target.getBend(), t));
            if (t >= 1) track.from = null;
        }
        track.last = copy(target);
        track.lastSeen = now;
        // Transform a COPY after storing third-person blend state: the first-
        // person adaptation must never feed back into the F5/remote pose.
        if (FIRST_PERSON_ENABLED && FirstPersonMode.isFirstPersonPass() && getPlayer() == Minecraft.getInstance().player) {
            return FirstPersonArmPose.adapt(target, motion.selected.skill() || motion.selected.attack());
        }
        return target;
    }
}
