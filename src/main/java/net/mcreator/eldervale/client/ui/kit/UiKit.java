package net.mcreator.eldervale.client.ui.kit;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.Font;

import com.mojang.blaze3d.systems.RenderSystem;

/**
 * Eldervale design system ("Fantasy Glass RPG"): palette, textures, font and small drawing helpers.
 * Client only. Everything here is stateless.
 *
 * Phase 2 of the UI restyle: every public member that existed before is kept unchanged (same names, same texture
 * layouts), so the existing screens keep working. New members are additive (palette, glow, glass panel, divider, gem).
 * NOTE: SkillHud and PlayerHudOutlinedText do NOT use this class and must never be switched to it.
 */
public final class UiKit {

	private UiKit() {
	}

	public static final String NS = "eldervale";

	/** Set to false to fall back to the vanilla font (e.g. if cinzel.ttf is missing). */
	public static final boolean USE_CINZEL = true;
	public static final ResourceLocation FONT = ResourceLocation.fromNamespaceAndPath(NS, "cinzel");

	// ---- textures (assets/eldervale/textures/gui/menu) ----
	public static ResourceLocation tex(String name) {
		return ResourceLocation.fromNamespaceAndPath(NS, "textures/gui/menu/" + name + ".png");
	}

	public static final ResourceLocation BUTTON = tex("button"); // 48x60: normal / hover / disabled, 20px each, border 6
	public static final ResourceLocation PANEL = tex("panel"); // 32x32, border 8
	public static final ResourceLocation CARD = tex("card"); // 32x64: normal / selected, border 4
	public static final ResourceLocation ICONS = tex("icons"); // 48x32: language / accessibility / mods, normal row + hover row
	public static final ResourceLocation TAB = tex("tab"); // 24x72: normal / selected / disabled, 24px each
	public static final ResourceLocation SLOT = tex("slot"); // 18x18 inset slot, border 2
	public static final ResourceLocation MAIN_ICONS = tex("main_icons"); // 64x16 logical: sword, party, settings, exit
	public static final ResourceLocation GLASS_CORNER = tex("glass_corner"); // 36x36 logical, four 18x18 corners
	public static final ResourceLocation RPG_ICONS = tex("rpg_icons"); // 128x32: 8 section icons (16px), normal row + hover row

	// ---- palette (ARGB). Existing text colours: unchanged. ----
	public static final int TEXT = 0xFFF0E8D6; // parchment
	public static final int TEXT_HOVER = 0xFFFFE6B4; // antique gold
	public static final int TEXT_DIM = 0xFFA8B5D1;
	public static final int TEXT_DISABLED = 0xFF77829B;
	public static final int GOLD = 0xFFC9A45A;

	// ---- palette additions (design system) ----
	public static final int TEXT_BRIGHT = 0xFFFFF4D0; // hovered / selected titles
	public static final int GOLD_LIGHT = 0xFFF2D27A;
	public static final int GOLD_DARK = 0xFF7A5A1E;
	public static final int FRAME_DARK = 0xFF0B0810;
	public static final int ELECTRIC_BLUE = 0xFF3C6EFF;
	public static final int VIOLET = 0xFF7A3CE0;
	public static final int CYAN = 0xFF50DCFF;
	public static final int MAGENTA = 0xFFE646C8;
	public static final int LAVENDER = 0xFFB48CFF; // default hover glow of buttons (purple scheme of the concept)
	/** Fantasy glass body: semi-transparent indigo, lighter at the top. */
	public static final int GLASS_TOP = 0xB0223F70;
	public static final int GLASS_BOTTOM = 0xCA09172E;

	// ---- text ----
	/** Component rendered with Cinzel (titles, logo line, buttons). */
	public static MutableComponent title(Component c) {
		MutableComponent m = c.copy();
		return USE_CINZEL ? m.withStyle(s -> s.withFont(FONT)) : m;
	}

