package net.mcreator.eldervale.client.ui.inventory;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.entity.player.Player;
import net.minecraft.network.chat.Component;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.inventory.EffectRenderingInventoryScreen;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.Minecraft;

import net.mcreator.eldervale.client.party.PartyGfx;
import net.mcreator.eldervale.client.ui.kit.UiKit;
import net.mcreator.eldervale.network.EldervaleModVariables;

/**
 * Eldervale replacement for the vanilla survival / adventure inventory screen.
 *
 * It is a plain vanilla container screen on the REAL player menu (player.inventoryMenu, i.e. {@link InventoryMenu}):
 * the slots, every click type (left, right, shift, double click, drag, number keys, drop), the cursor stack,
 * closing, the server authority and the synchronisation are all inherited from Minecraft untouched. Nothing here
 * copies items, stores items or sends packets. Only the drawing changes.
 *
 * Extends EffectRenderingInventoryScreen (like the vanilla InventoryScreen) so the potion-effect list is kept.
 * Creative keeps the vanilla screen (see {@link EldervaleInventoryOpenEvents}).
 * The vanilla recipe book is NOT integrated in this phase (see report).
 */
public class EldervaleInventoryScreen extends EffectRenderingInventoryScreen<InventoryMenu> {

	private InventoryLayout layout;

	public EldervaleInventoryScreen(Player player) {
		super(player.inventoryMenu, player.getInventory(), Component.translatable("container.crafting"));
	}

	@Override
	protected void init() {
		super.init();
		this.layout = InventoryLayout.compute(this.width, this.height);
		// Slot x/y are relative to leftPos/topPos: moving only the origin keeps every hit-box coherent.
		this.leftPos = layout.blockX();
		this.topPos = layout.blockY();
		// Vanilla draws the status effects at leftPos + imageWidth + 2: make that the right edge of our window.
		this.imageWidth = layout.windowRight() - layout.blockX();
	}

	/** Same behaviour as the vanilla screen when the game mode changes to creative while the screen is open. */
	@Override
	public void containerTick() {
		super.containerTick();
		Minecraft mc = this.minecraft;
		if (mc != null && mc.player != null && mc.gameMode != null && mc.gameMode.hasInfiniteItems())
			mc.setScreen(new InventoryScreen(mc.player)); // not replaced for creative; vanilla then opens the creative screen
	}

	/**
	 * Clicking on our panels (margins, header, side panel) must count as "inside the window": otherwise vanilla would
	 * drop the carried stack on the ground, because those areas lie outside the 176x166 block of real slots.
	 */
	@Override
	protected boolean hasClickedOutside(double mouseX, double mouseY, int guiLeft, int guiTop, int mouseButton) {
		return layout == null || !layout.containsWindow(mouseX, mouseY);
	}

	/** Vanilla labels are drawn dark on the vanilla texture; our labels are drawn in renderBg. */
	@Override
	protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
	}

	@Override
	protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
		LocalPlayer player = this.minecraft != null ? this.minecraft.player : null;
		if (player == null || layout == null)
			return;
		EldervaleModVariables.PlayerVariables vars = player.getData(EldervaleModVariables.PLAYER_VARIABLES);
		int accent = vars.PLAYER_CLASS == null || vars.PLAYER_CLASS.isEmpty() ? UiKit.GOLD : PartyGfx.classColor(vars.PLAYER_CLASS);

		ItemStack carried = this.menu.getCarried();
		Slot hovered = slotAt(mouseX, mouseY);
		boolean resultReady = this.menu.getSlot(InventoryMenu.RESULT_SLOT).hasItem();
		int total = player.getInventory().items.size(), used = 0;
		for (ItemStack s : player.getInventory().items)
			if (!s.isEmpty())
				used++;

		InventoryRenderer.drawWindow(g, this.font, layout, accent, player.getGameProfile().getName(), resultReady, used, total);
		InventoryRenderer.drawModel(g, layout, mouseX, mouseY, player);
		InventoryRenderer.drawSlots(g, layout, this.menu.slots, hovered, carried, this.minecraft.player.getInventory().selected, resultReady);
		if (layout.showSide()) {
			ItemStack shown = hovered != null && hovered.hasItem() ? hovered.getItem() : carried;
			ItemDetailsPanel.render(g, this.font, this.minecraft, layout, accent, shown, hovered == null || !hovered.hasItem());
			InventoryRenderer.drawAccessoryPlaceholders(g, this.font, layout);
		}
	}

	/** Same hit-test as the vanilla screen (slot box 16x16 plus 1px), used only to choose what to draw. */
	private Slot slotAt(double mouseX, double mouseY) {
		double mx = mouseX - this.leftPos, my = mouseY - this.topPos;
		for (Slot s : this.menu.slots) {
			if (s.isActive() && mx >= s.x - 1 && mx < s.x + 17 && my >= s.y - 1 && my < s.y + 17)
				return s;
		}
		return null;
	}
}
