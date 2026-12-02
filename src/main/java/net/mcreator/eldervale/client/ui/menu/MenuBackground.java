package net.mcreator.eldervale.client.ui.menu;

import net.minecraft.util.Mth;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.client.gui.GuiGraphics;

import net.mcreator.eldervale.client.ui.kit.UiKit;

import com.mojang.math.Axis;
import com.mojang.blaze3d.systems.RenderSystem;

/**
 * Layered pixel-art scene with a very gentle parallax (mouse + slow idle drift) and drifting clouds.
 * Each layer texture is 512x270; the visible area is the centre 480x270 (16px margin for the movement).
 *
 * Phase 3: optional "atmosphere" pass (render(..., true)): aurora bands behind the mountains, colour grading,
 * soft light rays and floating motes. It only draws translucent shapes over the existing layers; the layers,
 * their order and their parallax are unchanged. render(g, w, h, mouseX) keeps the exact previous look, so screens
 * that have not been restyled yet (world select) are not affected.
 */
public final class MenuBackground {

	// Screenshot-style environment; the previous parallax layers are preserved as a local fallback.
	private static final boolean USE_VILLAGE_SCENE = true;
	private static final ResourceLocation VILLAGE_SCENE = UiKit.tex("bg_glass_village");
	private static final int SCENE_W = 1280, SCENE_H = 720;
	private static final ResourceLocation SKY = UiKit.tex("bg_sky");
	private static final ResourceLocation CLOUDS = UiKit.tex("bg_clouds");
	private static final ResourceLocation MOUNTAINS = UiKit.tex("bg_mountains");
	private static final ResourceLocation CASTLE = UiKit.tex("bg_castle");
	private static final ResourceLocation VILLAGE = UiKit.tex("bg_village");
	private static final ResourceLocation FOREST = UiKit.tex("bg_forest");
	private static final ResourceLocation FOREGROUND = UiKit.tex("bg_foreground");
	private static final ResourceLocation VIGNETTE = UiKit.tex("bg_vignette");

	private static final int LW = 512, LH = 270, VIS_W = 480, MARGIN = 16;
	private static final float AMPLITUDE = 5.0F; // art pixels of mouse parallax on a depth-1.0 layer
	private static final float CLOUD_SPEED = 1.6F; // art pixels per second

	private static final long START = System.nanoTime();

	private float smoothX = 0.0F;
	private long last = 0L;

	/** Previous look, unchanged. */
	public void render(GuiGraphics g, int w, int h, int mouseX) {
		render(g, w, h, mouseX, false);
	}

	public void render(GuiGraphics g, int w, int h, int mouseX, boolean atmosphere) {
		long now = System.nanoTime();
		float dt = last == 0L ? 0.016F : Math.min(0.1F, (now - last) / 1.0E9F);
		last = now;
		float t = (now - START) / 1.0E9F;

		float targetX = Mth.clamp((mouseX - w / 2.0F) / (w / 2.0F), -1.0F, 1.0F);
		smoothX += (targetX - smoothX) * (1.0F - (float) Math.exp(-dt * 2.2F));
		float idle = (float) Math.sin(t * 0.15F) * 1.5F;
		float base = smoothX * AMPLITUDE + idle;

		if (USE_VILLAGE_SCENE) {
			float sceneScale = Math.max(w / (float) SCENE_W, h / (float) SCENE_H) * 1.025F;
			float drawW = SCENE_W * sceneScale, drawH = SCENE_H * sceneScale;
			float roomX = Math.max(0.0F, (drawW - w) / 2.0F);
			float pan = Math.min(roomX, 7.0F) * (smoothX * 0.75F + (float) Math.sin(t * 0.10F) * 0.20F);
			RenderSystem.enableBlend();
			RenderSystem.defaultBlendFunc();
			RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
			g.pose().pushPose();
			g.pose().translate((w - drawW) / 2.0F + pan, (h - drawH) / 2.0F, 0.0F);
			g.pose().scale(sceneScale, sceneScale, 1.0F);
			g.blit(VILLAGE_SCENE, 0, 0, 0.0F, 0.0F, SCENE_W, SCENE_H, SCENE_W, SCENE_H);
			g.pose().popPose();
			// Very light darkening: keep text legible without washing the location in purple.
			if (atmosphere)
				g.fillGradient(0, 0, w, h, 0x16070D20, 0x30070918);
			return;
		}

		float s = Math.max(h / (float) LH, w / (float) VIS_W);
		float shift = base * s; // parallax in screen pixels for the atmosphere effects

		RenderSystem.enableBlend();
		RenderSystem.defaultBlendFunc();
		RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);

