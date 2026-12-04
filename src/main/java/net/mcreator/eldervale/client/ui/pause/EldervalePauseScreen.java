package net.mcreator.eldervale.client.ui.pause;

import java.util.ArrayList;
import java.util.List;

import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.api.distmarker.Dist;

import net.minecraft.util.Mth;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.network.chat.Component;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.Minecraft;

import com.mojang.blaze3d.systems.RenderSystem;

import net.mcreator.eldervale.client.party.PartyGfx;
import net.mcreator.eldervale.client.ui.kit.EldervaleButton;
import net.mcreator.eldervale.client.ui.kit.SectionButton;
import net.mcreator.eldervale.client.ui.kit.UiKit;
import net.mcreator.eldervale.client.ui.rpg.RpgMenuScreen;
import net.mcreator.eldervale.network.EldervaleModVariables;

/**
 * Replaces the vanilla pause screen (ESC).
 * As in the title screen, the vanilla actions are NOT re-implemented: a vanilla {@link PauseScreen} is initialised
 * off-screen and each Eldervale button forwards its click to the matching vanilla button
 * (return to game, advancements, statistics, options, open to LAN, save and quit / disconnect).
 *
 * Phase 4 (restyle, revised after the concept image): only rendering changed (ornate screen frame, tinted backdrop, class-coloured glow, glass panel, divider, rail
 * behind the section shortcuts, short fade-in, red tint on the leave button, gold tint on Character Menu).
 * Rows, callbacks, forwarding and the "once" protection on leaving the world are untouched.
 */
@EventBusSubscriber(value = Dist.CLIENT)
public class EldervalePauseScreen extends Screen {

	/** Set to false to get the vanilla pause screen back without removing any code. */
	private static final boolean ENABLED = true;

	private static final int WIN_W = 244;
	private static final int BTN_W = 220, BTN_H = 20, GAP = 4;
	private static final int DANGER = 0xFF5A5A;

	@SubscribeEvent
	public static void onOpening(ScreenEvent.Opening event) {
		if (ENABLED && event.getNewScreen() instanceof PauseScreen && Minecraft.getInstance().player != null) {
			event.setNewScreen(new EldervalePauseScreen());
		}
	}

	private int winX, winY, winH;
	private int railX, railY, railW, railH;
	private final List<AbstractWidget> fadeWidgets = new ArrayList<>();
	private final long openedAt = System.nanoTime();

	public EldervalePauseScreen() {
		super(Component.translatable("menu.paused"));
	}

	@Override
	public boolean isPauseScreen() {
		return true;
	}

	// ---------------------------------------------------------------
	@Override
	protected void init() {
		fadeWidgets.clear();
		PauseScreen vanilla = new PauseScreen(true);
		vanilla.init(this.minecraft, this.width, this.height);

		Button back = find(vanilla, "menu.returnToGame");
		Button adv = find(vanilla, "gui.advancements");
		Button stats = find(vanilla, "gui.stats");
		Button opt = find(vanilla, "menu.options");
		Button lan = find(vanilla, "menu.shareToLan");
		Button quit = find(vanilla, "menu.returnToMenu", "menu.disconnect");

		// rows: each is one full-width button or two half-width buttons
		List<EldervaleButton[]> rows = new ArrayList<>();
		if (back != null)
			rows.add(new EldervaleButton[]{forward(back, false, BTN_W)});
		rows.add(new EldervaleButton[]{new EldervaleButton(0, 0, BTN_W, BTN_H, UiKit.title("RPG Menu"), b -> this.minecraft.setScreen(new RpgMenuScreen(this, null))).accent(UiKit.GOLD_LIGHT)});
		if (adv != null && stats != null)
			rows.add(new EldervaleButton[]{forward(adv, false, (BTN_W - GAP) / 2), forward(stats, false, (BTN_W - GAP) / 2)});
		if (opt != null)
			rows.add(new EldervaleButton[]{new EldervaleButton(0, 0, BTN_W, BTN_H, UiKit.title("Settings"), b -> this.minecraft.setScreen(new net.mcreator.eldervale.client.ui.settings.EldervaleSettingsScreen(this)))});
		if (lan != null)
			rows.add(new EldervaleButton[]{forward(lan, false, BTN_W)});
		if (quit != null)
			rows.add(new EldervaleButton[]{forward(quit, true, BTN_W)});

		// window geometry
		int headerH = 36, iconsH = 24 + 14;
		winH = 14 + headerH + iconsH + rows.size() * (BTN_H + GAP) + 10;
		winX = (this.width - WIN_W) / 2;
		winY = Math.max(4, (this.height - winH) / 2);

		// section shortcuts: open the RPG menu directly at that section
		int sx = winX + (WIN_W - (8 * 24 + 7 * 4)) / 2;
		int sy = winY + 14 + headerH;
		railX = sx - 3;
		railY = sy - 3;
		railW = 8 * 24 + 7 * 4 + 6;
		railH = 30;
		for (RpgMenuScreen.Tab t : RpgMenuScreen.Tab.values()) {
			SectionButton sb = new SectionButton(sx + t.ordinal() * 28, sy, Component.literal(t.label), t.ordinal(), b -> RpgMenuScreen.open(this, t));
			this.addRenderableWidget(sb);
			fadeWidgets.add(sb);
		}

		int y = sy + iconsH;
		int x0 = winX + (WIN_W - BTN_W) / 2;
		for (EldervaleButton[] row : rows) {
			int x = x0;
			for (EldervaleButton b : row) {
				b.setPosition(x, y);
				this.addRenderableWidget(b);
				fadeWidgets.add(b);
				x += b.getWidth() + GAP;
			}
			y += BTN_H + GAP;
		}
	}

