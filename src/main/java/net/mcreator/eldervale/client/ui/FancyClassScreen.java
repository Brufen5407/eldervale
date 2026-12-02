package net.mcreator.eldervale.client.ui;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.api.distmarker.Dist;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.core.Holder;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.Minecraft;

import com.mojang.blaze3d.systems.RenderSystem;

import net.mcreator.eldervale.world.inventory.ClassselectionMenu;
import net.mcreator.eldervale.network.EldervaleModVariables;
import net.mcreator.eldervale.network.ClassselectionButtonMessage;
import net.mcreator.eldervale.client.ui.kit.LegacyClassUiKit;
import net.mcreator.eldervale.client.ui.rpg.ClassCatalog;
import net.mcreator.eldervale.stats.ClassProfile;
import net.mcreator.eldervale.client.gui.ClassselectionScreen;

/**
 * Class selection screen (replaces the MCreator ClassselectionScreen when it opens; the menu, the button ids and the
 * ClassselectionButtonMessage are the same as before).
 *
 * Phase 5 (restyle, with the changes the user authorised for this screen):
 *  - Previous / Next / Select are now real widgets (ClassButton): they get their position and size from the same
 *    layout constants and scale as the drawing, so the clickable area can no longer drift away from what is shown.
 *    They also support hover, keyboard focus (TAB) and narration. press() and the packets are unchanged.
 *  - Look: purple / gold, ornate frame, pointed title banner, class-coloured glow, Cinzel headings.
 *  - Data (update after the restyle): stats come from ClassProfile and skills (names, costs, cooldowns, texts) from
 *    ClassCatalog, the same sources the RPG menu uses, so nothing is duplicated here any more. The texts describe what
 *    the gameplay code really does; the COMING SOON labels are gone because every class is implemented.
 */
@EventBusSubscriber(value = Dist.CLIENT)
public class FancyClassScreen extends AbstractContainerScreen<ClassselectionMenu> {

	// Button IDs of the MCreator GUI (if the arrows go the wrong way, swap PREV and NEXT)
	private static final int PREV_ID = 0;
	private static final int NEXT_ID = 1;
	private static final int CONFIRM_ID = 2;

	// ---- Sounds ----
	private static final boolean SOUNDS_ENABLED = true;
	private static final float SOUND_VOLUME = 1.0F; // global multiplier, 0.0 - 1.0

	// ---------------------------------------------------------------
	//  CLASS DATA (presentation only: name, picture, colour). Stats and skills are read from
	//  ClassProfile and ClassCatalog, the single sources shared with the RPG menu.
	//  stats = {HP, DEF %, ATT SPEED, ATT, MANA, MANA REGEN, SPEED}
	// ---------------------------------------------------------------
	private record Cls(String name, String icon, int color) {}

	private static final String[] LABELS = {"HP", "DEF", "ATT SPEED", "ATT", "MANA", "MANA REGEN", "SPEED"};
	private static final int[] STAT_COLORS = {0xE04848, 0x8FA4BF, 0xFFB347, 0xFF6B3D, 0x4AA3FF, 0x55D6E0, 0x6EE06E};
	private static final String[] KINDS = {"SKILL 1", "SKILL 2", "PASSIVE"};

	private static final Cls[] CLASSES = {
			new Cls("PALADIN", "paladin_image.png", 0xF2D27A),
			new Cls("BERSERKER", "berserker_icon.png", 0xE0453A),
			new Cls("RANGER", "ranger_icom.png", 0x5FCF6B),
			new Cls("MAGE", "mage_icon.png", 0x6EA8FF),
			new Cls("ASSASSIN", "assassin_icon.png", 0xA55CFF),
			new Cls("MONK", "monk_icon.png", 0xFFA24A),
			new Cls("WEREWOLF", "werewolf_icon.png", 0xB08E6A),
			new Cls("ALCHEMIST", "alchemist_icon.png", 0x4FE0C0),
			new Cls("SPELLBLADE", "spellblade_icon.png", 0xFF6BD6)};