	public static MutableComponent title(String literal) {
		return title(Component.literal(literal));
	}

	public static int withAlpha(int rgb, float alpha) {
		int a = Math.max(4, Math.min(255, (int) (alpha * 255.0F)));
		return (a << 24) | (rgb & 0xFFFFFF);
	}

	public static int lerpColor(int c1, int c2, float t) {
		int r = (int) (((c1 >> 16) & 255) + (((c2 >> 16) & 255) - ((c1 >> 16) & 255)) * t);
		int g = (int) (((c1 >> 8) & 255) + (((c2 >> 8) & 255) - ((c1 >> 8) & 255)) * t);
		int b = (int) ((c1 & 255) + ((c2 & 255) - (c1 & 255)) * t);
		return (r << 16) | (g << 8) | b;
	}

	/** Centered text with extra pixels between letters (used for the tagline). */
	public static void drawSpaced(GuiGraphics g, Font font, String text, int centerX, int y, int color, int spacing, boolean shadow) {
		int total = 0;
		Component[] parts = new Component[text.length()];
		for (int i = 0; i < text.length(); i++) {
			parts[i] = title(String.valueOf(text.charAt(i)));
			total += font.width(parts[i]) + (i < text.length() - 1 ? spacing : 0);
		}
		int x = centerX - total / 2;
		for (Component p : parts) {
			g.drawString(font, p, x, y, color, shadow);
			x += font.width(p) + spacing;
		}
	}

	// ---------------------------------------------------------------
	//  Colour helpers (new)
	// ---------------------------------------------------------------
	/** rgb + explicit alpha 0..255 (unlike withAlpha there is no minimum alpha). */
	public static int argb(int rgb, int alpha) {
		return (Math.max(0, Math.min(255, alpha)) << 24) | (rgb & 0xFFFFFF);
	}

	/** Darkens (f < 1) or brightens (f > 1) an RGB colour. */
	public static int shade(int rgb, float f) {
		int r = Math.min(255, (int) (((rgb >> 16) & 255) * f));
		int gr = Math.min(255, (int) (((rgb >> 8) & 255) * f));
		int b = Math.min(255, (int) ((rgb & 255) * f));
		return (r << 16) | (gr << 8) | b;
	}

	/** Interpolates all four ARGB channels. */
	public static int lerpArgb(int c1, int c2, float t) {
		int a = (int) (((c1 >>> 24) & 255) + (((c2 >>> 24) & 255) - ((c1 >>> 24) & 255)) * t);
		return (a << 24) | lerpColor(c1, c2, t);
	}

	/** Smooth 0..1 oscillation, for glows and pulses. */
	public static float pulse(float hertz) {
		return (float) (0.5 + 0.5 * Math.sin(System.currentTimeMillis() / 1000.0 * hertz * Math.PI * 2.0));
	}

	// ---------------------------------------------------------------
	//  Drawing helpers (new)
	// ---------------------------------------------------------------
	public static void diamond(GuiGraphics g, int cx, int cy, int r, int color) {
		for (int i = -r; i <= r; i++) {
			int half = r - Math.abs(i);
			g.fill(cx - half, cy + i, cx + half + 1, cy + i + 1, color);
		}
	}

	/** Small jewel: dark setting, coloured body, white glint. */
	public static void gem(GuiGraphics g, int cx, int cy, int rgb) {
		diamond(g, cx, cy, 4, FRAME_DARK);
		diamond(g, cx, cy, 3, GOLD);
		diamond(g, cx, cy, 2, 0xFF000000 | rgb);
		g.fill(cx - 1, cy - 1, cx, cy, 0xCCFFFFFF);
	}

