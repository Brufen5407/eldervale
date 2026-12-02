package net.mcreator.eldervale.client.ui.rpg;

import java.util.ArrayList;
import java.util.List;

import net.neoforged.neoforge.network.PacketDistributor;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.Minecraft;

import org.lwjgl.glfw.GLFW;

import com.mojang.blaze3d.systems.RenderSystem;

import net.mcreator.eldervale.client.party.PartyGfx;
import net.mcreator.eldervale.client.stats.AttributesScreen;
import net.mcreator.eldervale.client.ui.kit.UiKit;
import net.mcreator.eldervale.client.ui.kit.EldervaleV2;
import net.mcreator.eldervale.network.EldervaleModVariables;
import net.mcreator.eldervale.stats.AttributeSpendPayload;
import net.mcreator.eldervale.stats.ClassProfile;
import net.mcreator.eldervale.stats.ClientStatsState;
import net.mcreator.eldervale.stats.StatAttribute;
import net.mcreator.eldervale.stats.StatsConfig;

/**
 * Eldervale RPG menu (key I, or from the pause menu).
 * Left: animated section rail. Right: selected section.
 * Functional: Character, Equipment (read-only view of the equipped vanilla slots), Inventory (read-only real item view; opens the vanilla inventory),
 * Skills, Status. Placeholders for now (no function): Quests, Map, Settings.
 * Every number is read from the existing systems (PlayerVariables, ClassProfile, ClientStatsState); nothing is simulated.
 * The client never changes stats. Client only.
 *
 * Restyle: only rendering changed (class-coloured glow, ornate corners, dividers, glass rail behind the tabs, button glow),
 * plus the earlier fix of the player model in Character and Equipment (drawModel renders it in real screen coordinates).
 * Sections, game data, keys and the vanilla inventory call are unchanged. The inventory preview never moves items.
 */
public class RpgMenuScreen extends Screen {

	public enum Tab {
		CHARACTER("Character"), EQUIPMENT("Equipment"), INVENTORY("Inventory"), SKILLS("Skills"), STATUS("Status"), QUESTS("Quests"), MAP("Map"), SETTINGS("Settings");

		public final String label;

		Tab(String label) {
			this.label = label;
		}

		public boolean placeholder() {
			return this == QUESTS || this == MAP || this == SETTINGS;
		}
	}

	// ---- layout (logical units, the whole window is scaled) ----
	private static final int PW = 630, PH = 306;
	private static final int TAB_X = 14, TAB_Y = 32, TAB_W = 28, TAB_H = 28, TAB_GAP = 4;
	private static final int CX = 122, CY = 32, CW = PW - CX - 14, CH = 248;

	// ---- colours (muted; gold is for accents only) ----
	private static final int RULE = 0xFF4A3E2A;
	private static final int HP_COLOR = 0xFFDA5265;
	private static final int MANA_COLOR = 0xFF3FBCF1;
	private static final int XP_COLOR = 0xFF9B64EA;
	private static final int GOOD = 0xFF7FBF82;
	private static final int BAD = 0xFFC9605A;
	private static final int DIM = UiKit.TEXT_DIM;
	private static final int WHITE = 0xFFEDE6D6;

	private record Hit(int x, int y, int w, int h, Runnable action) {
	}

	private record EqSlot(String label, EquipmentSlot slot) {
	}

	private static final EqSlot[] EQUIPMENT = {new EqSlot("Weapon", EquipmentSlot.MAINHAND), new EqSlot("Offhand", EquipmentSlot.OFFHAND), new EqSlot("Head", EquipmentSlot.HEAD), new EqSlot("Chest", EquipmentSlot.CHEST), new EqSlot("Legs", EquipmentSlot.LEGS), new EqSlot("Feet", EquipmentSlot.FEET)};

	private static final String[] ATTR_NAMES = {"Strength", "Vitality", "Defense", "Agility", "Intelligence", "Dexterity"};
	private static final String[] STAT_LABELS = {"HP", "DEF", "ATT SPEED", "ATT", "MANA", "MANA REGEN", "SPEED", "CRIT CHANCE", "CRIT DAMAGE"};

	private final Screen parent;
	private Tab tab;
	private Tab previousTab;
	private long selectedAt = 0L;
	private final List<Hit> hits = new ArrayList<>();
	private final long openedAt = System.nanoTime();
	private float curScale = 1.0F;
	private double mpx, mpy;
	private int rawMouseX, rawMouseY; // real screen coordinates of the mouse (needed by the player model)
	private int lastHover = -1;
	private Component tooltip;
	private ItemStack tooltipStack = ItemStack.EMPTY;

	public RpgMenuScreen(Screen parent, Tab tab) {
		super(Component.literal("Eldervale"));
		this.parent = parent;
		this.tab = tab;
	}

