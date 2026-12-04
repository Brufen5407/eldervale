package net.mcreator.eldervale.inventory;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.util.INBTSerializable;
import net.neoforged.neoforge.items.ItemStackHandler;

/** Persistent server-owned extension of the 27 vanilla storage slots. */
public final class BackpackData implements INBTSerializable<CompoundTag> {
    public static final int VANILLA_STORAGE = 27;
    public static final int MAX_EXTRA = 81;
    public static final int MAX_TIER = 5;
    private static final int[] CAPACITIES = {36, 45, 54, 72, 90, 108};
    private final ItemStackHandler items = new ItemStackHandler(MAX_EXTRA);
    private int tier;

    public int tier() { return tier; }
    public int capacity() { return CAPACITIES[tier]; }
    public int unlockedExtra() { return capacity() - VANILLA_STORAGE; }
    public ItemStackHandler items() { return items; }
    private static int clampTier(int n) { return Math.max(0, Math.min(MAX_TIER, n)); }

    /** Server only. Never destroy contents on a downgrade. */
    public boolean trySetTier(int n) {
        if (n < 0 || n > MAX_TIER) return false;
        for (int i = CAPACITIES[n] - VANILLA_STORAGE; i < MAX_EXTRA; i++)
            if (!items.getStackInSlot(i).isEmpty()) return false;
        tier = n;
        return true;
    }

    /** Client menu DataSlot only. */
    void setSyncedTier(int n) { tier = clampTier(n); }

    /** Inserts into unlocked extra storage, mutating the caller's remainder only. */
    public int insertOverflow(ItemStack source) {
        if (source.isEmpty()) return 0;
        int original = source.getCount();
        ItemStack remainder = source.copy();
        for (int pass = 0; pass < 2 && !remainder.isEmpty(); pass++) {
            for (int i = 0; i < unlockedExtra() && !remainder.isEmpty(); i++) {
                if (items.getStackInSlot(i).isEmpty() != (pass == 1)) continue;
                remainder = items.insertItem(i, remainder, false);
            }
        }
        int moved = original - remainder.getCount();
        if (moved > 0) source.setCount(remainder.getCount());
        return moved;
    }

    @Override public CompoundTag serializeNBT(HolderLookup.Provider provider) {
        CompoundTag tag = new CompoundTag();
        tag.putInt("Tier", tier);
        tag.put("Items", items.serializeNBT(provider));
        return tag;
    }

    @Override public void deserializeNBT(HolderLookup.Provider provider, CompoundTag tag) {
        tier = clampTier(tag.getInt("Tier"));
        CompoundTag stored = tag.getCompound("Items").copy();
        stored.putInt("Size", MAX_EXTRA);
        items.deserializeNBT(provider, stored);
        // Repair inconsistent saves rather than hiding or deleting existing items.
        while (tier < MAX_TIER && !trySetTier(tier)) tier++;
    }
}