	/** Soft glow outside a rectangle: a few 1px rings that fade out. strength 0..1, radius in pixels. */
	public static void glowRect(GuiGraphics g, int x, int y, int w, int h, int rgb, float strength, int radius) {
		if (strength <= 0.01F || radius <= 0)
			return;
		for (int i = 1; i <= radius; i++) {
			float f = 1.0F - (i - 1) / (float) radius;
			int a = (int) (255.0F * strength * f * f);
			if (a < 3)
				continue;
			int c = (Math.min(255, a) << 24) | (rgb & 0xFFFFFF);
			g.fill(x - i, y - i, x + w + i, y - i + 1, c);
			g.fill(x - i, y + h + i - 1, x + w + i, y + h + i, c);
			g.fill(x - i, y - i + 1, x - i + 1, y + h + i - 1, c);
			g.fill(x + w + i - 1, y - i + 1, x + w + i, y + h + i - 1, c);
		}
	}

	/** Horizontal gradient (vanilla only has a vertical one). Drawn in at most 48 column bands. */
	public static void gradientH(GuiGraphics g, int x, int y, int w, int h, int c1, int c2) {
		if (w <= 0 || h <= 0)
			return;
		int steps = Math.min(w, 48);
		for (int i = 0; i < steps; i++) {
			int sx = x + w * i / steps;
			int ex = x + w * (i + 1) / steps;
			if (ex <= sx)
				continue;
			g.fill(sx, y, ex, y + h, lerpArgb(c1, c2, steps == 1 ? 0.0F : i / (float) (steps - 1)));
		}
	}

	/** Thin ornamental rule with a diamond in the middle, fading at both ends. */
	public static void divider(GuiGraphics g, int x1, int x2, int y, int rgb) {
		int mid = (x1 + x2) / 2;
		gradientH(g, x1, y, mid - x1 - 5, 1, argb(rgb, 0), argb(rgb, 0xC0));
		gradientH(g, mid + 6, y, x2 - mid - 6, 1, argb(rgb, 0xC0), argb(rgb, 0));
		diamond(g, mid, y, 3, FRAME_DARK);
		diamond(g, mid, y, 2, 0xFF000000 | rgb);
	}

	/**
	 * Procedural fantasy glass panel for areas that do not fit the 9-slice PANEL texture (any size, any accent colour):
	 * metallic frame, translucent gradient body, light sheen, inner accent line and corner gems.
	 */
	public static void glassPanel(GuiGraphics g, int x, int y, int w, int h, int accentRgb) {
		glowRect(g, x, y, w, h, accentRgb, 0.12F, 3);
		nineSlice(g, PANEL, x, y, w, h, 0, 0, 32, 32, 32, 32, 8);
		if (w >= 40 && h >= 40)
			ornateCorners(g, x, y, w, h);
	}

	/**
	 * Soft elliptical glow made of stacked ellipses (centre brightest). Rectangular fills only, rows of 2px:
	 * cheap enough to draw every frame. strength 0..1, layers 6..12 look smooth.
	 */
	public static void radialGlow(GuiGraphics g, int cx, int cy, int rx, int ry, int rgb, float strength, int layers) {
		if (strength <= 0.01F || layers <= 0 || rx <= 0 || ry <= 0)
			return;
		int a = Math.max(1, (int) (255.0F * strength / layers));
		int c = argb(rgb, a);
		for (int l = 1; l <= layers; l++) {
			float k = l / (float) layers;
			int lrx = (int) (rx * k), lry = (int) (ry * k);
			for (int dy = -lry; dy < lry; dy += 2) {
				float f = dy / (float) lry;
				int half = (int) (lrx * Math.sqrt(Math.max(0.0F, 1.0F - f * f)));
				if (half > 0)
					g.fill(cx - half, cy + dy, cx + half, cy + dy + 2, c);
			}
		}
	}