	@Override
	protected void init() {
		// ask the server for the current attribute points ("just send me my points", same request as the K key)
		PacketDistributor.sendToServer(new AttributeSpendPayload(-1, 0));
	}

	@Override
	public boolean isPauseScreen() {
		return parent != null && parent.isPauseScreen();
	}

	@Override
	public void onClose() {
		this.minecraft.setScreen(parent);
	}

	// ---------------------------------------------------------------
	//  Scale and input
	// ---------------------------------------------------------------
	private void updateScale() {
		float fit = Math.min((this.width - 16.0F) / PW, (this.height - 16.0F) / PH);
		float base = Math.max(0.1F, Math.min(3.0F, fit * 0.96F));
		double open = Math.min(1.0, (System.nanoTime() - openedAt) / 1.0E9 / 0.18);
		float ease = (float) (1.0 - Math.pow(1.0 - open, 3.0));
		curScale = base * (0.95F + 0.05F * ease);
	}

	private double toPx(double mx) {
		return (mx - this.width / 2.0) / curScale + PW / 2.0;
	}

	private double toPy(double my) {
		return (my - this.height / 2.0) / curScale + PH / 2.0;
	}

	private static boolean in(double px, double py, int x, int y, int w, int h) {
		return px >= x && py >= y && px < x + w && py < y + h;
	}

	@Override
	public boolean mouseClicked(double mx, double my, int button) {
		if (button == 0) {
			updateScale();
			double px = toPx(mx), py = toPy(my);
			for (Hit h : hits) {
				if (in(px, py, h.x(), h.y(), h.w(), h.h())) {
					h.action().run();
					return true;
				}
			}
		}
		return super.mouseClicked(mx, my, button);
	}

	@Override
	public boolean keyPressed(int key, int scancode, int mods) {
		if (RpgMenuClientEvents.OPEN.matches(key, scancode)) {
			this.onClose();
			return true;
		}
		if (key >= GLFW.GLFW_KEY_1 && key <= GLFW.GLFW_KEY_8) {
			select(Tab.values()[key - GLFW.GLFW_KEY_1]);
			return true;
		}
		if (key == GLFW.GLFW_KEY_DOWN || key == GLFW.GLFW_KEY_UP) {
			int n = Tab.values().length;
			select(Tab.values()[(tab.ordinal() + (key == GLFW.GLFW_KEY_DOWN ? 1 : n - 1)) % n]);
			return true;
		}
		return super.keyPressed(key, scancode, mods);
	}

	private void select(Tab t) {
		if (t != tab) {
			previousTab = tab;
			selectedAt = System.nanoTime();
			tab = t;
			PartyGfx.playUi(SoundEvents.UI_BUTTON_CLICK, 1.2F, 0.6F);
		}
	}

	// ---------------------------------------------------------------
	//  Render
	// ---------------------------------------------------------------
	@Override
	public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
		g.fill(0, 0, this.width, this.height, 0x33071123);
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
		updateScale();
		rawMouseX = mouseX;
		rawMouseY = mouseY;
		mpx = toPx(mouseX);
		mpy = toPy(mouseY);
		hits.clear();
		tooltip = null;
		tooltipStack = ItemStack.EMPTY;

		Minecraft mc = Minecraft.getInstance();
		Player player = mc.player;
		if (player == null)
			return;
		EldervaleModVariables.PlayerVariables vars = player.getData(EldervaleModVariables.PLAYER_VARIABLES);
		int accent = vars.PLAYER_CLASS == null || vars.PLAYER_CLASS.isEmpty() ? UiKit.GOLD : PartyGfx.classColor(vars.PLAYER_CLASS);

