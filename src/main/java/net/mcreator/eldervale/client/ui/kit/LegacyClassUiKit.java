package net.mcreator.eldervale.client.ui.kit;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.Font;

/**
 * Eldervale design system ("Fantasy Glass RPG"): palette, textures, font and small drawing helpers.
 * Client only. Everything here is stateless.
 *
 * Phase 2 of the UI restyle: every public member that existed before is kept unchanged (same names, same texture
 * layouts), so the existing screens keep working. New members are additive (palette, glow, glass panel, divider, gem).
 * NOTE: SkillHud and PlayerHudOutlinedText do NOT use this class and must never be switched to it.
 */
public final class LegacyClassUiKit {

	private LegacyClassUiKit() {
	}

	public static final String NS = "eldervale";

	/** Set to false to fall back to the vanilla font (e.g. if cinzel.ttf is missing). */
	public static final boolean USE_CINZEL = true;
	public static final ResourceLocation FONT = ResourceLocation.fromNamespaceAndPath(NS, "cinzel");

	// ---- textures (assets/eldervale/textures/gui/menu) ----
	public static ResourceLocation tex(String name) {
		return ResourceLocation.fromNamespaceAndPath(NS, "textures/gui/menu/" + name + ".png");
	}

	public static final ResourceLocation BUTTON = tex("legacy_class_button"); // 48x60: normal / hover / disabled, 20px each, border 6
	public static final ResourceLocation PANEL = tex("panel"); // 32x32, border 8
	public static final ResourceLocation CARD = tex("card"); // 32x64: normal / selected, border 4
	public static final ResourceLocation ICONS = tex("icons"); // 48x32: language / accessibility / mods, normal row + hover row
	public static final ResourceLocation TAB = tex("tab"); // 24x72: normal / selected / disabled, 24px each
	public static final ResourceLocation SLOT = tex("slot"); // 18x18 inset slot, border 2
	public static final ResourceLocation RPG_ICONS = tex("rpg_icons"); // 128x32: 8 section icons (16px), normal row + hover row

	// ---- palette (ARGB). Existing text colours: unchanged. ----
	public static final int TEXT = 0xFFD8CDB0; // parchment
	public static final int TEXT_HOVER = 0xFFE3CF93; // antique gold
	public static final int TEXT_DIM = 0xFF8A8296;
	public static final int TEXT_DISABLED = 0xFF5A566A;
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
	public static final int GLASS_TOP = 0xE03A2678;
	public static final int GLASS_BOTTOM = 0xF00E0A24;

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
		g.fill(x - 1, y - 1, x + w + 1, y + h + 1, FRAME_DARK);
		g.fill(x, y, x + w, y + h, GOLD_DARK);
		g.fill(x + 1, y + 1, x + w - 1, y + h - 1, GOLD);
		g.fillGradient(x + 2, y + 2, x + w - 2, y + h - 2, GLASS_TOP, GLASS_BOTTOM);
		int ac = argb(accentRgb, 0x70);
		g.fill(x + 3, y + 3, x + w - 3, y + 4, ac);
		g.fill(x + 3, y + h - 4, x + w - 3, y + h - 3, ac);
		g.fill(x + 3, y + 4, x + 4, y + h - 4, ac);
		g.fill(x + w - 4, y + 4, x + w - 3, y + h - 4, ac);
		g.fillGradient(x + 4, y + 4, x + w - 4, y + 4 + Math.max(4, h / 6), 0x26FFFFFF, 0x00FFFFFF);
		gem(g, x, y, accentRgb);
		gem(g, x + w - 1, y, accentRgb);
		gem(g, x, y + h - 1, accentRgb);
		gem(g, x + w - 1, y + h - 1, accentRgb);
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
	/** 18x18 pixel-art corner (top-left); mirrored for the other corners. G/L/D gold, V/B/C gem, P violet line. */
	private static final String[] CORNER = {
		"LLLLLLLLLLLLLLLL..",
		"LGDGGGGGGGGGGGLLL.",
		"LDDDDGDDDDGDDDDL..",
		"LGDGGGDDPPLLP.....",
		"LGDGGDGPD.L.......",
		"LGGGDGPBPD........",
		"LGDDGVVBBPD.......",
		"LGDDPVVVVPD.......",
		"LGDPDPVVPD........",
		"LGDP.DPPD.........",
		"LGGLL.DD..........",
		"LGDL..............",
		"LGDP..............",
		"LGD...............",
		"LLD...............",
		"LLL...............",
		".L................",
		".................."
	};