	/**
	 * Light translucent plate for menus drawn over a scene: glass body (opacity 0..1), thin gold frame,
	 * accent inner line, top sheen and small gold corner brackets. No gems, so it stays discreet behind buttons.
	 */
	public static void plate(GuiGraphics g, int x, int y, int w, int h, int accentRgb, float opacity) {
		if (opacity <= 0.01F || w < 8 || h < 8)
			return;
		int ft = argb(FRAME_DARK, (int) (150 * opacity));
		g.fill(x - 1, y - 1, x + w + 1, y + h + 1, ft);
		g.fillGradient(x, y, x + w, y + h, argb(0x2C1E64, (int) (170 * opacity)), argb(0x0A0818, (int) (205 * opacity)));
		int gold = argb(GOLD, (int) (200 * opacity));
		g.fill(x, y, x + w, y + 1, gold);
		g.fill(x, y + h - 1, x + w, y + h, gold);
		g.fill(x, y + 1, x + 1, y + h - 1, gold);
		g.fill(x + w - 1, y + 1, x + w, y + h - 1, gold);
		int ac = argb(accentRgb, (int) (90 * opacity));
		g.fill(x + 2, y + 2, x + w - 2, y + 3, ac);
		g.fill(x + 2, y + h - 3, x + w - 2, y + h - 2, ac);
		g.fillGradient(x + 3, y + 3, x + w - 3, y + 3 + Math.max(4, h / 8), argb(0xFFFFFF, (int) (30 * opacity)), argb(0xFFFFFF, 0));
		int br = argb(GOLD_LIGHT, (int) (255 * opacity));
		for (int i = 0; i < 6; i++) {
			g.fill(x - 1 + i, y - 1, x + i, y, br);
			g.fill(x + w - i, y - 1, x + w + 1 - i, y, br);
			g.fill(x - 1 + i, y + h, x + i, y + h + 1, br);
			g.fill(x + w - i, y + h, x + w + 1 - i, y + h + 1, br);
		}
		for (int i = 0; i < 6; i++) {
			g.fill(x - 1, y - 1 + i, x, y + i, br);
			g.fill(x + w, y - 1 + i, x + w + 1, y + i, br);
			g.fill(x - 1, y + h - i, x, y + h + 1 - i, br);
			g.fill(x + w, y + h - i, x + w + 1, y + h + 1 - i, br);
		}
	}

	/** Centered, letter-spaced text whose colour goes from c1 (left) to c2 (right). alpha 0..1 multiplies the result. */
	public static void drawSpacedGradient(GuiGraphics g, Font font, String text, int centerX, int y, int c1, int c2, int spacing, float alpha, boolean shadow) {
		int n = text.length();
		int total = 0;
		Component[] parts = new Component[n];
		for (int i = 0; i < n; i++) {
			parts[i] = title(String.valueOf(text.charAt(i)));
			total += font.width(parts[i]) + (i < n - 1 ? spacing : 0);
		}
		int x = centerX - total / 2;
		for (int i = 0; i < n; i++) {
			int rgb = lerpColor(c1 & 0xFFFFFF, c2 & 0xFFFFFF, n <= 1 ? 0.0F : i / (float) (n - 1));
			g.drawString(font, parts[i], x, y, withAlpha(rgb, alpha), shadow);
			x += font.width(parts[i]) + spacing;
		}
	}

	// ---------------------------------------------------------------
	//  Ornate frame pieces (Phase 4 revision: purple / gold filigree)
	// ---------------------------------------------------------------
	/** Draws one corner ornament with its origin at (cx, cy); sx / sy (+1 or -1) mirror it horizontally / vertically. */
	public static void ornateCorner(GuiGraphics g, int cx, int cy, int sx, int sy) {
		RenderSystem.enableBlend();
		RenderSystem.defaultBlendFunc();
		int u = sx > 0 ? 0 : 18, v = sy > 0 ? 0 : 18;
		g.blit(GLASS_CORNER, sx > 0 ? cx : cx - 18, sy > 0 ? cy : cy - 18,
				(float) u, (float) v, 18, 18, 36, 36);
	}

