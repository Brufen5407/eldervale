package net.mcreator.eldervale.client.hud;

import net.mcreator.eldervale.client.ui.settings.RpgPreferences;

import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.api.distmarker.Dist;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.Holder;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.Font;
import net.minecraft.client.Minecraft;

import net.mcreator.eldervale.client.ui.kit.UiKit;
import net.mcreator.eldervale.procedures.BerserkermodeDisplayConditionProcedure;

/**
 * Berserk Mode HUD (Fantasy Glass RPG, crimson / orange / gold). Presentation only: no state of the game is changed.
 *
 * Data (all real, nothing invented):
 *  - ON / OFF: the same condition as the old overlay and BerserkModeFx (BerserkermodeDisplayConditionProcedure).
 *  - "ATT +x%" and "SPD +x%": read from the attribute modifiers that BerserkerGameplay adds on the server and that
 *    the game already syncs to the client (same technique as MonkFlowHud). A chip is hidden if its modifier is not there.
 * The mode has no timer (it depends on health), so no time is shown.
 *
 * Animations: activation (panel slams in with overshoot, white flash, expanding glow ring, energy slashes),
 * living state (heartbeat glow in sync with BerserkModeFx, flickering flame, rising embers),
 * deactivation (the fire dies down, colours cool to ash, the panel sinks and fades).
 *
 * It draws only rectangles (about 150 fills per frame while visible, nothing while hidden).
 * The old MCreator overlay image (BerserkermodeOverlay) is NOT touched: remove it in MCreator, see the notes.
 */
@EventBusSubscriber(value = Dist.CLIENT)
public class BerserkModeHud {

	// ---- Settings (edit here) ----
	private static final boolean ENABLED = true;
	private static final int OFFSET_X = 6;          // left margin, aligned with the party HUD
	private static final int OFFSET_Y = 6;          // top margin (party rows start at y = 36)
	private static final float HUD_SCALE = 0.70F;  // compact corner badge
	private static final int W = 118;
	private static final int H = 34;
	private static final float FADE_IN = 0.30F;     // seconds
	private static final float FADE_OUT = 0.60F;    // seconds
	private static final int EMBERS = 9;

	private static final int CRIMSON = 0xE01420;
	private static final int ASH = 0x70606A;
	private static final int ORANGE = 0xFF7A1A;
	private static final int AMBER = 0xFFB030;
	private static final int GOLD_HOT = 0xFFE08A;

	// Same ids as the modifiers added in BerserkerGameplay (SPEED_ID / ATTACK_ID are private there)
	private static final ResourceLocation ATTACK_ID = ResourceLocation.fromNamespaceAndPath("eldervale", "berserk_mode_attack");
	private static final ResourceLocation SPEED_ID = ResourceLocation.fromNamespaceAndPath("eldervale", "berserk_mode_speed");

	private static boolean wasOn = false;
	private static float progress = 0.0F;   // 0..1, moves toward the target at its own speed
	private static float heat = 0.0F;       // 1 = burning, 0 = cooled
	private static double sinceOn = 99.0D;
	private static long lastNanos = 0L;

