package net.scenariopla.harbor.listener;

import net.scenariopla.harbor.world.WorldManager;

import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Hanging;
import org.bukkit.entity.ItemFrame;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityPortalEvent;
import org.bukkit.event.entity.FoodLevelChangeEvent;
import org.bukkit.event.hanging.HangingBreakByEntityEvent;
import org.bukkit.event.hanging.HangingPlaceEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.*;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.java.JavaPlugin;
import com.google.common.collect.ImmutableList;

import java.util.List;

public final class WorldProtectionListener implements Listener {
    private static final List<Class<? extends Event>> BLOCKED_EVENTS = ImmutableList.of(
            BlockBreakEvent.class,
            BlockPlaceEvent.class,
            PlayerBucketFillEvent.class,
            PlayerBucketEmptyEvent.class,
            HangingPlaceEvent.class,
            FoodLevelChangeEvent.class,
            //PlayerPickupItemEvent.class,
            PlayerEditBookEvent.class,
            InventoryDragEvent.class,
            EntityPortalEvent.class
    );
    private static final BlockFace[] RESEND_FACES = {
            BlockFace.SELF,
                             BlockFace.UP,
            BlockFace.NORTH, BlockFace.SOUTH, BlockFace.EAST, BlockFace.WEST,
                             BlockFace.DOWN
    };

    private final JavaPlugin plugin;
    private final WorldManager worlds;

    public WorldProtectionListener(JavaPlugin plugin, WorldManager worlds) {
        this.plugin = plugin;
        this.worlds = worlds;
    }

    public void register() {
        PluginManager manager = Bukkit.getPluginManager();
        manager.registerEvents(this, plugin);
        for (Class<? extends Event> eventClass : BLOCKED_EVENTS) {
            manager.registerEvent(eventClass, this, EventPriority.HIGH,
                    (listener, event) -> ((Cancellable) event).setCancelled(true), plugin);
        }
    }



    @EventHandler(priority = EventPriority.HIGH)
    public void onInteractEntity(PlayerInteractEntityEvent event) {
        // players can't rotate items, and also can't put their world selector there
        if (event.getRightClicked() instanceof ItemFrame) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onHangingBreak(HangingBreakByEntityEvent event) {
        if (event.getRemover() instanceof Player) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onDamage(EntityDamageEvent event) {
        Entity entity = event.getEntity();
        if (entity instanceof Player
                || (entity instanceof Hanging
                && event instanceof EntityDamageByEntityEvent
                && ((EntityDamageByEntityEvent) event).getDamager() instanceof Player)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onBreakRestore(BlockBreakEvent event) {
        if (!event.isCancelled()) {
            return;
        }
        Player player = event.getPlayer();
        Block block = event.getBlock();
        World worldPlayer = player.getWorld();
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (!player.isOnline() || !worlds.isWorldActive(worldPlayer) || worldPlayer != block.getWorld()) {
                return;
            }
            for (BlockFace face : RESEND_FACES) {
                Block neighbour = block.getRelative(face);
                player.sendBlockChange(neighbour.getLocation(), neighbour.getTypeId(), neighbour.getData());
            }
        });
    }
}
