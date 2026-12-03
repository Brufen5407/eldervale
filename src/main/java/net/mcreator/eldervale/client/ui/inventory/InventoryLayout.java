package net.mcreator.eldervale.client.ui.inventory;

/**
 * Geometry of the Eldervale inventory window. Numbers only: no drawing and no game state.
 *
 * Why the slots keep the vanilla arrangement: in Minecraft the server only ever receives a slot INDEX
 * (ServerboundContainerClickPacket); slot x/y are used by the client alone, for hit-testing and drawing, and are
 * relative to leftPos/topPos. The Slot x/y fields cannot be changed, so the window is built AROUND the vanilla slot
 * positions (176x166 block) and only the screen origin (leftPos/topPos) is moved. Hit-boxes, indices and
 * interaction logic therefore stay exactly the vanilla ones.
 *
 * Everything is expressed in GUI pixels (the player's normal GUI scale). If the screen is too small the layout
 * degrades: no header (compact) and/or no side panel.
 */
public record InventoryLayout(boolean compact, boolean showSide, int margin, int headerH,
		int panelX, int panelY, int panelW, int panelH,
		int blockX, int blockY,
		int sideX, int sideY, int sideW, int sideH,
		int windowRight) {

	/** A rectangle relative to the block origin (blockX, blockY). */
	public record Rect(int x, int y, int w, int h) {
	}

	/** Vanilla size of the player inventory area. */
	public static final int BLOCK_W = 176, BLOCK_H = 166;
	public static final int SIDE_W = 124, GAP = 4;
	private static final int HEADER_H = 14;
	/** Height reserved at the bottom of the side panel for the (future) accessory slots. */
	public static final int ACCESSORIES_H = 48;

	// ---- regions relative to the block origin (they enclose the real vanilla slots) ----
	public static final Rect CHARACTER = new Rect(4, 4, 91, 78); // armor column + model + offhand
	public static final Rect MODEL = new Rect(26, 8, 50, 71);
	public static final Rect CRAFTING = new Rect(97, 4, 75, 54); // 2x2 grid + result
	public static final Rect INFO = new Rect(97, 60, 75, 22); // slot counter
	public static final Rect GRID = new Rect(4, 82, 168, 56); // 27 main slots
	public static final Rect HOTBAR = new Rect(4, 139, 168, 22); // 9 hotbar slots

	public static InventoryLayout compute(int screenW, int screenH) {
		boolean compact = screenH < BLOCK_H + 16 + HEADER_H + 8;
		int margin = compact ? 4 : 8;
		int headerH = compact ? 0 : HEADER_H;
		int panelW = BLOCK_W + 2 * margin;
		int panelH = BLOCK_H + 2 * margin + headerH;
		boolean showSide = screenW >= panelW + GAP + SIDE_W + 8;
		int totalW = showSide ? panelW + GAP + SIDE_W : panelW;
		int x = Math.max(0, (screenW - totalW) / 2);
		int y = Math.max(2, (screenH - panelH) / 2);
		int blockX = x + margin;
		int blockY = y + headerH + margin;
		int sideX = x + panelW + GAP;
		return new InventoryLayout(compact, showSide, margin, headerH, x, y, panelW, panelH, blockX, blockY, sideX, y, SIDE_W, panelH, x + totalW);
	}

	public int windowBottom() {
		return panelY + panelH;
	}

	/** True if the point is anywhere inside the whole window (panel and side panel, gap included). */
	public boolean containsWindow(double mx, double my) {
		return mx >= panelX && mx < windowRight && my >= panelY && my < windowBottom();
	}

	/** Top of the accessories area inside the side panel. */
	public int accessoriesY() {
		return sideY + sideH - ACCESSORIES_H;
	}

	/** Lowest y the item details may use. */
	public int detailsBottom() {
		return accessoriesY() - 8;
	}
}