	@SubscribeEvent
	public static void onRenderGui(RenderGuiEvent.Post event) {
		Minecraft mc = Minecraft.getInstance();
		Player player = mc.player;
		long now = System.nanoTime();
		double dt = lastNanos == 0L ? 0.016 : Math.min(0.1, (now - lastNanos) / 1.0E9);
		lastNanos = now;

		if (!ENABLED || player == null) {
			wasOn = false;
			progress = 0.0F;
			heat = 0.0F;
			return;
		}
		if (mc.options.hideGui)
			return;

		boolean on = BerserkermodeDisplayConditionProcedure.execute(player);
		if (on && !wasOn)
			sinceOn = 0.0D;
		wasOn = on;
		sinceOn += dt;

		progress = clamp01(progress + (float) (on ? dt / FADE_IN : -dt / FADE_OUT));
		heat += ((on ? 1.0F : 0.0F) - heat) * (float) (1.0 - Math.exp(-dt * (on ? 10.0 : 3.5)));
		if (progress <= 0.01F)
			return;

		float sm = progress * progress * (3.0F - 2.0F * progress);
		float scale = on ? 0.70F + 0.30F * easeOutBack(progress) : 0.88F + 0.12F * sm;
		float sink = on ? 0.0F : (1.0F - sm) * 4.0F;
		float a = sm;
		int ai = (int) (255.0F * a);

		GuiGraphics g = event.getGuiGraphics();
		Font font = mc.font;
		double time = now / 1.0E9;
		float beat = UiKit.pulse(1.4F);                         // same heartbeat as BerserkModeFx
		int accent = UiKit.lerpColor(ASH, CRIMSON, heat);

		// Anchor the compact panel above the party list, keeping the pop animation centred.
		float hs=HUD_SCALE*RpgPreferences.hudScale();
		float cx = OFFSET_X + W * hs / 2.0F;
		float cy = OFFSET_Y + H * hs / 2.0F + sink;
		g.pose().pushPose();
		g.pose().translate(cx, cy, 0.0F);
		g.pose().scale(scale * hs, scale * hs, 1.0F);
		g.pose().translate(-W / 2.0F, -H / 2.0F, 0.0F);

		// ---- glow, heartbeat ----
		UiKit.glowRect(g, 0, 0, W, H, accent, (0.22F + 0.26F * beat) * heat * a, 4);
		UiKit.radialGlow(g, W / 2, H / 2, W / 2 + 10, H / 2 + 8, accent, (0.14F + 0.10F * beat) * heat * a, 6);

		// ---- glass plate ----
		UiKit.plate(g, 0, 0, W, H, accent, a * 0.95F);

		// ---- emblem: flame inside a gilded diamond ----
		int ex = 20, ey = 17;
		UiKit.diamond(g, ex, ey, 16, UiKit.argb(0x0B0810, ai));
		UiKit.diamond(g, ex, ey, 15, UiKit.argb(UiKit.lerpColor(0x5A5058, 0x7A5A1E, heat), ai));
		UiKit.diamond(g, ex, ey, 14, UiKit.argb(UiKit.lerpColor(0xC9A45A, 0xC9A45A, heat), ai));
		UiKit.diamond(g, ex, ey, 13, UiKit.argb(UiKit.lerpColor(0x1A1216, 0x2A0508, heat), ai));
		UiKit.radialGlow(g, ex, ey + 2, 14, 12, ORANGE, (0.20F + 0.14F * beat) * heat * a, 6);
		double fh = 18.0D * (0.35D + 0.65D * heat) * (1.0D + 0.08D * Math.sin(time * 11.0));
		int fa = (int) (ai * (0.35F + 0.65F * heat));
		flame(g, ex - 6, ey + 8, fh * 0.62D, 2.6D, time, 1.7D, CRIMSON, fa);
		flame(g, ex + 6, ey + 8, fh * 0.55D, 2.4D, time, 4.1D, CRIMSON, fa);
		flame(g, ex, ey + 8, fh, 5.0D, time, 0.0D, CRIMSON, fa);
		flame(g, ex, ey + 8, fh * 0.80D, 3.4D, time, 0.4D, ORANGE, fa);
		flame(g, ex, ey + 8, fh * 0.52D, 1.9D, time, 0.8D, GOLD_HOT, fa);

		// ---- separator ----
		g.fill(37, 4, 38, H - 4, UiKit.argb(0xC9A45A, (int) (ai * 0.55F)));

		// ---- title ----
		g.pose().pushPose();
		g.pose().translate(77.0F, 5.0F, 0.0F);
		g.pose().scale(0.85F, 0.85F, 1.0F);
		UiKit.drawSpacedGradient(g, font, "BERSERK", 0, 0, UiKit.lerpColor(ASH, 0xFF3A2A, heat), UiKit.lerpColor(ASH, GOLD_HOT, heat), 2, a, true);
		g.pose().popPose();
		UiKit.divider(g, 42, 112, 16, UiKit.lerpColor(ASH, 0xC9A45A, heat));

		// ---- chips (real values read from the synced attribute modifiers) ----
		double att = readBonus(player, Attributes.ATTACK_DAMAGE, ATTACK_ID);
		double spd = readBonus(player, Attributes.MOVEMENT_SPEED, SPEED_ID);
		boolean hasAtt = !Double.isNaN(att), hasSpd = !Double.isNaN(spd);
		if (hasAtt && hasSpd) {
			chip(g, font, "ATT +" + Math.round(att * 100.0D) + "%", 60, 22, UiKit.lerpColor(ASH, ORANGE, heat), ai);
			chip(g, font, "SPD +" + Math.round(spd * 100.0D) + "%", 95, 22, UiKit.lerpColor(ASH, AMBER, heat), ai);
		} else if (hasAtt) {
			chip(g, font, "ATT +" + Math.round(att * 100.0D) + "%", 77, 22, UiKit.lerpColor(ASH, ORANGE, heat), ai);
		} else if (hasSpd) {
			chip(g, font, "SPD +" + Math.round(spd * 100.0D) + "%", 77, 22, UiKit.lerpColor(ASH, AMBER, heat), ai);
		}

		// ---- rising embers ----
		if (heat > 0.05F) {
			for (int i = 0; i < EMBERS; i++) {
				double ph = (time * (0.45D + 0.25D * hash(i + 40)) + hash(i)) % 1.0D;
				int x = 5 + (int) (hash(i + 10) * (W - 10)) + (int) (Math.sin(time * 2.0 + i) * 2.0);
				int y = H - 2 - (int) (ph * (H + 12));
				float ea = (float) Math.sin(Math.PI * ph) * heat * a;
				int s = hash(i + 20) > 0.6D ? 2 : 1;
				g.fill(x, y, x + s, y + s, UiKit.argb(i % 3 == 0 ? GOLD_HOT : ORANGE, (int) (230.0F * ea)));
			}
		}

		// ---- activation burst ----
		if (sinceOn < 0.5D && on) {
			float u = (float) (sinceOn / 0.5D);
			float e = 1.0F - (1.0F - u) * (1.0F - u);
			UiKit.glowRect(g, 0, 0, W, H, ORANGE, (1.0F - u) * (1.0F - u) * 0.9F, 3 + (int) (14.0F * e));
			if (sinceOn < 0.18D)
				g.fill(0, 0, W, H, UiKit.argb(0xFFF0D0, (int) (150.0D * (1.0D - sinceOn / 0.18D))));
			int len = (int) (W * 0.9F * e);
			int sa = (int) (230.0F * (1.0F - u));
			UiKit.gradientH(g, W / 2 - len, H / 2 - 1, len, 2, UiKit.argb(AMBER, 0), UiKit.argb(GOLD_HOT, sa));
			UiKit.gradientH(g, W / 2, H / 2 - 1, len, 2, UiKit.argb(GOLD_HOT, sa), UiKit.argb(AMBER, 0));
		}

		g.pose().popPose();
	}

