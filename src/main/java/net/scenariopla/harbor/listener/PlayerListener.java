package net.scenariopla.harbor.listener;

import net.scenariopla.harbor.HarborReference;
import net.scenariopla.harbor.world.WorldManager;

import net.minecraft.server.v1_5_R3.EntityItem;
import net.minecraft.server.v1_5_R3.PlayerAbilities;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.craftbukkit.v1_5_R3.entity.CraftItem;
import org.bukkit.craftbukkit.v1_5_R3.entity.CraftPlayer;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Hanging;
import org.bukkit.entity.ItemFrame;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.hanging.HangingBreakByEntityEvent;
import org.bukkit.event.player.*;
import org.bukkit.event.block.Action;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

public final class PlayerListener implements Listener {
    private static final Set<Material> INTERACTIVE_BLOCKS = EnumSet.of(
            Material.CHEST, Material.TRAPPED_CHEST, Material.ENDER_CHEST,
            Material.FURNACE, Material.BURNING_FURNACE,
            Material.DISPENSER, Material.DROPPER,
            Material.HOPPER,
            Material.WORKBENCH, Material.ENCHANTMENT_TABLE, Material.ANVIL,
            Material.BREWING_STAND, Material.BEACON, Material.NOTE_BLOCK,
            Material.LEVER, Material.STONE_BUTTON, Material.WOOD_BUTTON,
            Material.WOODEN_DOOR, Material.TRAP_DOOR, Material.FENCE_GATE,
            Material.BED_BLOCK, Material.CAKE_BLOCK, Material.DIODE,
            Material.COMMAND
    );


    private final JavaPlugin plugin;
    private final WorldManager worlds;
    private final HarborReference strings;

    private final Map<String, Long> lastPortalUse = new HashMap<>();
    private final int selectorItemSlot;

    public PlayerListener(JavaPlugin plugin, WorldManager worlds, HarborReference strings) {
        this.plugin = plugin;
        this.worlds = worlds;
        this.strings = strings;
        selectorItemSlot = strings.getInt("menu.selector-slot");
    }


    private static void enforceCreative(Player player) {
        if (player.getGameMode() != GameMode.CREATIVE) {
            player.setGameMode(GameMode.CREATIVE);
        }
        player.setAllowFlight(true);
        ((CraftPlayer) player).getHandle().abilities.canInstantlyBuild = false; // SERVER-SIDE ONLY !!!
    }

    private static boolean isBlockInteractive(Block block) {
        return INTERACTIVE_BLOCKS.contains(block.getType());
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        enforceCreative(player);
        worlds.pollinateEC(player);
        PlayerInventory playerInventory = player.getInventory();
        playerInventory.clear();
        playerInventory.setItem(selectorItemSlot, worlds.getWorldSelectorItemStack());
        playerInventory.setHeldItemSlot(selectorItemSlot);
        player.teleport(worlds.getSpawnPoint());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        lastPortalUse.remove(event.getPlayer().getName());
    }

    @EventHandler
    public void onChangedWorld(PlayerChangedWorldEvent event) {
        Player player = event.getPlayer();
        enforceCreative(player);
        player.setExp(0);
        player.setLevel(0);
    }

    @EventHandler
    public void onRespawn(PlayerRespawnEvent event) {
        event.setRespawnLocation(worlds.getSpawnPoint());
        Player player = event.getPlayer();
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (player.isOnline()) {
                enforceCreative(player);
            }
        });
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onInteract(PlayerInteractEvent event) {
        Player player = event.getPlayer();
        Action action = event.getAction();
        ItemStack itemStack = event.getItem();
        if (itemStack == null || itemStack.getType() != worlds.getWorldSelectorItemStack().getType()) {
            return;
        }
        if (action == Action.RIGHT_CLICK_AIR || action == Action.RIGHT_CLICK_BLOCK
                && (player.isSneaking() || !isBlockInteractive(event.getClickedBlock()))) {
            event.setCancelled(true);
            player.openInventory(worlds.getSelectorMenuInventory());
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
    public void onDrop(PlayerDropItemEvent event) {
        Player player = event.getPlayer();
        PlayerInventory playerInventory = player.getInventory();
        int slot = playerInventory.getHeldItemSlot();
        ItemStack itemStack = event.getItemDrop().getItemStack().clone();
        ItemStack itemStackHeld = playerInventory.getItem(slot);
        if (itemStackHeld != null && itemStackHeld.getType() != Material.AIR) {
            itemStack.setAmount(itemStackHeld.getAmount() + itemStack.getAmount());
        }
        playerInventory.setItem(slot, itemStack);
        ((EntityItem) ((CraftItem) event.getItemDrop()).getHandle()).getItemStack().count = 0;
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

    @EventHandler(priority = EventPriority.HIGH)
    public void onPortal(PlayerPortalEvent event) {
        String name = event.getPlayer().getName();
        long nowMS = System.currentTimeMillis();
        Long lastUseMS = lastPortalUse.get(name);
        if (lastUseMS != null && nowMS - lastUseMS < HarborReference.PORTAL_COOLDOWN_MILLISECONDS) {
            event.setCancelled(true);
            return;
        }
        lastPortalUse.put(name, nowMS);
        Location from = event.getFrom();
        boolean inOverworld = from.getWorld().getEnvironment() == World.Environment.NORMAL;
        switch (event.getCause()) {
            case NETHER_PORTAL:
                World destination = inOverworld
                        ? worlds.getNether()
                        : worlds.getOverworld();
                if (destination == null) {
                    event.setCancelled(true);
                    return;
                }
                double scale = inOverworld ? 1.0 / 8.0 : 8.0;
                Location scaled = new Location(destination,
                        from.getX() * scale, from.getY(), from.getZ() * scale,
                        from.getYaw(), from.getPitch());
                TravelAgent portalTravelAgent = event.getPortalTravelAgent();
                portalTravelAgent.setCanCreatePortal(false);
                if (portalTravelAgent.findOrCreate(scaled) != scaled) {
                    event.setTo(scaled);
                    event.useTravelAgent(true);
                } else {
                    event.setTo(worlds.getSpawnPoint());
                    event.useTravelAgent(false);
                }
                return;
            case END_PORTAL:
                Location target = inOverworld
                        ? worlds.getEndTeleportLocation()
                        : worlds.getSpawnPoint();
                event.setCancelled(true);
                if (target == null) {
                    return;
                }
                final Player playerInPortal = event.getPlayer();
                Bukkit.getScheduler().runTask(plugin, () -> {
                    if (playerInPortal.isOnline()) {
                        target.getWorld().setKeepSpawnInMemory(true);
                        playerInPortal.teleport(target);
                    }
                });
                return;
            default:
                event.setCancelled(true);
        }
    }

    @EventHandler
    public void onCommand(PlayerCommandPreprocessEvent event) {
        if (!event.getPlayer().isOp()) {
            event.setCancelled(true);
        }
    }
}
