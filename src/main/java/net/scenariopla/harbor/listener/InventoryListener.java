package net.scenariopla.harbor.listener;

import net.scenariopla.harbor.world.WorldManager;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCreativeEvent;

public final class InventoryListener implements Listener {
    private final WorldManager worlds;

    public InventoryListener(WorldManager worlds) {
        this.worlds = worlds;
    }


    @EventHandler(priority = EventPriority.HIGH)
    public void onClick(InventoryClickEvent event) {
        event.setCancelled(true);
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
    public void onCreativeInventory(InventoryCreativeEvent event) {
        event.setCancelled(true);
    }
}