	// The server adds the bonus as a modifier (+0.5 = +50%): present = active. NaN = not available.
	private static double readBonus(Player player, Holder<Attribute> attribute, ResourceLocation id) {
		AttributeInstance inst = player.getAttribute(attribute);
		if (inst == null)
			return Double.NaN;
		AttributeModifier m = inst.getModifier(id);
		return m == null ? Double.NaN : m.amount();
	}

	private static void chip(GuiGraphics g, Font font, String text, int centerX, int y, int rgb, int alpha) {
		float s = 0.7F;
		float w = font.width(text) * s;
		UiKit.diamond(g, (int) (centerX - w / 2.0F) - 5, y + 3, 2, UiKit.argb(rgb, alpha));
		outlined(g, font, text, centerX - w / 2.0F, y, s, UiKit.argb(rgb, alpha), UiKit.argb(0x000000, alpha));
	}

	/** One flame silhouette: rows from the base up, narrowing to a tip, flickering and swaying with time. */
	private static void flame(GuiGraphics g, int cx, int baseY, double height, double halfW, double time, double phase, int rgb, int alpha) {
		int rows = (int) height;
		if (rows < 2 || alpha < 4)
			return;
		int color = UiKit.argb(rgb, alpha);
		for (int r = 0; r < rows; r++) {
			double t = r / (double) (rows - 1);
			double half = halfW * Math.pow(1.0D - t, 0.85D) * (1.0D + 0.14D * Math.sin(time * 9.0D + r * 0.7D + phase));
			double sway = Math.sin(time * 5.0D + t * 3.0D + phase) * 1.8D * t;
			int x1 = (int) Math.round(cx + sway - half);
			int x2 = (int) Math.round(cx + sway + half) + 1;
			if (x2 > x1)
				g.fill(x1, baseY - r, x2, baseY - r + 1, color);
		}
	}

	private static void outlined(GuiGraphics g, Font font, String text, float x, float y, float scale, int color, int outline) {
		float o = 1.0F / scale;
		g.pose().pushPose();
		g.pose().translate(x, y, 0.0F);
		g.pose().scale(scale, scale, 1.0F);
		for (int dx = -1; dx <= 1; dx++) {
			for (int dy = -1; dy <= 1; dy++) {
				if (dx == 0 && dy == 0)
					continue;
				g.pose().pushPose();
				g.pose().translate(dx * o, dy * o, 0.0F);
				g.drawString(font, text, 0, 0, outline, false);
				g.pose().popPose();
			}
		}
		g.drawString(font, text, 0, 0, color, false);
		g.pose().popPose();
	}

	private static float easeOutBack(float x) {
		float c1 = 1.70158F, c3 = c1 + 1.0F;
		float k = x - 1.0F;
		return 1.0F + c3 * k * k * k + c1 * k * k;
	}

	private static float clamp01(float v) {
		return v < 0.0F ? 0.0F : (v > 1.0F ? 1.0F : v);
	}

	/** Stable pseudo-random 0..1 from an index (no state, no allocation). */
	private static double hash(int i) {
		double x = Math.sin(i * 127.1D + 311.7D) * 43758.5453D;
		return x - Math.floor(x);
	}
}