	private static int cornerColor(char c) {
		return switch (c) {
			case 'G' -> 0xFFC9A45A;
			case 'L' -> 0xFFFAE08C;
			case 'D' -> 0xFF7A5A1E;
			case 'V' -> 0xFF7850EB;
			case 'B' -> 0xFF5A96FF;
			case 'C' -> 0xFFBEF0FF;
			case 'P' -> 0xFF9664E6;
			default -> 0;
		};
	}

	/** Draws one corner ornament with its origin at (cx, cy); sx / sy (+1 or -1) mirror it horizontally / vertically. */
	public static void ornateCorner(GuiGraphics g, int cx, int cy, int sx, int sy) {
		for (int row = 0; row < CORNER.length; row++) {
			String line = CORNER[row];
			int col = 0;
			while (col < line.length()) {
				char ch = line.charAt(col);
				int run = 1;
				while (col + run < line.length() && line.charAt(col + run) == ch)
					run++;
				if (ch != '.') {
					int x0 = sx > 0 ? cx + col : cx - col - run;
					int x1 = sx > 0 ? cx + col + run : cx - col;
					int y0 = sy > 0 ? cy + row : cy - row - 1;
					g.fill(x0, y0, x1, y0 + 1, cornerColor(ch));
				}
				col += run;
			}
		}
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
		banner(g, cx, y, w, h, 0xFF38227E, 0xFF100A2A, 0.9F, true);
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
		glowRect(g, 0, 0, w, h, accentRgb, 0.20F + 0.08F * pulse(0.2F), 5);
		g.fill(-3, -3, w + 3, h + 3, FRAME_DARK);
		g.fill(-2, -2, w + 2, h + 2, GOLD_DARK);
		g.fill(-1, -1, w + 1, h + 1, GOLD);
		g.fill(0, 0, w, h, FRAME_DARK);
		g.fillGradient(2, 2, w - 2, h - 2, 0xFF1F1648, 0xFF0A0620);
		g.fillGradient(2, 2, w - 2, 28, 0x30FFFFFF, 0x00FFFFFF);
		outline(g, 3, 3, w - 6, h - 6, argb(0x9664E6, 0x90));
		outline(g, 4, 4, w - 8, h - 8, argb(0x7850EB, 0x40));
		ornateCorners(g, 0, 0, w, h);
	}

	/** Recessed box with a violet outline and a gold hairline on top (replaces the plain dark inset). */
	public static void insetBox(GuiGraphics g, int x, int y, int w, int h) {
		g.fillGradient(x, y, x + w, y + h, 0x60120C2C, 0x70080518);
		outline(g, x, y, w, h, argb(0x9664E6, 0x78));
		g.fill(x, y, x + w, y + 1, 0x90C9A24A);
		g.fill(x, y + h - 1, x + w, y + h, 0x50C9A24A);
	}

	// ---- 9-slice ----
	/**
	 * Draws a region of a texture as a 9-slice: corners keep their size, edges and centre stretch.
	 * (u, v, sw, sh) is the source region inside a texture of size (tw, th); b is the border in pixels.
	 */
	public static void nineSlice(GuiGraphics g, ResourceLocation t, int x, int y, int w, int h, int u, int v, int sw, int sh, int tw, int th, int b) {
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

	/** Square section tab (24x24) with its icon. state: 0 normal, 1 selected/hover, 2 disabled. icon: 0..7 (see RPG_ICONS). */
	public static void drawSectionTab(GuiGraphics g, int x, int y, int state, int icon, boolean hot) {
		if (hot && state != 2)
			glowRect(g, x, y, 24, 24, CYAN, 0.30F, 2);
		g.blit(TAB, x, y, 0.0F, state * 24.0F, 24, 24, 24, 72);
		g.blit(RPG_ICONS, x + 4, y + 4, icon * 16.0F, hot ? 16.0F : 0.0F, 16, 16, 128, 32);
	}
}