	/** Corner ornaments for a rectangle, centred on its frame line. */
	public static void ornateCorners(GuiGraphics g, int x, int y, int w, int h) {
		ornateCorner(g, x - 2, y - 2, 1, 1);
		ornateCorner(g, x + w + 2, y - 2, -1, 1);
		ornateCorner(g, x - 2, y + h + 2, 1, -1);
		ornateCorner(g, x + w + 2, y + h + 2, -1, -1);
	}

	private static void outline(GuiGraphics g, int x, int y, int w, int h, int color) {
		g.fill(x, y, x + w, y + 1, color);
		g.fill(x, y + h - 1, x + w, y + h, color);
		g.fill(x, y + 1, x + 1, y + h - 1, color);
		g.fill(x + w - 1, y + 1, x + w, y + h - 1, color);
	}

	/** Thin gold / violet frame around the whole screen with corner filigree and a diamond at the middle of each side. */
	public static void screenFrame(GuiGraphics g, int w, int h) {
		int m = 6;
		outline(g, m, m, w - 2 * m, h - 2 * m, argb(FRAME_DARK, 200));
		outline(g, m + 1, m + 1, w - 2 * m - 2, h - 2 * m - 2, GOLD_DARK);
		outline(g, m + 2, m + 2, w - 2 * m - 4, h - 2 * m - 4, GOLD);
		outline(g, m + 3, m + 3, w - 2 * m - 6, h - 2 * m - 6, argb(0x9664E6, 140));
		outline(g, m + 4, m + 4, w - 2 * m - 8, h - 2 * m - 8, argb(0x7850EB, 60));
		ornateCorners(g, m + 1, m + 1, w - 2 * m - 2, h - 2 * m - 2);
		int[][] mids = {{w / 2, m + 2}, {w / 2, h - m - 3}, {m + 2, h / 2}, {w - m - 3, h / 2}};
		for (int[] p : mids) {
			diamond(g, p[0], p[1], 4, FRAME_DARK);
			diamond(g, p[0], p[1], 3, GOLD);
			diamond(g, p[0], p[1], 1, 0xFF9664E6);
		}
	}

	/** Pointed-end title plate (like the concept's WORLD SELECT banner): dark violet body, gold edge, diamond underneath. */
	public static void banner(GuiGraphics g, int cx, int y, int w, int h) {
		banner(g, cx, y, w, h, 0xF0243A69, 0xF00B1635, 0.9F, true);
	}

	/**
	 * Pointed plate with custom body colours (top / bottom ARGB). taper 0..1 sets how far the ends are cut
	 * (0.9 = strong points as in a banner, about 0.35 = a gentle button shape); underGem draws the small diamond below.
	 */
	public static void banner(GuiGraphics g, int cx, int y, int w, int h, int topColor, int bottomColor, float taper, boolean underGem) {
		int x0 = cx - w / 2;
		int tip = h / 2;
		for (int row = 0; row < h; row++) {
			float dy = Math.abs(row + 0.5F - h / 2.0F) / (h / 2.0F);
			int inset = (int) (tip * dy * taper);
			int l = x0 + inset, r = x0 + w - inset;
			int body = lerpArgb(topColor, bottomColor, row / (float) Math.max(1, h - 1));
			g.fill(l - 1, y + row, r + 1, y + row + 1, FRAME_DARK);
			g.fill(l, y + row, r, y + row + 1, body);
			g.fill(l, y + row, l + 2, y + row + 1, GOLD);
			g.fill(r - 2, y + row, r, y + row + 1, GOLD);
		}
		int tl = x0 + (int) (tip * taper), tr = x0 + w - (int) (tip * taper);
		g.fill(tl, y, tr, y + 1, GOLD_LIGHT);
		g.fill(tl, y + 1, tr, y + 2, argb(0x9664E6, 150));
		g.fill(tl, y + h - 2, tr, y + h - 1, argb(0x9664E6, 110));
		g.fill(tl, y + h - 1, tr, y + h, GOLD_DARK);
		if (underGem) {
			diamond(g, cx, y + h, 3, FRAME_DARK);
			diamond(g, cx, y + h, 2, GOLD);
		}
	}