	private static Button find(PauseScreen vanilla, String... keys) {
		for (GuiEventListener l : vanilla.children()) {
			if (l instanceof Button b && b.getMessage().getContents() instanceof TranslatableContents tc) {
				for (String k : keys)
					if (k.equals(tc.getKey()))
						return b;
			}
		}
		return null;
	}

	/** once = true: the button is disabled after the click (leaving the world must not run twice). */
	private EldervaleButton forward(Button target, boolean once, int width) {
		EldervaleButton[] self = new EldervaleButton[1];
		self[0] = new EldervaleButton(0, 0, width, BTN_H, UiKit.title(target.getMessage()), btn -> {
			target.onPress();
			if (once)
				self[0].active = false;
		});
		self[0].active = target.active;
		if (once)
			self[0].accent(DANGER); // leaving the world: red glow
		return self[0];
	}

	// ---------------------------------------------------------------
	@Override
	public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
		// violet-tinted darkening of the game behind the menu
		g.fillGradient(0, 0, this.width, this.height, 0x30091325, 0x50050916);
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
		float open = net.mcreator.eldervale.client.ui.settings.RpgPreferences.animations() ? Mth.clamp((System.nanoTime() - openedAt) / 1.0E9F / 0.18F, 0.0F, 1.0F) : 1.0F;
		open = 1.0F - (1.0F - open) * (1.0F - open) * (1.0F - open);
		for (AbstractWidget w : fadeWidgets)
			w.setAlpha(open);

		renderBackground(g, mouseX, mouseY, partialTick);
		// Keep the game world visible behind the framed pause window.

		Minecraft mc = Minecraft.getInstance();
		EldervaleModVariables.PlayerVariables v = mc.player.getData(EldervaleModVariables.PLAYER_VARIABLES);
		int accent = v.PLAYER_CLASS == null || v.PLAYER_CLASS.isEmpty() ? UiKit.GOLD : PartyGfx.classColor(v.PLAYER_CLASS);
		int accentRgb = accent & 0xFFFFFF;

		// class-coloured glow behind and around the window
		UiKit.radialGlow(g, this.width / 2, winY + winH / 2, (int) (WIN_W * 0.65F), (int) (winH * 0.55F), accentRgb, 0.05F * open, 4);
		UiKit.glowRect(g, winX, winY, WIN_W, winH, accentRgb, (0.26F + 0.10F * UiKit.pulse(0.2F)) * open, 4);

		RenderSystem.enableBlend();
		RenderSystem.defaultBlendFunc();
		RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, open);
		UiKit.nineSlice(g, UiKit.PANEL, winX, winY, WIN_W, winH, 0, 0, 32, 32, 32, 32, 8);
		UiKit.nineSlice(g, UiKit.SLOT, railX, railY, railW, railH, 0, 0, 18, 18, 18, 18, 2);
		RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
		UiKit.ornateCorners(g, winX, winY, WIN_W, winH);

		int left = winX + 14, right = winX + WIN_W - 14, y = winY + 12;
		g.drawString(this.font, UiKit.title(mc.player.getGameProfile().getName()), left, y, UiKit.withAlpha(UiKit.TEXT_BRIGHT & 0xFFFFFF, open), true);
		Component lv = UiKit.title("Lv " + (int) Math.round(v.LEVEL));
		g.drawString(this.font, lv, right - this.font.width(lv), y, UiKit.withAlpha(UiKit.GOLD_LIGHT & 0xFFFFFF, open), true);
		Component cls = UiKit.title(PartyGfx.classLabel(v.PLAYER_CLASS));
		g.drawString(this.font, cls, left, y + 13, UiKit.withAlpha(accentRgb, open), true);
		UiKit.divider(g, left, right, winY + 14 + 28, accentRgb);

		super.render(g, mouseX, mouseY, partialTick);
	}
}

