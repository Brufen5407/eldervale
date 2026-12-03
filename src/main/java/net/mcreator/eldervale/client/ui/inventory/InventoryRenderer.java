package net.mcreator.eldervale.client.ui.inventory;

import java.util.List;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.entity.player.Player;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.Font;

import net.mcreator.eldervale.client.ui.kit.EldervaleV2;
import net.mcreator.eldervale.client.ui.kit.UiKit;
import net.mcreator.eldervale.client.ui.inventory.InventoryLayout.Rect;

/**
 * Drawing only. Slot frames are drawn BEHIND the real vanilla slots: items, counts, empty-slot silhouettes, the
 * carried stack and the vanilla tooltip are still drawn by the vanilla container screen on top, so what the
 * player sees is always the real slot content.
 */
public final class InventoryRenderer {

	private static final int DIM = UiKit.TEXT_DIM;
	private static final int BAD = 0xFFC9605A;

	private InventoryRenderer() {
	}

	// ---------------------------------------------------------------
	//  Window: panel, header, sections, labels
	// ---------------------------------------------------------------
	public static void drawWindow(GuiGraphics g, Font font, InventoryLayout l, int accent, String playerName, boolean resultReady, int usedSlots, int totalSlots) {
		int accentRgb = accent & 0xFFFFFF;
		UiKit.glassPanel(g, l.panelX(), l.panelY(), l.panelW(), l.panelH(), accentRgb);
		if (l.headerH() > 0) {
			g.drawString(font, UiKit.title("Inventory"), l.panelX() + 14, l.panelY() + 8, UiKit.TEXT_HOVER, true);
			g.drawString(font, playerName, l.panelX() + l.panelW() - 14 - font.width(playerName), l.panelY() + 9, DIM, false);
			UiKit.divider(g, l.panelX() + 10, l.panelX() + l.panelW() - 10, l.panelY() + 20, UiKit.GOLD & 0xFFFFFF);
		}

		int bx = l.blockX(), by = l.blockY();
		inset(g, bx, by, InventoryLayout.CHARACTER);
		inset(g, bx, by, InventoryLayout.CRAFTING);
		inset(g, bx, by, InventoryLayout.INFO);
		inset(g, bx, by, InventoryLayout.GRID);
		inset(g, bx, by, InventoryLayout.HOTBAR);
		// hairline that separates the hotbar from the main grid (between the two rows of slot frames, no overlap)
		UiKit.gradientH(g, bx + 10, by + 139, 156, 1, UiKit.argb(UiKit.GOLD, 0), UiKit.argb(UiKit.GOLD, 0xA0));

		// crafting label, arrow and slot counter
		g.drawString(font, UiKit.title("Crafting"), bx + 101, by + 6, UiKit.TEXT_HOVER, true);
		drawArrow(g, bx + 138, by + 36, resultReady);
		String used = usedSlots + " / " + totalSlots + " slots";
		g.drawString(font, used, bx + InventoryLayout.INFO.x() + 6, by + InventoryLayout.INFO.y() + 7, DIM, false);
	}

	private static void inset(GuiGraphics g, int bx, int by, Rect r) {
		UiKit.insetBox(g, bx + r.x(), by + r.y(), r.w(), r.h());
	}

	private static void drawArrow(GuiGraphics g, int ax, int ay, boolean ready) {
		int c = ready ? UiKit.GOLD_LIGHT : UiKit.argb(UiKit.GOLD, 0x90);
		g.fill(ax, ay - 1, ax + 9, ay + 1, c);
		for (int i = 0; i < 4; i++)
			g.fill(ax + 9 + i, ay - 4 + i, ax + 10 + i, ay + 4 - i, c);
	}

	// ---------------------------------------------------------------
	//  Player model (same call and box as the vanilla inventory)
	// ---------------------------------------------------------------
	public static void drawModel(GuiGraphics g, InventoryLayout l, int mouseX, int mouseY, Player player) {
		int bx = l.blockX(), by = l.blockY();
		Rect m = InventoryLayout.MODEL;
		UiKit.nineSlice(g, UiKit.SLOT, bx + m.x(), by + m.y(), m.w(), m.h(), 0, 0, 18, 18, 18, 18, 2);
		InventoryScreen.renderEntityInInventoryFollowsMouse(g, bx + 26, by + 8, bx + 75, by + 78, 30, 0.0625F, (float) mouseX, (float) mouseY, player);
	}

	// ---------------------------------------------------------------
	//  Slot frames and states (behind the real slots)
	// ---------------------------------------------------------------
	/**
	 * @param slots          the real menu slots (read only: x / y / index come from the vanilla menu)
	 * @param hovered        slot under the mouse, or null
	 * @param carried        stack on the cursor (read only)
	 * @param selectedHotbar selected hotbar index 0..8
	 */
	public static void drawSlots(GuiGraphics g, InventoryLayout l, List<Slot> slots, Slot hovered, ItemStack carried, int selectedHotbar, boolean resultReady) {
		int bx = l.blockX(), by = l.blockY();
		// pass 1: base frames
		for (Slot s : slots) {
			if (!s.isActive())
				continue;
			int fx = bx + s.x - 1, fy = by + s.y - 1;
			if (s.index == InventoryMenu.RESULT_SLOT)
				UiKit.glowRect(g, fx, fy, 18, 18, UiKit.GOLD, resultReady ? 0.20F + 0.08F * UiKit.pulse(0.8F) : 0.10F, 3);
			UiKit.nineSlice(g, UiKit.SLOT, fx, fy, 18, 18, 0, 0, 18, 18, 18, 18, 2);
		}
		// pass 2: states (drawn after every frame so neighbouring frames never cover a glow)
		int selected = InventoryMenu.USE_ROW_SLOT_START + selectedHotbar;
		for (Slot s : slots) {
			if (!s.isActive())
				continue;
			int fx = bx + s.x - 1, fy = by + s.y - 1;
			if (s.index == selected)
				EldervaleV2.outline(g, fx, fy, 18, 18, UiKit.GOLD_LIGHT);
			if (s == hovered) {
				boolean blocked = !carried.isEmpty() && s.index != InventoryMenu.RESULT_SLOT && !s.mayPlace(carried);
				int rgb = blocked ? BAD & 0xFFFFFF : UiKit.CYAN & 0xFFFFFF;
				UiKit.glowRect(g, fx, fy, 18, 18, rgb, 0.23F, 2);
				EldervaleV2.outline(g, fx, fy, 18, 18, UiKit.argb(rgb, 0xD0));
			}
		}
	}

	// ---------------------------------------------------------------
	//  Future accessories: graphic placeholder only (not real slots, no interaction)
	// ---------------------------------------------------------------
	public static void drawAccessoryPlaceholders(GuiGraphics g, Font font, InventoryLayout l) {
		int x = l.sideX() + 8, y = l.accessoriesY();
		g.drawString(font, "Accessories", x, y, DIM, false);
		for (int i = 0; i < 3; i++) {
			int sx = x + i * 22, sy = y + 11;
			UiKit.nineSlice(g, UiKit.SLOT, sx, sy, 18, 18, 0, 0, 18, 18, 18, 18, 2);
			g.fill(sx + 2, sy + 2, sx + 16, sy + 16, 0x90070B14);
		}
		g.drawString(font, "Coming soon", x, y + 33, DIM, false);
	}
}