	private static final ResourceLocation[] ICONS = new ResourceLocation[CLASSES.length];
	private static final double[] MAX = new double[7];
	private static final double[][] STATS = new double[CLASSES.length][7];
	private static final ClassCatalog.Skill[][] SKILLS = new ClassCatalog.Skill[CLASSES.length][];

	static {
		for (int i = 0; i < CLASSES.length; i++) {
			ICONS[i] = ResourceLocation.fromNamespaceAndPath("eldervale", "textures/screens/" + CLASSES[i].icon());
			String id = CLASSES[i].name().toLowerCase(Locale.ROOT);
			ClassProfile p = ClassProfile.get(id);
			if (p != null)
				STATS[i] = new double[]{p.hp(), p.def() * 100.0, p.attSpeed(), p.att(), p.mana(), p.manaRegen(), p.speed()};
			ClassCatalog.Info info = ClassCatalog.get(id);
			SKILLS[i] = info == null ? null : info.skills();
			for (int k = 0; k < 7; k++)
				MAX[k] = Math.max(MAX[k], STATS[i][k]);
		}
	}

	// ---------------------------------------------------------------
	//  Colors and layout (logical units; the whole panel is scaled)
	// ---------------------------------------------------------------
	private static final int PW = 440;
	private static final int PH = 240;

	private static final int FRAME_DARK = 0xFF0B0810;
	private static final int GOLD_LIGHT = 0xFFF2D27A;
	private static final int GOLD = 0xFFC9A24A;
	private static final int GOLD_DARK = 0xFF7A5A1E;
	private static final int BG_TOP = 0xFF1F1648;
	private static final int BG_BOTTOM = 0xFF0A0620;
	private static final int WHITE = 0xFFFFFFFF;
	private static final int BLACK = 0xFF000000;

	// buttons: x, y, width, height in logical units (single source of truth for drawing and clicking)
	private static final int[] BTN_PREV = {14, 186, 22, 18};
	private static final int[] BTN_NEXT = {116, 186, 22, 18};
	private static final int[] BTN_CONFIRM = {140, 210, 160, 22};

	// ---------------------------------------------------------------
	//  Replaces the old MCreator screen when it opens
	// ---------------------------------------------------------------
	@SubscribeEvent
	public static void onOpening(ScreenEvent.Opening event) {
		if (event.getNewScreen() instanceof ClassselectionScreen old) {
			Minecraft mc = Minecraft.getInstance();
			if (mc.player == null)
				return;
			event.setNewScreen(new FancyClassScreen(old.getMenu(), mc.player.getInventory(), old.getTitle()));
		}
	}

	// ---------------------------------------------------------------
	//  Screen state
	// ---------------------------------------------------------------
	private final Player player;
	private final int menuX, menuY, menuZ;

	private int page = -1;
	private int dir = 1;
	private float anim = 1.0F;
	private final double[] cur = new double[7];
	private boolean curInit = false;
	private long lastNanos = 0L;
	private int lastHover = -1;
	private boolean openSoundPlayed = false;
	private final List<ClassButton> buttons = new ArrayList<>();

