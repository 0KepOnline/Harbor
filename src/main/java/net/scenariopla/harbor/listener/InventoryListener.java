package net.scenariopla.harbor.listener;

import net.scenariopla.harbor.world.WorldManager;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCreativeEvent;
import org.bukkit.plugin.java.JavaPlugin;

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
