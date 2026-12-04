package net.mcreator.eldervale.inventory;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.SlotItemHandler;

/** Identical slot IDs on both logical sides; only the client changes coordinates.
 * No crafting slots, no second copy of the vanilla inventory. */
public final class BackpackMenu extends AbstractContainerMenu {
    public static final int STORAGE_START = 5;
    public static final int EXTRA_START = STORAGE_START + BackpackData.VANILLA_STORAGE;
    public static final int HOTBAR_START = EXTRA_START + BackpackData.MAX_EXTRA;
    private final BackpackData data;
    private final Player owner;

    public BackpackMenu(int id, Inventory inv) {
        this(id, inv, new BackpackData());
    }

    public BackpackMenu(int id, Inventory inv, BackpackData data) {
        super(BackpackRegistry.MENU, id);
        owner = inv.player;
        this.data = data;
        // Reuse vanilla armor/offhand rules and equip callbacks, not its Slot instances.
        for (int i = 0; i < 4; i++)
            addSlot(new EquipmentSlot(inv, 39 - i, owner.inventoryMenu.getSlot(5 + i)));
        addSlot(new EquipmentSlot(inv, 40, owner.inventoryMenu.getSlot(45)));
        for (int i = 9; i < 36; i++) addSlot(new PlayerSlot(inv, i));
        for (int i = 0; i < BackpackData.MAX_EXTRA; i++) addSlot(new ExtraSlot(i));
        for (int i = 0; i < 9; i++) addSlot(new PlayerSlot(inv, i));
        addDataSlot(new DataSlot() {
            @Override public int get() { return data.tier(); }
            @Override public void set(int value) { data.setSyncedTier(value); }
        });
    }

    public int capacity() { return data.capacity(); }
    public int tier() { return data.tier(); }
    public int storageEnd() { return STORAGE_START + capacity(); }
    private boolean locked(int index) { return index >= storageEnd() && index < HOTBAR_START; }

    @Override public boolean stillValid(Player p) {
        return p == owner && p.isAlive() && !p.isCreative() && !p.isSpectator();
    }

    @Override public void clicked(int id, int button, ClickType type, Player p) {
        if (locked(id) || id >= slots.size()) return;
        super.clicked(id, button, type, p);
    }

    @Override public void removed(Player p) {
        // Vanilla's cursor-return routine only searches vanilla slots. Preserve
        // the cursor in extra storage first when it can be safely stored.
        if (p instanceof ServerPlayer server && p.isAlive() && !server.hasDisconnected()
                && !getCarried().isEmpty()) data.insertOverflow(getCarried());
        super.removed(p);
    }

    @Override public ItemStack quickMoveStack(Player p, int index) {
        if (index < 0 || index >= slots.size() || locked(index)) return ItemStack.EMPTY;
        Slot slot = getSlot(index);
        if (!slot.hasItem() || !slot.mayPickup(p)) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        boolean moved = false;
        if (index < STORAGE_START) {
            moved = moveItemStackTo(stack, STORAGE_START, storageEnd(), false);
            if (!stack.isEmpty()) moved |= moveItemStackTo(stack, HOTBAR_START, HOTBAR_START + 9, false);
        } else {
            for (int i = 0; i < 4 && !stack.isEmpty(); i++) {
                Slot armor = getSlot(i);
                if (!armor.hasItem() && armor.mayPlace(stack))
                    moved |= moveItemStackTo(stack, i, i + 1, false);
            }
            if (!stack.isEmpty()) {
                if (index < HOTBAR_START) moved |= moveItemStackTo(stack, HOTBAR_START, HOTBAR_START + 9, false);
                else moved |= moveItemStackTo(stack, STORAGE_START, storageEnd(), false);
            }
        }
        if (!moved || stack.getCount() == original.getCount()) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY, original);
        else slot.setChanged();
        slot.onTake(p, stack);
        return original;
    }

    // Coordinates and visibility are presentation-only. Never called by the server.
    public void setViewPosition(int index, boolean visible, int x, int y) {
        Slot slot = getSlot(index);
        slot.x = visible ? x : -10000;
        slot.y = visible ? y : -10000;
        if (slot instanceof ViewSlot view) view.setVisible(visible);
    }

    private interface ViewSlot { void setVisible(boolean visible); }

    private static class PlayerSlot extends Slot implements ViewSlot {
        private boolean visible = true;
        PlayerSlot(Inventory inv, int index) { super(inv, index, 0, 0); }
        @Override public boolean isActive() { return visible; }
        @Override public void setVisible(boolean value) { visible = value; }
    }

    private static final class EquipmentSlot extends PlayerSlot {
        private final Slot vanilla;
        EquipmentSlot(Inventory inv, int index, Slot vanilla) {
            super(inv, index); this.vanilla = vanilla;
        }
        @Override public boolean mayPlace(ItemStack stack) { return vanilla.mayPlace(stack); }
        @Override public boolean mayPickup(Player p) { return vanilla.mayPickup(p); }
        @Override public int getMaxStackSize() { return vanilla.getMaxStackSize(); }
        @Override public int getMaxStackSize(ItemStack stack) { return vanilla.getMaxStackSize(stack); }
        @Override public void setByPlayer(ItemStack stack, ItemStack previous) { vanilla.setByPlayer(stack, previous); }
        @Override public void onTake(Player p, ItemStack stack) { vanilla.onTake(p, stack); }
    }

    private final class ExtraSlot extends SlotItemHandler implements ViewSlot {
        private final int extra;
        private boolean visible = true;
        ExtraSlot(int extra) { super(data.items(), extra, 0, 0); this.extra = extra; }
        private boolean unlocked() { return extra < data.unlockedExtra(); }
        @Override public boolean isActive() { return visible && unlocked(); }
        @Override public void setVisible(boolean value) { visible = value; }
        @Override public boolean mayPlace(ItemStack stack) { return unlocked() && super.mayPlace(stack); }
        @Override public boolean mayPickup(Player p) { return unlocked() && super.mayPickup(p); }
    }
}
