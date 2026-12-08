package net.scenariopla.harbor.inventory;

import net.minecraft.server.v1_5_R3.EntityHuman;
import net.minecraft.server.v1_5_R3.TileEntityDispenser;
import net.minecraft.server.v1_5_R3.TileEntityHopper;

import org.bukkit.Bukkit;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

import org.bukkit.craftbukkit.v1_5_R3.inventory.CraftInventory;

public final class CustomInventoryFactory {
    public static final int SLOTS_HOPPER = 5;
    public static final int SLOTS_DISPENSER = 9;
    public static final int SLOTS_CHEST = 27;
    public static final int SLOTS_CHEST_DOUBLE = 54;


    private CustomInventoryFactory() { }



    // for <=5 slots menu
    private static final class TilelessEntitylessHopper extends TileEntityHopper {
        @Override
        public boolean a(EntityHuman human) {
            return true;
        } // always opens
        @Override
        public InventoryHolder getOwner() {
            return null;
        }
    }
    // for >5, <=9 slots menu
    private static final class TilelessEntitylessDispenser extends TileEntityDispenser {
        @Override
        public boolean a(EntityHuman human) {
            return true;
        } // always opens
        @Override
        public InventoryHolder getOwner() {
            return null;
        }
    }



    public static Inventory create(InventoryType type, int size, String title) {
        switch (type)
        {
            case HOPPER:
                TilelessEntitylessHopper inventoryHopper = new TilelessEntitylessHopper();
                inventoryHopper.a(title); // set own name
                return new CraftInventory(inventoryHopper);
            case DISPENSER:
            case DROPPER:
                TilelessEntitylessDispenser inventoryDispenser = new TilelessEntitylessDispenser();
                inventoryDispenser.a(title); // set own name
                return new CraftInventory(inventoryDispenser);
            default:
                return Bukkit.createInventory(null, size, title);
        }
    }
}