		layer(g, SKY, w, h, s, 0.0F);
		float drift = (t * CLOUD_SPEED) % LW;
		float cx = base * 0.12F;
		layer(g, CLOUDS, w, h, s, cx - drift);
		layer(g, CLOUDS, w, h, s, cx - drift + LW);
		if (atmosphere)
			aurora(g, w, h, t, shift * 0.1F);
		layer(g, MOUNTAINS, w, h, s, base * 0.30F);
		layer(g, CASTLE, w, h, s, base * 0.50F);
		layer(g, VILLAGE, w, h, s, base * 0.75F);
		layer(g, FOREST, w, h, s, base * 1.00F);
		layer(g, FOREGROUND, w, h, s, base * 1.70F);
		if (atmosphere) {
			grade(g, w, h);
			rays(g, w, h, t, shift * 0.2F);
			motes(g, w, h, t, shift);
		}
		layer(g, VIGNETTE, w, h, s, 0.0F);
	}

	private static void layer(GuiGraphics g, ResourceLocation tex, int w, int h, float s, float xArt) {
		float x0 = (w - VIS_W * s) / 2.0F - MARGIN * s + xArt * s;
		float y0 = h - LH * s;
		g.pose().pushPose();
		g.pose().translate(x0, y0, 0.0F);
		g.pose().scale(s, s, 1.0F);
		g.blit(tex, 0, 0, 0.0F, 0.0F, LW, LH, LW, LH);
		g.pose().popPose();
	}

	// ---------------------------------------------------------------
	//  Atmosphere (translucent shapes only)
	// ---------------------------------------------------------------
	/** Three slow, wavy colour bands in the sky (cyan, violet, magenta). Drawn before the mountains so they are occluded. */
	private static void aurora(GuiGraphics g, int w, int h, float t, float shift) {
		int[] cols = {UiKit.CYAN, UiKit.VIOLET, UiKit.MAGENTA};
		int step = Math.max(4, w / 120);
		int halfH = Math.max(6, (int) (h * 0.07F));
		for (int b = 0; b < 3; b++) {
			float baseY = h * (0.16F + 0.09F * b);
			float amp = h * 0.035F;
			for (int x = 0; x < w; x += step) {
				float y = baseY + (float) Math.sin(x * 0.012F + t * (0.25F + 0.07F * b) + b * 2.1F) * amp;
				float edge = (float) Math.sin(Math.PI * x / w);
				int a = (int) (34.0F * edge * (0.65F + 0.35F * (float) Math.sin(t * 0.4F + b + x * 0.004F)));
				if (a < 3)
					continue;
				int iy = (int) (y + shift * (0.4F + 0.2F * b));
				g.fillGradient(x, iy - halfH, x + step, iy, UiKit.argb(cols[b], 0), UiKit.argb(cols[b], a));
				g.fillGradient(x, iy, x + step, iy + halfH, UiKit.argb(cols[b], a), UiKit.argb(cols[b], 0));
			}
		}
	}

	/** Colour grading: violet-blue at the top, warm magenta-purple towards the bottom. */
	private static void grade(GuiGraphics g, int w, int h) {
		g.fillGradient(0, 0, w, (int) (h * 0.65F), UiKit.argb(UiKit.VIOLET, 0x58), UiKit.argb(UiKit.ELECTRIC_BLUE, 0x10));
		g.fillGradient(0, (int) (h * 0.5F), w, h, UiKit.argb(UiKit.MAGENTA, 0x00), UiKit.argb(0x3A1070, 0x66));
	}

	/** Three diagonal light shafts from the upper left, slowly breathing. Each shaft fades out downwards. */
	private static void rays(GuiGraphics g, int w, int h, float t, float shift) {
		for (int i = 0; i < 3; i++) {
			float x0 = w * (0.08F + 0.22F * i) + (float) Math.sin(t * 0.12F + i) * w * 0.02F + shift;
			int bw = (int) (w * (0.07F + 0.02F * i));
			int a = (int) (22.0F + 12.0F * (float) Math.sin(t * 0.5F + i * 1.7F));
			int col = i == 1 ? 0xBFE9FF : 0xFFE6B0;
			int len = (int) (h * 1.4F);
			int n = 24;
			int cw = Math.max(1, bw / n);
			g.pose().pushPose();
			g.pose().translate(x0, -h * 0.1F, 0.0F);
			g.pose().mulPose(Axis.ZP.rotationDegrees(-24.0F));
			for (int c = 0; c < n; c++) {
				float u = (c + 0.5F) / n;
				float prof = 1.0F - Math.abs(2.0F * u - 1.0F);
				int ca = (int) (a * prof);
				if (ca < 2)
					continue;
				int cx = -bw / 2 + c * cw;
				g.fillGradient(cx, 0, cx + cw, len, UiKit.argb(col, ca), UiKit.argb(col, 0));
			}
			g.pose().popPose();
		}
	}

	private static float frac(double v) {
		return (float) (v - Math.floor(v));
	}

	/** Floating motes: positions are a pure function of time (no state), so nothing to update or reset. */
	private static void motes(GuiGraphics g, int w, int h, float t, float shift) {
		for (int i = 0; i < 44; i++) {
			float sa = frac(Math.sin(i * 12.9898) * 43758.5453);
			float sb = frac(Math.sin(i * 78.233) * 12345.6789);
			float sc = frac(Math.sin(i * 39.346) * 9876.5432);
			float yy = 1.0F - frac(sb + t * (0.012F + 0.025F * sc)); // 1 = bottom, 0 = top
			float x = (sa + (float) Math.sin(t * 0.2F + i) * 0.015F) * w + shift * (0.4F + sc * 1.2F);
			float y = yy * h;
			float tw = 0.5F + 0.5F * (float) Math.sin(t * (1.5F + sc * 2.0F) + i * 3.1F);
			int col = switch (i % 4) {
				case 0 -> UiKit.GOLD_LIGHT;
				case 1 -> UiKit.CYAN;
				case 2 -> UiKit.MAGENTA;
				default -> 0xFFFFFFFF;
			};
			int a = (int) (200.0F * tw * Math.min(1.0F, yy * 4.0F) * Math.min(1.0F, (1.0F - yy) * 4.0F));
			if (a < 4)
				continue;
			int sz = sc > 0.7F ? 2 : 1;
			int ix = (int) x, iy = (int) y;
			g.fill(ix, iy, ix + sz, iy + sz, UiKit.argb(col, a));
			if (sz == 2) {
				int ha = a / 3;
				g.fill(ix - 1, iy, ix, iy + sz, UiKit.argb(col, ha));
				g.fill(ix + sz, iy, ix + sz + 1, iy + sz, UiKit.argb(col, ha));
				g.fill(ix, iy - 1, ix + sz, iy, UiKit.argb(col, ha));
				g.fill(ix, iy + sz, ix + sz, iy + sz + 1, UiKit.argb(col, ha));
			}
		}
	}
}