	public FancyClassScreen(ClassselectionMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title);
		this.player = menu.entity;
		this.menuX = menu.x;
		this.menuY = menu.y;
		this.menuZ = menu.z;
	}

	@Override
	protected void init() {
		super.init();
		if (!openSoundPlayed) {
			openSoundPlayed = true;
			playUi(SoundEvents.ENCHANTMENT_TABLE_USE, 1.3F, 0.5F);
		}
		// real widgets, placed from the same scale and origin used to draw the panel (init also runs on every resize)
		buttons.clear();
		float s = panelScale();
		float ox = (this.width - PW * s) / 2.0F;
		float oy = (this.height - PH * s) / 2.0F;
		buttons.add(new ClassButton(0, BTN_PREV, ox, oy, s, Component.literal("Previous class")));
		buttons.add(new ClassButton(1, BTN_NEXT, ox, oy, s, Component.literal("Next class")));
		buttons.add(new ClassButton(2, BTN_CONFIRM, ox, oy, s, Component.literal("Select class")));
		for (ClassButton b : buttons)
			this.addWidget(b);
	}

	@Override
	protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
	}

	@Override
	protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
	}

	// ---------------------------------------------------------------
	//  Sounds
	// ---------------------------------------------------------------
	private static void playUi(SoundEvent sound, float pitch, float volume) {
		if (!SOUNDS_ENABLED || volume <= 0.0F)
			return;
		Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(sound, pitch, Math.min(1.0F, volume * SOUND_VOLUME)));
	}

	private static void playUi(Holder<SoundEvent> sound, float pitch, float volume) {
		playUi(sound.value(), pitch, volume);
	}

	// ---------------------------------------------------------------
	//  Input
	// ---------------------------------------------------------------
	@Override
	public boolean mouseClicked(double mouseX, double mouseY, int button) {
		// only the three class buttons react; nothing falls through to the container (it has no slots to click)
		for (GuiEventListener child : this.children()) {
			if (child.mouseClicked(mouseX, mouseY, button))
				return true;
		}
		return false;
	}

	@Override
	public boolean keyPressed(int key, int scancode, int mods) {
		if (key == 256) { // ESC
			playUi(SoundEvents.UI_BUTTON_CLICK, 0.7F, 0.8F);
			this.minecraft.player.closeContainer();
			return true;
		}
		if (key == 263) { // left arrow
			press(0);
			return true;
		}
		if (key == 262) { // right arrow
			press(1);
			return true;
		}
		if (key == 257 || key == 335) { // Enter
			press(2);
			return true;
		}
		return super.keyPressed(key, scancode, mods);
	}

	// 0 = previous, 1 = next, 2 = confirm
	private void press(int which) {
		int id = which == 0 ? PREV_ID : which == 1 ? NEXT_ID : CONFIRM_ID;
		if (which == 2) {
			playUi(SoundEvents.UI_BUTTON_CLICK, 1.0F, 1.0F);
			playUi(SoundEvents.PLAYER_LEVELUP, 1.0F, 0.6F);
		} else {
			playUi(SoundEvents.UI_BUTTON_CLICK, which == 1 ? 1.2F : 0.9F, 1.0F);
		}
		PacketDistributor.sendToServer(new ClassselectionButtonMessage(id, menuX, menuY, menuZ));
		ClassselectionButtonMessage.handleButtonAction(player, id, menuX, menuY, menuZ);
	}

	// ---------------------------------------------------------------
	//  The three buttons
	// ---------------------------------------------------------------
	/**
	 * Real widget. Its screen rectangle is the logical rectangle times the panel scale; renderWidget draws it back in
	 * logical units under the same scale, so what you see is exactly what you can click.
	 */
	private final class ClassButton extends AbstractWidget {

		private final int which;
		private final int lw, lh;

		ClassButton(int which, int[] box, float ox, float oy, float scale, Component narration) {
			super(Math.round(ox + box[0] * scale), Math.round(oy + box[1] * scale), Math.max(1, Math.round(box[2] * scale)), Math.max(1, Math.round(box[3] * scale)), narration);
			this.which = which;
			this.lw = box[2];
			this.lh = box[3];
		}

		@Override
		public void onClick(double mouseX, double mouseY) {
			press(which);
		}

		@Override
		public void playDownSound(SoundManager handler) {
			// press() plays its own sounds
		}

		@Override
		protected void updateWidgetNarration(NarrationElementOutput output) {
			this.defaultButtonNarrationText(output);
		}

		@Override
		protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
			boolean hov = this.isHoveredOrFocused();
			Cls c = CLASSES[Math.max(0, page)];
			float k = (float) this.width / (float) lw;
			g.pose().pushPose();
			g.pose().translate((float) getX(), (float) getY(), 0.0F);
			g.pose().scale(k, k, 1.0F);
			RenderSystem.enableBlend();
			RenderSystem.defaultBlendFunc();

			if (which == 2) {
				if (hov)
					LegacyClassUiKit.glowRect(g, 0, 0, lw, lh, c.color() & 0xFFFFFF, 0.40F, 3);
				LegacyClassUiKit.banner(g, lw / 2, 0, lw, lh, argb(shade(c.color(), hov ? 1.0F : 0.8F), 0xFF), argb(shade(c.color(), hov ? 0.55F : 0.4F), 0xFF), 0.35F, false);
				g.fill(4, 2, lw - 4, 3, 0x55FFFFFF);
				outlinedC(g, "SELECT " + c.name(), lw / 2.0F, (lh - 9 * 0.95F) / 2.0F, 0.95F, WHITE, BLACK);
			} else {
				if (hov)
					LegacyClassUiKit.glowRect(g, 0, 0, lw, lh, LegacyClassUiKit.LAVENDER & 0xFFFFFF, 0.30F, 2);
				LegacyClassUiKit.nineSlice(g, LegacyClassUiKit.BUTTON, 0, 0, lw, lh, 0, hov ? 20 : 0, 48, 20, 48, 60, 6);
				arrowGlyph(g, lw / 2, lh / 2, which == 0, hov ? WHITE : GOLD_LIGHT);
			}
			g.pose().popPose();
		}
	}

	private void arrowGlyph(GuiGraphics g, int cx, int cy, boolean left, int col) {
		for (int dy = -3; dy <= 3; dy++) {
			int xo = Math.abs(dy);
			if (left)
				g.fill(cx - 2 + xo, cy + dy, cx + xo, cy + dy + 1, col);
			else
				g.fill(cx - xo, cy + dy, cx + 2 - xo, cy + dy + 1, col);
		}
	}

	// ---------------------------------------------------------------
	//  Rendering
	// ---------------------------------------------------------------
	private float panelScale() {
		float fit = Math.min((this.width - 16.0F) / PW, (this.height - 16.0F) / PH);
		if (fit >= 1.0F)
			return Math.min((float) Math.floor(fit), 3.0F);
		return Math.max(0.4F, fit);
	}

	private int readPage() {
		try {
			double v = Minecraft.getInstance().player.getData(EldervaleModVariables.PLAYER_VARIABLES).page;
			int i = (int) Math.round(v);
			return Math.max(0, Math.min(CLASSES.length - 1, i));
		} catch (Exception e) {
			return 0;
		}
	}

	private void syncPage() {
		int p = readPage();
		if (page < 0) {
			page = p;
			return;
		}
		if (p != page) {
			int d = p - page;
			if (d > 1)
				d = -1;
			else if (d < -1)
				d = 1;
			dir = d > 0 ? 1 : -1;
			anim = 0.0F;
			page = p;
			playUi(SoundEvents.BOOK_PAGE_TURN, dir > 0 ? 1.15F : 0.9F, 0.7F);
		}
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
		long now = System.nanoTime();
		double dt = lastNanos == 0L ? 0.016 : (now - lastNanos) / 1.0E9;
		lastNanos = now;
		dt = Math.max(0.0, Math.min(dt, 0.1));

		syncPage();
		anim = Math.min(1.0F, anim + (float) (dt * 4.0));

		double[] target = STATS[page];
		for (int i = 0; i < 7; i++) {
			double t = target[i] / MAX[i];
			if (!curInit)
				cur[i] = t;
			else
				cur[i] += (t - cur[i]) * (1.0 - Math.exp(-dt * 10.0));
		}
		curInit = true;

		// violet-tinted darkening behind the panel
		g.fillGradient(0, 0, this.width, this.height, 0xD0140C30, 0xE00A0618);

		float s = panelScale();
		float ox = (this.width - PW * s) / 2.0F;
		float oy = (this.height - PH * s) / 2.0F;

		g.pose().pushPose();
		g.pose().translate(ox, oy, 0.0F);
		g.pose().scale(s, s, 1.0F);

		drawPanel(g);
		drawLeft(g);
		drawStats(g);
		drawSkills(g);
		drawDots(g);

		g.pose().popPose();

		// widgets are drawn in screen space (they scale themselves)
		for (ClassButton b : buttons)
			b.render(g, mouseX, mouseY, partialTick);

		// soft chime when the mouse moves onto a button
		int hover = -1;
		for (int i = 0; i < buttons.size(); i++)
			if (buttons.get(i).isMouseOver(mouseX, mouseY))
				hover = i;
		if (hover != lastHover) {
			if (hover >= 0)
				playUi(SoundEvents.AMETHYST_BLOCK_CHIME, 1.8F, 0.25F);
			lastHover = hover;
		}
	}

	private void line(GuiGraphics g, int x1, int y1, int x2, int y2, int color) {
		g.fill(x1, y1, x2, y1 + 1, color);
		g.fill(x1, y2 - 1, x2, y2, color);
		g.fill(x1, y1 + 1, x1 + 1, y2 - 1, color);
		g.fill(x2 - 1, y1 + 1, x2, y2 - 1, color);
	}

	private void drawPanel(GuiGraphics g) {
		int c = CLASSES[page].color();

		// glow in the colour of the class, then the frame
		LegacyClassUiKit.glowRect(g, 0, 0, PW, PH, c & 0xFFFFFF, 0.22F + 0.10F * LegacyClassUiKit.pulse(0.2F), 5);
		g.fill(-1, -1, PW + 1, PH + 1, FRAME_DARK);
		g.fill(0, 0, PW, PH, GOLD_DARK);
		g.fill(1, 1, PW - 1, PH - 1, GOLD);
		g.fillGradient(2, 2, PW - 2, PH - 2, BG_TOP, BG_BOTTOM);
		line(g, 3, 3, PW - 3, PH - 3, argb(0x9664E6, 0x90));
		line(g, 4, 4, PW - 4, PH - 4, argb(0x7850EB, 0x40));
		g.fillGradient(2, 2, PW - 2, 30, 0x24FFFFFF, 0x00FFFFFF);
		LegacyClassUiKit.ornateCorners(g, 0, 0, PW, PH);

		// pointed title banner
		LegacyClassUiKit.banner(g, PW / 2, 4, 220, 20, 0xFF38227E, 0xFF100A2A, 0.9F, false);
		outlinedC(g, LegacyClassUiKit.title("CHOOSE YOUR CLASS"), PW / 2.0F, 10, 1.1F, GOLD_LIGHT, BLACK);

		// column boxes
		box(g, 12, 32, 140, 206);
		box(g, 148, 32, 248, 206);
		box(g, 254, 32, 430, 206);
	}

	private void box(GuiGraphics g, int x1, int y1, int x2, int y2) {
		g.fillGradient(x1, y1, x2, y2, 0x60120C2C, 0x70080518);
		line(g, x1, y1, x2, y2, argb(0x9664E6, 0x78));
		g.fill(x1, y1, x2, y1 + 1, 0x90C9A24A);
		g.fill(x1, y2 - 1, x2, y2, 0x50C9A24A);
	}

	private void drawLeft(GuiGraphics g) {
		Cls c = CLASSES[page];
		float ease = 1.0F - (float) Math.pow(1.0F - anim, 3.0);

		// spotlight behind the character
		LegacyClassUiKit.radialGlow(g, 76, 100, 60, 64, c.color() & 0xFFFFFF, 0.40F, 8);
		g.fill(24, 160, 128, 161, argb(c.color(), 0xA0));

		// image with slide-in and a light floating motion
		float bob = (float) Math.sin(System.currentTimeMillis() / 1000.0 * 2.0) * 1.5F;
		float off = dir * (1.0F - ease) * 40.0F;
		RenderSystem.enableBlend();
		RenderSystem.defaultBlendFunc();
		RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, ease);
		g.pose().pushPose();
		g.pose().translate(30.0F + off, 34.0F + bob, 0.0F);
		g.pose().scale(1.15F, 1.15F, 1.0F);
		g.blit(ICONS[page], 0, 0, 0.0F, 0.0F, 80, 107, 80, 107);
		g.pose().popPose();
		RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);

		// name
		int a = Math.max(8, (int) (255 * ease));
		outlinedC(g, LegacyClassUiKit.title(c.name()), 76, 165, 1.3F, argb(c.color(), a), argb(0x000000, a));
	}

	private void drawStats(GuiGraphics g) {
		double[] st = STATS[page];
		outlined(g, LegacyClassUiKit.title("STATS"), 154, 36, 0.9F, GOLD_LIGHT, BLACK);

		for (int i = 0; i < 7; i++) {
			int y = 48 + i * 20;
			outlined(g, LABELS[i], 154, y, 0.7F, 0xFFD8D0E0, BLACK);
			outlinedR(g, fmt(i, st[i]), 242, y - 0.5F, 0.8F, WHITE, BLACK);
			bar(g, 154, y + 10, 88, 5, cur[i], argb(STAT_COLORS[i], 0xFF), argb(shade(STAT_COLORS[i], 0.5F), 0xFF));
		}

		outlinedC(g, (page + 1) + " / " + CLASSES.length, 198, 194, 0.7F, 0xFFB8AFC8, BLACK);
	}

	private void drawSkills(GuiGraphics g) {
		Cls c = CLASSES[page];
		outlined(g, LegacyClassUiKit.title("SKILLS"), 262, 36, 0.9F, GOLD_LIGHT, BLACK);

		int x = 262, w = 162, top = 48, avail = 154;
		ClassCatalog.Skill[] sk = SKILLS[page];
		if (sk == null)
			return;

		float ds = 0.48F;
		List<List<FormattedCharSequence>> lines = new ArrayList<>();
		float[] cands = {0.7F, 0.66F, 0.6F, 0.54F, 0.48F};
		for (float cand : cands) {
			ds = cand;
			lines.clear();
			float total = 0;
			for (ClassCatalog.Skill k : sk) {
				List<FormattedCharSequence> l = this.font.split(Component.literal(k.desc()), (int) (w / ds));
				lines.add(l);
				total += blockHeight(k, l.size(), ds);
			}
			if (total <= avail)
				break;
		}

		float y = top;
		for (int i = 0; i < sk.length; i++) {
			ClassCatalog.Skill k = sk[i];
			outlined(g, KINDS[i], x, y + 1.5F, 0.6F, argb(c.color(), 0xFF), BLACK);
			float kw = this.font.width(KINDS[i]) * 0.6F;
			outlined(g, k.name().toUpperCase(Locale.ROOT), x + kw + 4, y, 0.85F, WHITE, BLACK);

			float yy = y + 10;
			if (!k.passive()) {
				plain(g, k.mana() + " mana - CD " + k.cooldown() + "s", x, yy, 0.62F, 0xFF7FC8FF);
				yy += 7;
			}
			for (FormattedCharSequence line : lines.get(i)) {
				plain(g, line, x, yy, ds, 0xFFE6E0F0);
				yy += 10 * ds;
			}

			float bh = blockHeight(k, lines.get(i).size(), ds);
			if (i < sk.length - 1)
				LegacyClassUiKit.gradientH(g, x, (int) (y + bh - 4), w, 1, argb(0xC9A24A, 0x60), argb(0xC9A24A, 0x00));
			y += bh;
		}
	}

	private float blockHeight(ClassCatalog.Skill k, int lineCount, float ds) {
		float head = k.passive() ? 10 : 17;
		return head + lineCount * 10 * ds + 8;
	}

	/** Page dots between the two arrows. */
	private void drawDots(GuiGraphics g) {
		Cls c = CLASSES[page];
		for (int i = 0; i < CLASSES.length; i++) {
			int cx = 46 + i * 7;
			if (i == page) {
				diamond(g, cx, 195, 4, FRAME_DARK);
				diamond(g, cx, 195, 3, argb(c.color(), 0xFF));
			} else {
				diamond(g, cx, 195, 1, GOLD_DARK);
			}
		}
	}

	private void bar(GuiGraphics g, int x, int y, int w, int h, double ratio, int top, int bottom) {
		g.fill(x - 1, y - 1, x + w + 1, y + h + 1, BLACK);
		g.fill(x, y, x + w, y + h, 0xFF120D26);
		int fw = (int) Math.round(Math.max(0.0, Math.min(1.0, ratio)) * w);
		if (fw > 0) {
			g.fillGradient(x, y, x + fw, y + h, top, bottom);
			g.fill(x, y, x + fw, y + 1, 0x66FFFFFF);
		}
	}

	// ---------------------------------------------------------------
	//  Utilities
	// ---------------------------------------------------------------
	private static String fmt(int stat, double v) {
		if (stat == 0 || stat == 1 || stat == 4)
			return String.valueOf((int) Math.round(v));
		if (stat == 2 || stat == 3)
			return String.format(Locale.ROOT, "%.1f", v);
		if (stat == 5)
			return (int) Math.round(v) + "/s";
		return String.format(Locale.ROOT, "%.2f", v);
	}

	private static int argb(int rgb, int a) {
		return (a << 24) | (rgb & 0xFFFFFF);
	}

	private static int shade(int rgb, float f) {
		int r = (int) (((rgb >> 16) & 255) * f);
		int gr = (int) (((rgb >> 8) & 255) * f);
		int b = (int) ((rgb & 255) * f);
		return (r << 16) | (gr << 8) | b;
	}

	private static void diamond(GuiGraphics g, int cx, int cy, int r, int color) {
		for (int i = -r; i <= r; i++) {
			int half = r - Math.abs(i);
			g.fill(cx - half, cy + i, cx + half + 1, cy + i + 1, color);
		}
	}

	private void outlined(GuiGraphics g, String text, float x, float y, float scale, int color, int outline) {
		if (text == null || text.isEmpty())
			return;
		outlined(g, Component.literal(text), x, y, scale, color, outline);
	}

	private void outlined(GuiGraphics g, Component text, float x, float y, float scale, int color, int outline) {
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
				g.drawString(this.font, text, 0, 0, outline, false);
				g.pose().popPose();
			}
		}
		g.drawString(this.font, text, 0, 0, color, false);
		g.pose().popPose();
	}

	private void outlinedC(GuiGraphics g, String text, float cx, float y, float scale, int color, int outline) {
		outlined(g, text, cx - this.font.width(text) * scale / 2.0F, y, scale, color, outline);
	}

	private void outlinedC(GuiGraphics g, Component text, float cx, float y, float scale, int color, int outline) {
		outlined(g, text, cx - this.font.width(text) * scale / 2.0F, y, scale, color, outline);
	}

	private void outlinedR(GuiGraphics g, String text, float rx, float y, float scale, int color, int outline) {
		outlined(g, text, rx - this.font.width(text) * scale, y, scale, color, outline);
	}

	private void plain(GuiGraphics g, String text, float x, float y, float scale, int color) {
		g.pose().pushPose();
		g.pose().translate(x, y, 0.0F);
		g.pose().scale(scale, scale, 1.0F);
		g.drawString(this.font, text, 0, 0, color, true);
		g.pose().popPose();
	}

	private void plain(GuiGraphics g, FormattedCharSequence text, float x, float y, float scale, int color) {
		g.pose().pushPose();
		g.pose().translate(x, y, 0.0F);
		g.pose().scale(scale, scale, 1.0F);
		g.drawString(this.font, text, 0, 0, color, true);
		g.pose().popPose();
	}
}