		renderBackground(g, mouseX, mouseY, partialTick);
		RenderSystem.enableBlend();
		RenderSystem.defaultBlendFunc();
		RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);

		g.pose().pushPose();
		g.pose().translate(this.width / 2.0F, this.height / 2.0F, 0.0F);
		g.pose().scale(curScale, curScale, 1.0F);
		g.pose().translate(-PW / 2.0F, -PH / 2.0F, 0.0F);

		if (approvedSkin()) EldervaleV2.panel(g, 0, 0, PW, PH); else UiKit.glassPanel(g, 0, 0, PW, PH, accent & 0xFFFFFF);
		drawHeader(g, player, vars, accent);
		drawRail(g);

		if(approvedSkin()) EldervaleV2.inset(g,CX,CY,CW,CH); else UiKit.insetBox(g, CX, CY, CW, CH);
		g.drawString(this.font, UiKit.title(tab.label), CX + 8, CY + 8, UiKit.TEXT_HOVER, true);
		UiKit.divider(g, CX + 8, CX + CW - 8, CY + 22, UiKit.GOLD & 0xFFFFFF);

		int ix = CX + 8, iy = CY + 28, iw = CW - 16, ih = CH - 36;
		switch (tab) {
			case CHARACTER -> drawCharacter(g, player, vars, ix, iy, iw, ih);
			case EQUIPMENT -> drawEquipment(g, player, ix, iy, iw, ih);
			case INVENTORY -> drawInventory(g, player, ix, iy, iw, ih);
			case SKILLS -> drawSkills(g, vars, ix, iy, iw, ih);
			case STATUS -> drawStatus(g, vars, ix, iy, iw, ih);
			default -> drawPlaceholder(g, tab, ix, iy, iw, ih);
		}

		String hint = "1-8 / Up / Down: section     " + RpgMenuClientEvents.OPEN.getTranslatedKeyMessage().getString() + " / ESC: close";
		g.drawString(this.font, hint, PW - 14 - this.font.width(hint), PH - 17, DIM, false);

		g.pose().popPose();

		// tooltips are drawn unscaled so they stay inside the real screen
		if (!tooltipStack.isEmpty())
			g.renderTooltip(this.font, tooltipStack, mouseX, mouseY);
		else if (tooltip != null)
			g.renderTooltip(this.font, tooltip, mouseX, mouseY);

		// soft chime when the mouse moves onto a clickable area
		int hover = -1;
		for (int i = 0; i < hits.size(); i++) {
			Hit h = hits.get(i);
			if (in(mpx, mpy, h.x(), h.y(), h.w(), h.h()))
				hover = i;
		}
		if (hover != lastHover) {
			if (hover >= 0)
				PartyGfx.playUi(SoundEvents.AMETHYST_BLOCK_CHIME, 1.8F, 0.15F);
			lastHover = hover;
		}
	}

	private void drawHeader(GuiGraphics g, Player player, EldervaleModVariables.PlayerVariables vars, int accent) {
		String name = player.getGameProfile().getName();
		g.drawString(this.font, name, 16, 11, UiKit.TEXT, true);
		UiKit.windowCrest(g, this.font, PW / 2, 2);
		Component lv = UiKit.title("Lv " + (int) Math.round(vars.LEVEL));
		Component cls = UiKit.title(PartyGfx.classLabel(vars.PLAYER_CLASS));
		int x = PW - 36;
		x -= this.font.width(lv);
		g.drawString(this.font, lv, x, 11, UiKit.GOLD_LIGHT, true);
		x -= 10 + this.font.width(cls);
		g.drawString(this.font, cls, x, 11, accent, true);
		int bx = PW - 25, by = 6;
		boolean hot = in(mpx, mpy, bx, by, 16, 16);
		UiKit.nineSlice(g, UiKit.BUTTON, bx, by, 16, 16, 0, hot ? 20 : 0, 48, 20, 48, 60, 6);
		int c = hot ? UiKit.TEXT_BRIGHT : UiKit.TEXT;
		for (int i = 0; i < 7; i++) {
			g.fill(bx + 5 + i, by + 5 + i, bx + 6 + i, by + 6 + i, c);
			g.fill(bx + 11 - i, by + 5 + i, bx + 12 - i, by + 6 + i, c);
		}
		hits.add(new Hit(bx, by, 16, 16, this::onClose));
		if (hot)
			tooltip = Component.literal("Close");
	}

	private boolean approvedSkin(){return tab==Tab.STATUS || tab==Tab.SETTINGS;}

	private void drawRail(GuiGraphics g) {
		float p = Math.min(1.0F, (System.nanoTime() - selectedAt) / 180000000.0F);
		float ease = 1.0F - (1.0F - p) * (1.0F - p) * (1.0F - p);
		for (Tab t : Tab.values()) {
			int i = t.ordinal();
			int x = TAB_X, y = TAB_Y + i * (TAB_H + TAB_GAP);
			boolean sel = t == tab;
			float expansion = sel ? ease : t == previousTab ? 1.0F - ease : 0.0F;
			int w = TAB_W + Math.round(72 * expansion);
			boolean hov = in(mpx, mpy, x, y, w, TAB_H);
			hits.add(new Hit(x, y, w, TAB_H, () -> select(t)));
			int state = sel || hov ? 1 : (t.placeholder() ? 2 : 0);
			if (approvedSkin()) EldervaleV2.button(g,x,y,w,TAB_H,sel,hov,true,false);
            else {
                if(sel||hov) UiKit.glowRect(g,x,y,w,TAB_H,UiKit.CYAN,sel?0.20F:0.13F,2);
                UiKit.nineSlice(g,UiKit.BUTTON,x,y,w,TAB_H,0,state*20,48,20,48,60,6);
            }
			g.blit(UiKit.RPG_ICONS, x + 6, y + 6, 16, 16, i * 16.0F, state == 1 ? 16.0F : 0.0F, 16, 16, 128, 32);
			if (w >= 32 + this.font.width(t.label))
				g.drawString(this.font, approvedSkin()?EldervaleV2.body(t.label):Component.literal(t.label), x + 29, y + 10, state == 2 ? DIM : WHITE, false);
			if (hov)
				tooltip = Component.literal(t.label + (t.placeholder() ? " (coming soon)" : ""));
		}
	}

	// ---------------------------------------------------------------
	//  Shared drawing
	// ---------------------------------------------------------------
	/**
	 * Player model inside a slot-style box. The vanilla helper clips the model with a scissor rectangle given in plain
	 * screen coordinates and sizes it with a fixed scale, while this window is drawn under a scaled pose: at any window
	 * scale above 1 the clip rectangle no longer matched the box and the model was cut. So the box and the model scale
	 * are converted to real screen coordinates and the model is drawn with an identity pose.
	 */
	private void drawModel(GuiGraphics g, int x, int y, int w, int h) {
		UiKit.nineSlice(g, UiKit.SLOT, x, y, w, h, 0, 0, 18, 18, 18, 18, 2);
		float cs = curScale;
		int x1 = Math.round(this.width / 2.0F + (x + 2 - PW / 2.0F) * cs);
		int y1 = Math.round(this.height / 2.0F + (y + 2 - PH / 2.0F) * cs);
		int x2 = Math.round(this.width / 2.0F + (x + w - 2 - PW / 2.0F) * cs);
		int y2 = Math.round(this.height / 2.0F + (y + h - 2 - PH / 2.0F) * cs);
		int scale = Math.max(8, Math.round(Math.min(70.0F, (h - 14) / 2.0F) * cs));
		g.pose().pushPose();
		g.pose().setIdentity();
		InventoryScreen.renderEntityInInventoryFollowsMouse(g, x1, y1, x2, y2, scale, 0.0625F, (float) rawMouseX, (float) rawMouseY, Minecraft.getInstance().player);
		g.pose().popPose();
	}

	private void bar(GuiGraphics g, int x, int y, int w, String label, String value, double ratio, int color) {
		g.drawString(this.font, label, x, y, DIM, false);
		g.drawString(this.font, value, x + w - this.font.width(value), y, WHITE, false);
		int by = y + 10, bh = 6;
		g.fill(x - 1, by - 1, x + w + 1, by + bh + 1, 0xFF0A090D);
		g.fill(x, by, x + w, by + bh, 0xFF120D26);
		int fw = (int) Math.round(Math.max(0.0, Math.min(1.0, ratio)) * w);
		if (fw > 0) {
			g.fillGradient(x, by, x + fw, by + bh, UiKit.lerpColor(color, 0xFFFFFF, 0.25F) | 0xFF000000, color);
			g.fill(x, by, x + fw, by + 1, UiKit.lerpColor(color & 0xFFFFFF, 0xFFFFFF, 0.25F) | 0xFF000000);
		}
	}

	private void statRow(GuiGraphics g, int x, int y, int w, String label, String value, int valueColor) {
		UiKit.insetBox(g, x - 3, y - 2, w + 6, 12);
		g.drawString(this.font, label, x, y, DIM, false);
		g.drawString(this.font, value, x + w - this.font.width(value), y, valueColor, false);
	}

	private void notClassYet(GuiGraphics g, int ix, int iy, int iw) {
		String t = "Choose a class first.";
		g.drawString(this.font, t, ix + (iw - this.font.width(t)) / 2, iy + 60, DIM, false);
	}

	// ---------------------------------------------------------------
	//  Character
	// ---------------------------------------------------------------
	private void drawCharacter(GuiGraphics g, Player player, EldervaleModVariables.PlayerVariables v, int ix, int iy, int iw, int ih) {
		drawModel(g, ix, iy, 142, ih);
		int rx = ix + 158, rw = iw - 158;

		g.drawString(this.font, player.getGameProfile().getName(), rx, iy, WHITE, true);
		String cls = PartyGfx.classLabel(v.PLAYER_CLASS) + "  -  Level " + (int) Math.round(v.LEVEL);
		g.drawString(this.font, cls, rx, iy + 11, v.PLAYER_CLASS == null || v.PLAYER_CLASS.isEmpty() ? DIM : PartyGfx.classColor(v.PLAYER_CLASS), false);

		int y = iy + 28;
		double xpNext = Math.max(1.0, v.XP_NEXT_LEVEL);
		bar(g, rx, y, rw, "EXP", RpgFormat.num(v.XP, 0, 0) + " / " + RpgFormat.num(v.XP_NEXT_LEVEL, 0, 0), v.XP / xpNext, XP_COLOR);
		y += 22;
		float hp = player.getHealth(), maxHp = player.getMaxHealth();
		bar(g, rx, y, rw, "HP", RpgFormat.num(hp, 1, 0) + " / " + RpgFormat.num(maxHp, 1, 0), maxHp > 0 ? hp / maxHp : 0.0, HP_COLOR);
		y += 22;
		bar(g, rx, y, rw, "MANA", RpgFormat.num(v.MANA, 0, 0) + " / " + RpgFormat.num(v.MANA_MAX, 0, 0), v.MANA_MAX > 0 ? v.MANA / v.MANA_MAX : 0.0, MANA_COLOR);
		y += 28;

		int colW = (rw - 14) / 2;
		int c2 = rx + colW + 14;
		statRow(g, rx, y, colW, "ATT", RpgFormat.num(v.ATTACK, 2, 1), WHITE);
		statRow(g, c2, y, colW, "DEF", RpgFormat.num(v.DEFENCE * 100.0, 1, 0), WHITE);
		y += 13;
		statRow(g, rx, y, colW, "ATT SPEED", RpgFormat.num(v.ATTACK_SPEED, 2, 1), WHITE);
		statRow(g, c2, y, colW, "SPEED", RpgFormat.num(v.SPEED, 3, 2), WHITE);
		y += 13;
		statRow(g, rx, y, colW, "MANA REGEN", RpgFormat.num(v.MANA_REGEN, 1, 0) + "/s", WHITE);
		statRow(g, c2, y, colW, "CRIT CHANCE", RpgFormat.num(v.CRITICAL_CHANCE, 1, 1) + "%", WHITE);
		y += 13;
		statRow(g, rx, y, colW, "CRIT DAMAGE", "x" + RpgFormat.num(v.CRITICAL_DAMAGE / 100.0, 2, 2), WHITE);
		int free = (int) Math.floor(v.STAT_POINT);
		statRow(g, c2, y, colW, "FREE POINTS", String.valueOf(free), free > 0 ? UiKit.TEXT_HOVER : DIM);
	}

	// ---------------------------------------------------------------
	//  Equipment (read-only: items are changed in the inventory)
	// ---------------------------------------------------------------
	private void drawEquipment(GuiGraphics g, Player player, int ix, int iy, int iw, int ih) {
		drawModel(g, ix, iy, 104, ih);
		int rx = ix + 116;
		int y = iy;
		for (EqSlot e : EQUIPMENT) {
			ItemStack stack = player.getItemBySlot(e.slot());
			UiKit.nineSlice(g, UiKit.SLOT, rx, y, 18, 18, 0, 0, 18, 18, 18, 18, 2);
			if (!stack.isEmpty()) {
				g.renderItem(stack, rx + 1, y + 1);
				g.renderItemDecorations(this.font, stack, rx + 1, y + 1);
				if (in(mpx, mpy, rx, y, 18, 18))
					tooltipStack = stack;
			}
			g.drawString(this.font, e.label(), rx + 26, y, DIM, false);
			String name = stack.isEmpty() ? "Empty" : this.font.plainSubstrByWidth(stack.getHoverName().getString(), iw - 116 - 30);
			g.drawString(this.font, name, rx + 26, y + 9, stack.isEmpty() ? DIM : WHITE, false);
			y += 22;
		}
		y += 4;
		g.drawString(this.font, "Accessories", rx, y, DIM, false);
		for (int i = 0; i < 3; i++) {
			UiKit.nineSlice(g, UiKit.SLOT, rx + i * 22, y + 11, 18, 18, 0, 0, 18, 18, 18, 18, 2);
		}
		g.drawString(this.font, "Coming soon", rx + 3 * 22 + 6, y + 16, DIM, false);
	}

	// ---------------------------------------------------------------
	//  Inventory
	// ---------------------------------------------------------------
	private void drawInventory(GuiGraphics g, Player player, int ix, int iy, int iw, int ih) {
		int leftW = 116, gridW = 190, gap = 6;
		int gx = ix + leftW + gap, dx = gx + gridW + gap, dw = iw - leftW - gridW - gap * 2;
		UiKit.insetBox(g, ix, iy, leftW, ih);
		UiKit.insetBox(g, gx, iy, gridW, ih);
		UiKit.insetBox(g, dx, iy, dw, ih);
		g.drawString(this.font, UiKit.title("Equipment"), ix + 6, iy + 5, UiKit.TEXT_HOVER, true);
		g.drawString(this.font, UiKit.title("Inventory"), gx + 6, iy + 5, UiKit.TEXT_HOVER, true);
		g.drawString(this.font, UiKit.title("Item details"), dx + 6, iy + 5, UiKit.TEXT_HOVER, true);

		// Model, four armor slots and both hands. The live equipment can only be changed through vanilla.
		drawModel(g, ix + 25, iy + 20, 66, ih - 26);
		ItemStack hovered = ItemStack.EMPTY;
		for (int i = 0; i < EQUIPMENT.length; i++) {
			EqSlot e = EQUIPMENT[i];
			int sx = i < 2 ? ix + 94 : ix + 4;
			int sy = iy + 23 + (i < 2 ? i : i - 2) * 23;
			ItemStack stack = player.getItemBySlot(e.slot());
			boolean hot = in(mpx, mpy, sx, sy, 18, 18);
			itemPreview(g, stack, sx, sy, 18, hot);
			if (hot) {
				hovered = stack;
				if (stack.isEmpty())
					tooltip = Component.literal(e.label());
			}
		}

		// Main inventory (27 real slots) above the hotbar (9 real slots), matching vanilla ordering.
		int used = 0, size = player.getInventory().items.size();
		for (ItemStack stack : player.getInventory().items)
			if (!stack.isEmpty())
				used++;
		for (int i = 0; i < Math.min(size, 36); i++) {
			int index = i < 27 ? i + 9 : i - 27;
			if (index >= size)
				continue;
			ItemStack stack = player.getInventory().items.get(index);
			int sx = gx + 5 + i % 9 * 20;
			int sy = iy + 25 + i / 9 * 20 + (i >= 27 ? 4 : 0);
			boolean hot = in(mpx, mpy, sx, sy, 18, 18);
			itemPreview(g, stack, sx, sy, 18, hot);
			if (hot)
				hovered = stack;
		}
		g.drawString(this.font, used + " / " + size + " slots", gx + 6, iy + 113, DIM, false);
		int bw = gridW - 12, bh = 22, bx = gx + 6, by = iy + ih - bh - 6;
		Runnable open = () -> this.minecraft.setScreen(new InventoryScreen(this.minecraft.player));
		hits.add(new Hit(bx, by, bw, bh, open));
		boolean hov = in(mpx, mpy, bx, by, bw, bh);
		if (hov)
			UiKit.glowRect(g, bx, by, bw, bh, UiKit.CYAN, 0.23F, 2);
		UiKit.nineSlice(g, UiKit.BUTTON, bx, by, bw, bh, 0, hov ? 20 : 0, 48, 20, 48, 60, 6);
		Component label = UiKit.title("Open inventory");
		g.drawString(this.font, label, bx + (bw - this.font.width(label)) / 2, by + 7, UiKit.TEXT_BRIGHT, true);

		if (hovered.isEmpty()) {
			g.drawString(this.font, "Hover an item", dx + 9, iy + 35, DIM, false);
			g.drawString(this.font, "Read-only preview", dx + 9, iy + 49, DIM, false);
		} else {
			itemPreview(g, hovered, dx + 9, iy + 24, 22, true);
			List<FormattedCharSequence> name = this.font.split(hovered.getHoverName(), dw - 41);
			for (int n = 0; n < Math.min(3, name.size()); n++)
				g.drawString(this.font, name.get(n), dx + 35, iy + 24 + n * 10, WHITE, false);
			g.drawString(this.font, "Quantity: " + hovered.getCount(), dx + 9, iy + 65, WHITE, false);
			UiKit.divider(g, dx + 9, dx + dw - 9, iy + 81, UiKit.CYAN);
			if (hovered.isDamageableItem() && hovered.getMaxDamage() > 0) {
				int max = hovered.getMaxDamage(), left = Math.max(0, max - hovered.getDamageValue());
				bar(g, dx + 9, iy + 91, dw - 18, "Durability", left + " / " + max, left / (double) max, UiKit.CYAN);
			}
			g.drawString(this.font, "Read-only preview", dx + 9, iy + ih - 18, DIM, false);
		}
	}

	private void itemPreview(GuiGraphics g, ItemStack stack, int x, int y, int size, boolean hot) {
		if (hot)
			UiKit.glowRect(g, x, y, size, size, UiKit.CYAN, 0.23F, 2);
		UiKit.nineSlice(g, UiKit.SLOT, x, y, size, size, 0, 0, 18, 18, 18, 18, 2);
		if (hot) {
			g.fill(x + 1, y + 1, x + size - 1, y + 2, UiKit.CYAN);
			g.fill(x + 1, y + size - 2, x + size - 1, y + size - 1, UiKit.CYAN);
		}
		if (!stack.isEmpty()) {
			int offset = (size - 16) / 2;
			g.renderItem(stack, x + offset, y + offset);
			g.renderItemDecorations(this.font, stack, x + offset, y + offset);
		}
	}

	// ---------------------------------------------------------------
	//  Skills
	// ---------------------------------------------------------------
	private void drawSkills(GuiGraphics g, EldervaleModVariables.PlayerVariables v, int ix, int iy, int iw, int ih) {
		ClassCatalog.Info info = ClassCatalog.get(v.PLAYER_CLASS);
		if (info == null) {
			notClassYet(g, ix, iy, iw);
			return;
		}
		String[] keys = {"V", "B", ""};
		int n = info.skills().length;
		int gap = 7, cardW = (iw - (n - 1) * gap) / n;
		int accent = PartyGfx.classColor(v.PLAYER_CLASS);
		for (int i = 0; i < n; i++) {
			ClassCatalog.Skill s = info.skills()[i];
			int x = ix + i * (cardW + gap), mid = x + cardW / 2;
			UiKit.insetBox(g, x, iy, cardW, ih);
			Component kind = UiKit.title(s.kind() + (keys[i].isEmpty() ? "" : " [" + keys[i] + "]"));
			g.drawString(this.font, kind, mid - this.font.width(kind) / 2, iy + 6, UiKit.GOLD_LIGHT, true);
			UiKit.divider(g, x + 8, x + cardW - 8, iy + 19, accent);
			int iconX = mid - 17, iconY = iy + 25;
			UiKit.glowRect(g, iconX, iconY, 34, 34, accent, 0.19F, 3);
			UiKit.nineSlice(g, UiKit.SLOT, iconX, iconY, 34, 34, 0, 0, 18, 18, 18, 18, 2);
			if (s.iconTexture() != null)
				g.blit(s.iconTexture(), iconX + 4, iconY + 4, 0.0F, 0.0F, 26, 26, 26, 26);
			else
				g.blit(UiKit.RPG_ICONS, iconX + 9, iconY + 9, 3 * 16.0F, 0.0F, 16, 16, 128, 32);
			Component name = UiKit.title(s.name());
			float nameScale = Math.min(1.0F, (cardW - 12.0F) / Math.max(1, this.font.width(name)));
			g.pose().pushPose();
			g.pose().translate(mid, iy + 65, 0.0F);
			g.pose().scale(nameScale, nameScale, 1.0F);
			g.drawString(this.font, name, -this.font.width(name) / 2, 0, WHITE, true);
			g.pose().popPose();

			String state;
			int stateColor;
			if (s.passive()) {
				state = "PASSIVE";
				stateColor = DIM;
			} else {
				double cd = i == 0 ? v.SKILL1_CD : v.SKILL2_CD;
				if (cd > 0.5) {
					state = "COOLDOWN " + RpgFormat.num(cd / 20.0, 1, 1) + "s";
					stateColor = UiKit.GOLD;
				} else if (v.MANA < s.mana()) {
					state = "NOT ENOUGH MANA";
					stateColor = BAD;
				} else {
					state = "READY";
					stateColor = GOOD;
				}
			}
			g.drawString(this.font, state, mid - this.font.width(state) / 2, iy + 78, stateColor, false);
			if (!s.passive()) {
				String meta = s.mana() + " mana  /  CD " + s.cooldown() + "s";
				g.drawString(this.font, meta, mid - this.font.width(meta) / 2, iy + 90, 0xFF8EC7E8, false);
			}
			UiKit.divider(g, x + 9, x + cardW - 9, iy + 103, accent);
			List<FormattedCharSequence> lines = this.font.split(Component.literal(s.desc()), cardW - 16);
			int max = Math.max(1, (ih - 115) / 9);
			for (int l = 0; l < Math.min(max, lines.size()); l++)
				g.drawString(this.font, lines.get(l), x + 8, iy + 110 + l * 9, WHITE, false);
			if (lines.size() > max && in(mpx, mpy, x, iy, cardW, ih))
				tooltip = Component.literal(s.desc());
		}
	}

	// ---------------------------------------------------------------
	//  Status
	// ---------------------------------------------------------------
	private void drawStatus(GuiGraphics g, EldervaleModVariables.PlayerVariables v, int ix, int iy, int iw, int ih) {
		ClassProfile profile = ClassProfile.get(v.PLAYER_CLASS);
		if (profile == null) {
			notClassYet(g, ix, iy, iw);
			return;
		}
		int free = (int) Math.floor(v.STAT_POINT);
		int lw = (iw - 12) / 2;
		EldervaleV2.inset(g,ix,iy,lw,ih);
		EldervaleV2.inset(g,ix+lw+12,iy,iw-lw-12,ih);
		ix += 8; lw -= 16; iy += 7; ih -= 14; iw -= 16;

		g.drawString(this.font, UiKit.title("Attributes"), ix, iy, EldervaleV2.GOLD, false);
		String f = free + " available";
		g.drawString(this.font, f, ix + lw - this.font.width(f), iy, free > 0 ? UiKit.TEXT_HOVER : DIM, false);
		StatAttribute[] attrs = StatAttribute.values();
		for (int i = 0; i < attrs.length; i++) {
			StatAttribute a = attrs[i];
			int y = iy + 17 + i * 24;
			int pts = ClientStatsState.get(a);
			double mult = profile.multiplier(a);
			boolean main = mult >= 1.25;
			EldervaleV2.row(g,ix,y-3,lw,20,false);
			EldervaleV2.attributeIcon(g,i,ix+5,y,13);
			g.drawString(this.font, EldervaleV2.body(ATTR_NAMES[a.ordinal()]), ix + 23, y+1, WHITE, false);
			g.drawString(this.font, "x" + RpgFormat.num(mult, 2, 1), ix + lw - 52, y+1, main ? PartyGfx.classColor(v.PLAYER_CLASS) : DIM, false);
			String p = pts >= StatsConfig.MAX_POINTS_PER_ATTRIBUTE ? "MAX" : String.valueOf(pts);
			g.drawString(this.font, p, ix + lw - 6 - this.font.width(p), y+1, pts > 0 ? GOOD : DIM, false);
		}

		int bw = lw, bh = 22, bx = ix, by = iy + ih - bh - 2;
		Runnable open = () -> {
			PacketDistributor.sendToServer(new AttributeSpendPayload(-1, 0));
			this.minecraft.setScreen(new AttributesScreen());
		};
		hits.add(new Hit(bx, by, bw, bh, open));
		boolean hov = in(mpx, mpy, bx, by, bw, bh);
		EldervaleV2.button(g,bx,by,bw,bh,true,hov,true,false);
		Component label = UiKit.title("Spend Points");
		g.drawString(this.font, label, bx + (bw - this.font.width(label)) / 2, by + 7, hov ? UiKit.TEXT_HOVER : UiKit.TEXT, true);

		// stats: base -> current (+ bonus from attributes / equipment)
		int rx = ix + lw + 28, rw = iw - lw - 28;
		g.drawString(this.font, UiKit.title("Stats"), rx, iy, EldervaleV2.GOLD, false);
		double[] base = {profile.hp(), profile.def() * 100.0, profile.attSpeed(), profile.att(), profile.mana(), profile.manaRegen(), profile.speed(), StatsConfig.BASE_CRIT_CHANCE, StatsConfig.BASE_CRIT_DAMAGE / 100.0};
		double[] cur = {v.HEALT_MAX, v.DEFENCE * 100.0, v.ATTACK_SPEED, v.ATTACK, v.MANA_MAX, v.MANA_REGEN, v.SPEED, v.CRITICAL_CHANCE, v.CRITICAL_DAMAGE / 100.0};
		int[] dec = {1, 1, 2, 2, 1, 1, 3, 1, 2};
		int[] minDec = {0, 0, 1, 1, 0, 0, 2, 1, 2};
		for (int i = 0; i < 9; i++) {
			int y = iy + 17 + i * 20;
			String value = (i == 8 ? "x" : "") + RpgFormat.num(cur[i], dec[i], minDec[i]) + (i == 5 ? "/s" : i == 7 ? "%" : "");
			g.fill(rx,y+13,rx+rw,y+14,0x60455c68);
			g.drawString(this.font, EldervaleV2.body(STAT_LABELS[i]), rx, y, EldervaleV2.MUTED, false);
			int right = rx + rw;
			g.drawString(this.font, value, right - this.font.width(value), y, WHITE, false);
			double bonus = cur[i] - base[i];
			if (Math.abs(bonus) >= 0.5 * Math.pow(10.0, -dec[i])) {
				String b = "(" + RpgFormat.signed(bonus, dec[i]) + ")";
				g.drawString(this.font, b, right - this.font.width(value) - 4 - this.font.width(b), y, bonus > 0 ? GOOD : BAD, false);
			}
		}
	}

	// ---------------------------------------------------------------
	//  Placeholders (no function yet)
	// ---------------------------------------------------------------
	private void drawPlaceholder(GuiGraphics g, Tab t, int ix, int iy, int iw, int ih) {
		int cx = ix + iw / 2, cy = iy + ih / 2 - 16;
        if(t==Tab.SETTINGS){
            int size=Math.min(112,ih*55/100);
            EldervaleV2.texture(g,EldervaleV2.LOCK,cx-size/2,cy-size/2-13,size,size,256,256);
            EldervaleV2.heading(g,this.font,"Settings",cx,cy+size/2-4,1.3F,EldervaleV2.IVORY);
            UiKit.divider(g,cx-45,cx+45,cy+size/2+13,EldervaleV2.GOLD);
            EldervaleV2.heading(g,this.font,"Coming soon",cx,cy+size/2+22,0.9F,EldervaleV2.MUTED);
            return;
        }
		g.pose().pushPose();
		g.pose().translate(cx - 24, cy - 40, 0.0F);
		g.pose().scale(3.0F, 3.0F, 1.0F);
		g.blit(UiKit.RPG_ICONS, 0, 0, t.ordinal() * 16.0F, 0.0F, 16, 16, 128, 32);
		g.pose().popPose();
		Component c = UiKit.title("Coming soon");
		g.drawString(this.font, c, cx - this.font.width(c) / 2, cy + 18, UiKit.TEXT_HOVER, true);
		String d = switch (t) {
			case QUESTS -> "Active and completed quests will appear here.";
			case MAP -> "The world map will appear here.";
			default -> "Interface settings will appear here.";
		};
		g.drawString(this.font, d, cx - this.font.width(d) / 2, cy + 34, DIM, false);
	}
}
