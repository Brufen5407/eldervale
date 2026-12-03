package net.mcreator.eldervale.client.ui.inventory;

import java.util.List;

import net.minecraft.world.item.ItemStack;
import net.minecraft.network.chat.Component;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.Minecraft;

/**
 * Data access for the item details panel. Reads ONLY what the stack really carries: the vanilla tooltip lines
 * (name with its rarity colour, enchantments, lore, attribute lines, and anything other mods or later Eldervale
 * systems add to the tooltip), the stack size and the vanilla durability.
 *
 * Nothing is invented here. Future RPG data (rarity, requirements, bonuses, RPG durability, binding) plugs in at
 * this single point, without touching layout or rendering.
 */
public record ItemInfo(Component name, int count, int maxStack, int durabilityLeft, int durabilityMax, List<Component> extraLines) {

	public static ItemInfo of(Minecraft mc, ItemStack stack) {
		List<Component> lines = Screen.getTooltipFromItem(mc, stack);
		Component name = lines.isEmpty() ? stack.getHoverName() : lines.get(0);
		List<Component> extra = lines.size() > 1 ? lines.subList(1, lines.size()) : List.of();
		int max = stack.isDamageableItem() ? stack.getMaxDamage() : 0;
		int left = max > 0 ? Math.max(0, max - stack.getDamageValue()) : 0;
		return new ItemInfo(name, stack.getCount(), stack.getMaxStackSize(), left, max, extra);
	}
}
