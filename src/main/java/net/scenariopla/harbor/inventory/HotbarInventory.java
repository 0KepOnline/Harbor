package net.scenariopla.harbor.inventory;

import net.minecraft.server.v1_5_R3.EntityHuman;
import net.minecraft.server.v1_5_R3.ItemStack;
import net.minecraft.server.v1_5_R3.PlayerInventory;
import net.minecraft.server.v1_5_R3.Slot;
import org.bukkit.inventory.InventoryView;

public final class HotbarInventory extends PlayerInventory {

    public static final class TestingSlot extends Slot {
        private final Slot real;
        private ItemStack itemStack;
        private boolean written;

        public TestingSlot(Slot real) {
            super(real.inventory, real.index, 0, 0);

            this.real = real;
            ItemStack itemStack = real.getItem();
            this.itemStack = itemStack == null ? null : itemStack.cloneItemStack();
        }



        @Override
        public ItemStack getItem() {
            return itemStack;
        }

        @Override
        public void set(ItemStack itemStack) {
            written |= itemStack != null;
            this.itemStack = itemStack;
        }

        @Override
        public void e() { }

        @Override
        public boolean isAllowed(ItemStack itemStack) {
            return real.isAllowed(itemStack);
        }


        public boolean isWritten() {
            return written;
        }
    }


    public HotbarInventory(EntityHuman owner) {
        super(owner);
        this.items = new ItemStack[9];
    }



    private boolean inRange(int slot) {
        return slot >= 0 && slot < getSize();
    }


    @Override
    public ItemStack getItem(int slot) {
        return inRange(slot) ? super.getItem(slot) : null;
    }

    @Override
    public void setItem(int slot, ItemStack itemStack) {
        if (inRange(slot)) {
            super.setItem(slot, itemStack);
        }
    }

    @Override
    public ItemStack splitStack(int slot, int amount) {
        return inRange(slot) ? super.splitStack(slot, amount) : null;
    }

    @Override
    public ItemStack splitWithoutUpdate(int slot) {
        return inRange(slot) ? super.splitWithoutUpdate(slot) : null;
    }


    public static boolean isLockedSlot(InventoryView inventoryView, int rawSlot) {
        int slot = inventoryView.convertSlot(rawSlot);
        return rawSlot >= inventoryView.getTopInventory().getSize() && slot >= 9 && slot < 36;
    }
}
