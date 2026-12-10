package net.scenariopla.harbor.inventory;

import net.minecraft.server.v1_5_R3.EntityHuman;
import net.minecraft.server.v1_5_R3.ItemStack;
import net.minecraft.server.v1_5_R3.PlayerInventory;

public final class HotbarInventory extends PlayerInventory {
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
}
