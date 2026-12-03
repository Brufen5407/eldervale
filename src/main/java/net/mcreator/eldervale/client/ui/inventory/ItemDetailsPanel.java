package net.mcreator.eldervale.client.ui.inventory;

import java.util.List;

import net.minecraft.world.item.ItemStack;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.network.chat.Component;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.Font;
import net.minecraft.client.Minecraft;

import net.mcreator.eldervale.client.ui.kit.UiKit;

/**
 * Presentation of {@link ItemInfo} in the side panel. Draws only; it never touches items or slots.
 * Same visual language as the Inventory tab of the RPG menu (glass panel, SLOT frame, divider, durability bar).
 */
public final class ItemDetailsPanel {

	private static final int DIM = UiKit.TEXT_DIM;
	private static final int WHITE = 0xFFEDE6D6;

	private ItemDetailsPanel() {
	}

	public static void render(GuiGraphics g, Font font, Minecraft mc, InventoryLayout l, int accent, ItemStack stack, boolean onCursor) {
		int x = l.sideX(), y = l.sideY(), w = l.sideW();
		UiKit.glassPanel(g, x, y, w, l.sideH(), accent & 0xFFFFFF);
		int ix = x + 8, iw = w - 16;
		g.drawString(font, UiKit.title("Item details"), ix, y + 9, UiKit.TEXT_HOVER, true);
		UiKit.divider(g, ix, ix + iw, y + 22, UiKit.GOLD & 0xFFFFFF);
		UiKit.divider(g, ix, ix + iw, l.accessoriesY() - 5, UiKit.GOLD & 0xFFFFFF);

		int top = y + 28, limit = l.detailsBottom();
		if (stack.isEmpty()) {
			g.drawString(font, "Hover an item", ix, top + 4, DIM, false);
			g.drawString(font, "to inspect it.", ix, top + 15, DIM, false);
			return;
		}

		ItemInfo info = ItemInfo.of(mc, stack);

		// icon + name (the name keeps the colour of the vanilla tooltip, e.g. rarity)
		UiKit.nineSlice(g, UiKit.SLOT, ix, top, 22, 22, 0, 0, 18, 18, 18, 18, 2);
		g.renderItem(stack, ix + 3, top + 3);
		g.renderItemDecorations(font, stack, ix + 3, top + 3);
		List<FormattedCharSequence> name = font.split(info.name(), iw - 28);
		int shown = Math.min(3, name.size());
		for (int n = 0; n < shown; n++)
			g.drawString(font, name.get(n), ix + 28, top + n * 10, WHITE, false);
		int cy = top + Math.max(26, shown * 10 + 4);

		String qty = "Quantity: " + info.count() + (info.maxStack() > 1 ? " / " + info.maxStack() : "");
		g.drawString(font, qty, ix, cy, WHITE, false);
		cy += 11;
		if (onCursor) {
			g.drawString(font, "On cursor", ix, cy, DIM, false);
			cy += 11;
		}
		UiKit.divider(g, ix, ix + iw, cy + 2, UiKit.CYAN & 0xFFFFFF);
		cy += 8;

		if (info.durabilityMax() > 0 && cy + 16 <= limit) {
			bar(g, font, ix, cy, iw, "Durability", info.durabilityLeft() + " / " + info.durabilityMax(), info.durabilityLeft() / (double) info.durabilityMax(), UiKit.CYAN);
			cy += 22;
		}

		// remaining tooltip lines (enchantments, lore, attributes...), as many as fit
		List<Component> extra = info.extraLines();
		for (int i = 0; i < extra.size(); i++) {
			Component line = extra.get(i);
			if (line.getString().isEmpty())
				continue;
			for (FormattedCharSequence row : font.split(line, iw)) {
				if (cy + 9 > limit) {
					g.drawString(font, "...", ix, Math.min(cy, limit - 9), DIM, false);
					return;
				}
				g.drawString(font, row, ix, cy, WHITE, false);
				cy += 9;
			}
		}
	}

	/** Same look as the bar of the Inventory tab of the RPG menu. */
	private static void bar(GuiGraphics g, Font font, int x, int y, int w, String label, String value, double ratio, int color) {
		g.drawString(font, label, x, y, DIM, false);
		g.drawString(font, value, x + w - font.width(value), y, WHITE, false);
		int by = y + 10, bh = 6;
		g.fill(x - 1, by - 1, x + w + 1, by + bh + 1, 0xFF0A090D);
		g.fill(x, by, x + w, by + bh, 0xFF120D26);
		int fw = (int) Math.round(Math.max(0.0, Math.min(1.0, ratio)) * w);
		if (fw > 0) {
			g.fillGradient(x, by, x + fw, by + bh, UiKit.lerpColor(color, 0xFFFFFF, 0.25F) | 0xFF000000, color);
			g.fill(x, by, x + fw, by + 1, UiKit.lerpColor(color & 0xFFFFFF, 0xFFFFFF, 0.25F) | 0xFF000000);
		}
	}
}
