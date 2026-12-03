package net.mcreator.eldervale.client.ui.inventory;

import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.api.distmarker.Dist;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.Minecraft;

/**
 * Replaces the vanilla {@link InventoryScreen} with {@link EldervaleInventoryScreen}, same pattern as
 * EldervalePauseScreen. The normal inventory key (and its rebinding) keeps working: Minecraft opens the vanilla
 * screen, and this hook swaps it before it is shown. Any other code that calls setScreen(new InventoryScreen(...))
 * (for example the "Open inventory" button of the RPG menu) is swapped the same way.
 *
 * Creative and spectator keep the vanilla behaviour.
 */
@EventBusSubscriber(value = Dist.CLIENT)
public class EldervaleInventoryOpenEvents {

	/** Set to false to get the vanilla inventory back without removing any code. */
	public static final boolean ENABLED = true;

	@SubscribeEvent
	public static void onOpening(ScreenEvent.Opening event) {
		if (!ENABLED || !(event.getNewScreen() instanceof InventoryScreen))
			return;
		Minecraft mc = Minecraft.getInstance();
		LocalPlayer player = mc.player;
		if (player == null || mc.gameMode == null)
			return;
		// creative: vanilla InventoryScreen turns itself into the creative screen; spectator: untouched
		if (mc.gameMode.hasInfiniteItems() || player.isSpectator())
			return;
		event.setNewScreen(new EldervaleInventoryScreen(player));
	}
}