	/**
	 * Main window for pop-up screens drawn under a scaled pose (origin 0,0, size w x h): accent glow, gold frame,
	 * deep violet body, sheen, inner violet lines and the corner filigree. Same look as the class selection screen.
	 */
	public static void richWindow(GuiGraphics g, int w, int h, int accentRgb) {
		glassPanel(g, 0, 0, w, h, accentRgb);
	}

	/** Recessed box with a violet outline and a gold hairline on top (replaces the plain dark inset). */
	public static void insetBox(GuiGraphics g, int x, int y, int w, int h) {
		nineSlice(g, CARD, x, y, w, h, 0, 0, 32, 32, 32, 64, 4);
	}

	// ---- 9-slice ----
	/**
	 * Draws a region of a texture as a 9-slice: corners keep their size, edges and centre stretch.
	 * (u, v, sw, sh) is the source region inside a texture of size (tw, th); b is the border in pixels.
	 */
	public static void nineSlice(GuiGraphics g, ResourceLocation t, int x, int y, int w, int h, int u, int v, int sw, int sh, int tw, int th, int b) {
		if (w <= 0 || h <= 0)
			return;
		RenderSystem.enableBlend();
		RenderSystem.defaultBlendFunc();
		if (w < 2 * b || h < 2 * b) {
			g.blit(t, x, y, w, h, (float) u, (float) v, sw, sh, tw, th);
			return;
		}
		int mw = w - 2 * b, mh = h - 2 * b;
		int smw = sw - 2 * b, smh = sh - 2 * b;
		// corners
		g.blit(t, x, y, b, b, (float) u, (float) v, b, b, tw, th);
		g.blit(t, x + w - b, y, b, b, (float) (u + sw - b), (float) v, b, b, tw, th);
		g.blit(t, x, y + h - b, b, b, (float) u, (float) (v + sh - b), b, b, tw, th);
		g.blit(t, x + w - b, y + h - b, b, b, (float) (u + sw - b), (float) (v + sh - b), b, b, tw, th);
		// edges
		g.blit(t, x + b, y, mw, b, (float) (u + b), (float) v, smw, b, tw, th);
		g.blit(t, x + b, y + h - b, mw, b, (float) (u + b), (float) (v + sh - b), smw, b, tw, th);
		g.blit(t, x, y + b, b, mh, (float) u, (float) (v + b), b, smh, tw, th);
		g.blit(t, x + w - b, y + b, b, mh, (float) (u + sw - b), (float) (v + b), b, smh, tw, th);
		// centre
		g.blit(t, x + b, y + b, mw, mh, (float) (u + b), (float) (v + b), smw, smh, tw, th);
	}

	/** A small branded crest for in-game windows, drawn independently of their interactive contents. */
	public static void windowCrest(GuiGraphics g, Font font, int centerX, int top) {
		banner(g, centerX, top, 116, 19, 0xF0243F68, 0xF00C1533, 0.85F, true);
		Component name = title("Eldervale");
		g.drawString(font, name, centerX - font.width(name) / 2, top + 5, TEXT_BRIGHT, true);
	}

	/** Square section tab (24x24) with its icon. state: 0 normal, 1 selected/hover, 2 disabled. icon: 0..7 (see RPG_ICONS). */
	public static void drawSectionTab(GuiGraphics g, int x, int y, int state, int icon, boolean hot) {
		if (hot && state != 2)
			glowRect(g, x, y, 24, 24, CYAN, 0.30F, 2);
		g.blit(TAB, x, y, 0.0F, state * 24.0F, 24, 24, 24, 72);
		g.blit(RPG_ICONS, x + 4, y + 4, icon * 16.0F, hot ? 16.0F : 0.0F, 16, 16, 128, 32);
	}
}
