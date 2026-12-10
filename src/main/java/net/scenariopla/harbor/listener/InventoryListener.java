package net.scenariopla.harbor.listener;

import net.scenariopla.harbor.inventory.HotbarInventory;
import net.scenariopla.harbor.inventory.HotbarInventory.TestingSlot;
import net.scenariopla.harbor.world.WorldManager;

import net.minecraft.server.v1_5_R3.ItemStack;
import net.minecraft.server.v1_5_R3.Container;
import net.minecraft.server.v1_5_R3.EntityHuman;
import net.minecraft.server.v1_5_R3.Slot;
import org.bukkit.Bukkit;
import org.bukkit.craftbukkit.v1_5_R3.entity.CraftPlayer;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.*;
import org.bukkit.inventory.InventoryView;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.List;

public final class InventoryListener implements Listener {
    private final JavaPlugin plugin;
    private final WorldManager worlds;

    public InventoryListener(JavaPlugin plugin, WorldManager worlds) {
        this.plugin = plugin;
        this.worlds = worlds;
    }

    public void register() {
        Bukkit.getPluginManager().registerEvents(this, plugin);
    }



    private boolean isEditAllowed(InventoryInteractEvent event) {
        return event.getWhoClicked() instanceof Player
                && worlds.isWorldProtectionDisabled((Player) event.getWhoClicked())
                && !worlds.isWorldSelectorMenuInventory(event.getInventory());
    }

    @SuppressWarnings("unchecked")
    private static boolean shiftStepHitsLockedSlot(InventoryView view, EntityHuman entityHuman, int rawSlot) {
        Container container = entityHuman.activeContainer;
        List<Slot> slots = container.c;
        List<TestingSlot> testingSlots = new ArrayList<>(slots.size());
        for (Slot slot : slots) {
            testingSlots.add(new TestingSlot(slot));
        }
        container.c = testingSlots;
        try {
            container.b(entityHuman, rawSlot);
        } catch (RuntimeException e) {
            return true;
        } finally {
            container.c = slots;
        }
        for (int slot = 0; slot < testingSlots.size(); slot++) {
            if (testingSlots.get(slot).isWritten() && HotbarInventory.isLockedSlot(view, slot)) {
                return true;
            }
        }
        return false;
    }

    private static void shiftClickResult(InventoryView view, Player player, int rawSlot) {
        EntityHuman entityHuman = ((CraftPlayer) player).getHandle();
        Container container = entityHuman.activeContainer;
        if (rawSlot < 0 || rawSlot >= container.c.size()) {
            return;
        }
        Slot slot = (Slot) container.c.get(rawSlot);
        for (int repeat = 0; repeat < 64 * 9; repeat++) { // not more than 64*9
            if (slot == null || !slot.a(entityHuman)) {
                return;
            }
            if (shiftStepHitsLockedSlot(view, entityHuman, rawSlot)) {
                return;
            }
            ItemStack itemStackMoved = container.b(entityHuman, rawSlot);
            if (itemStackMoved == null) {
                return;
            }
            ItemStack itemStackLeft = slot.getItem();
            if (itemStackLeft == null || itemStackLeft.id != itemStackMoved.id) {
                return;
            }
        }
    }


    @EventHandler(priority = EventPriority.HIGH)
    public void onClick(InventoryClickEvent event) {
        boolean cancelEvent = event instanceof InventoryCreativeEvent
                || !isEditAllowed(event)
                || HotbarInventory.isLockedSlot(event.getView(), event.getRawSlot())
                || worlds.getWorldSelectorItemStack().isSimilar(event.getCurrentItem())
                || event.getHotbarButton() == worlds.getWorldSelectorSlot();
        if (!cancelEvent && event.getAction() == InventoryAction.MOVE_TO_OTHER_INVENTORY) {
            if (event.getSlotType() == InventoryType.SlotType.RESULT) {
                cancelEvent = true;
                shiftClickResult(event.getView(), (Player) event.getWhoClicked(), event.getRawSlot());
            } else {
                cancelEvent = shiftStepHitsLockedSlot(event.getView(),
                                                      ((CraftPlayer) event.getWhoClicked()).getHandle(),
                                                      event.getRawSlot());
            }
        }
        event.setCancelled(cancelEvent);
        int slot = event.getRawSlot();
        if (!worlds.isWorldSelectorMenuInventory(event.getInventory())
                || worlds.isSwitching()
                || slot < 0 || slot >= worlds.getWorldCount()
                || !(event.getWhoClicked() instanceof Player)) {
            return;
        }
        Player playerSelecting = (Player) event.getWhoClicked();
        playerSelecting.closeInventory();
        worlds.selectWorld(worlds.getWorldEntry(slot), playerSelecting);
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onInventoryDrag(InventoryDragEvent event) {
        boolean usesLockedSlot = event.getRawSlots().stream().anyMatch(rawSlot ->
                HotbarInventory.isLockedSlot(event.getView(), rawSlot));
        event.setCancelled(!isEditAllowed(event) || usesLockedSlot);
    }

    // this one should stay blocked
    @EventHandler(priority = EventPriority.HIGH)
    public void onCreativeInventory(InventoryCreativeEvent event) {
        event.setCancelled(true);
    }
}
