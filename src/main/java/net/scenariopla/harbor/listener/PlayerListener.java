package net.scenariopla.harbor.listener;

import net.scenariopla.harbor.HarborReference;
import net.scenariopla.harbor.command.NoOpCommand;
import net.scenariopla.harbor.command.PermissionedHelpCommand;
import net.scenariopla.harbor.command.SelectorCommand;
import net.scenariopla.harbor.inventory.HotbarInventory;
import net.scenariopla.harbor.world.WorldManager;

import net.minecraft.server.v1_5_R3.*;
import org.bukkit.*;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.command.Command;
import org.bukkit.command.SimpleCommandMap;
import org.bukkit.command.defaults.*;
import org.bukkit.craftbukkit.v1_5_R3.CraftServer;
import org.bukkit.craftbukkit.v1_5_R3.entity.CraftItem;
import org.bukkit.craftbukkit.v1_5_R3.entity.CraftPlayer;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.entity.FoodLevelChangeEvent;
import org.bukkit.event.player.*;
import org.bukkit.event.block.Action;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.plugin.java.JavaPlugin;
import com.google.common.collect.ImmutableList;

import java.util.*;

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
    private static final List<Class<? extends Command>> WHITELISTED_COMMANDS = ImmutableList.of(
            PermissionedHelpCommand.class,
            SelectorCommand.class,
            //vanilla
            MeCommand.class,
            SeedCommand.class,
            TellCommand.class,
            TimeCommand.class,
            WeatherCommand.class
    );
    private static final String PERMISSION_NOT_WHITELISTED = "harbor.not-whitelisted";


    private final JavaPlugin plugin;
    private final WorldManager worlds;

    private final Map<String, Long> lastPortalUse = new HashMap<>();

    public PlayerListener(JavaPlugin plugin, WorldManager worlds) {
        this.plugin = plugin;
        this.worlds = worlds;
    }

    public void register() {
        Bukkit.getPluginManager().registerEvents(this, plugin);
    }



    private void enforceCreative(Player player) {
        if (player.getGameMode() != GameMode.CREATIVE) {
            player.setGameMode(GameMode.CREATIVE);
        }
        player.setAllowFlight(true);
        // SERVER-SIDE ONLY !!!
        ((CraftPlayer) player).getHandle().abilities.canInstantlyBuild = worlds.isWorldProtectionDisabled(player);
    }

    @SuppressWarnings("unchecked")
    private void clearInventory(Player player) {
        // lock 9+ slots, as they can't be cleared
        EntityPlayer entityPlayer = ((CraftPlayer) player).getHandle();
        if (!(entityPlayer.inventory instanceof HotbarInventory)) {
            entityPlayer.inventory = new HotbarInventory(entityPlayer);
            ((CraftPlayer) player).setHandle(entityPlayer);
        }
        entityPlayer.inventory.items = new net.minecraft.server.v1_5_R3.ItemStack[9];

        ContainerPlayer containerPlayer = new ContainerPlayer(entityPlayer.inventory,
                                                              !entityPlayer.world.isStatic,
                                                              entityPlayer) {
            @Override
            public void addSlotListener(ICrafting listener) {
                if (!listeners.contains(listener)) {
                    super.addSlotListener(listener);
                }
            }
        };
        IInventory placeholderInventory = new InventoryEnderChest();
        for (int slot = 9; slot < 36; slot++) {
            Slot slotLocked = new Slot(placeholderInventory, slot - 9, 0, 0) {
                @Override
                public boolean isAllowed(net.minecraft.server.v1_5_R3.ItemStack itemStack) {
                    return false;
                }
            };
            slotLocked.g = slot; // slot number
            containerPlayer.c.set(slot, slotLocked);
        }
        entityPlayer.defaultContainer = containerPlayer;
        entityPlayer.activeContainer = containerPlayer;
        containerPlayer.addSlotListener(entityPlayer);

        PlayerInventory playerInventory = player.getInventory();
        playerInventory.clear();
        playerInventory.setArmorContents(new ItemStack[4]);
        playerInventory.setItem(worlds.getWorldSelectorSlot(), worlds.getWorldSelectorItemStack());
        playerInventory.setHeldItemSlot(worlds.getWorldSelectorSlot());
    }

    private static boolean isBlockInteractive(Block block) {
        return INTERACTIVE_BLOCKS.contains(block.getType());
    }

    private static boolean isCommandWhitelisted(Command command) {
        if (command instanceof NoOpCommand) {
            command = ((NoOpCommand) command).getDelegate();
        }
        return command != null && WHITELISTED_COMMANDS.contains(command.getClass());
    }

    public static Set<String> getWhitelistedCommands(SimpleCommandMap commandMap) {
        List<Command> commands = new ArrayList<>(commandMap.getCommands());
        commands.addAll(commandMap.getFallbackCommands());
        Set<String> commandsWhitelisted = new HashSet<>();
        for (Command command : commands) {
            if (isCommandWhitelisted(command) && command.getPermission() != null) {
                Collections.addAll(commandsWhitelisted, command.getPermission().split(";"));
            }
        }
        return commandsWhitelisted;
    }

    public static void filterTabCompletion(SimpleCommandMap commandMap) {
        Set<Command> commands = new HashSet<>(commandMap.getCommands());
        commands.addAll(commandMap.getFallbackCommands());
        for (Command command : commands) {
            if (!isCommandWhitelisted(command)) {
                command.setPermission(PERMISSION_NOT_WHITELISTED);
            }
        }
    }


    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        enforceCreative(player);
        worlds.pollinateEC(player);
        clearInventory(player);
        player.teleport(worlds.getSpawnPoint());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        lastPortalUse.remove(player.getName());
        worlds.setWorldProtection(player, true);
    }

    @EventHandler
    public void onChangedWorld(PlayerChangedWorldEvent event) {
        Player player = event.getPlayer();
        enforceCreative(player);
        clearInventory(player);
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
                clearInventory(player);
            }
        });
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onInteract(PlayerInteractEvent event) {
        Player player = event.getPlayer();
        Action action = event.getAction();
        ItemStack itemStack = event.getItem();
        if (itemStack == null || action != Action.RIGHT_CLICK_AIR && action != Action.RIGHT_CLICK_BLOCK) {
            return;
        }
        if (Item.byId[itemStack.getType().getId()] instanceof ItemArmor) {
            event.setUseItemInHand(Event.Result.DENY);
            EntityPlayer entityPlayer = ((CraftPlayer) player).getHandle();
            entityPlayer.updateInventory(entityPlayer.activeContainer);
        }
        if (itemStack.getType() == worlds.getWorldSelectorItemStack().getType()
                && player.getInventory().getHeldItemSlot() == worlds.getWorldSelectorSlot()
                && (action == Action.RIGHT_CLICK_AIR
                    || player.isSneaking()
                    || !isBlockInteractive(event.getClickedBlock()))) {
            event.setCancelled(true);
            player.openInventory(worlds.getSelectorMenuInventory());
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onDrop(PlayerDropItemEvent event) {
        Player player = event.getPlayer();
        PlayerInventory playerInventory = player.getInventory();
        int slot = playerInventory.getHeldItemSlot();
        ItemStack itemStackHeld = playerInventory.getItem(slot);
        ItemStack itemStack = event.getItemDrop().getItemStack().clone();
        if (slot == worlds.getWorldSelectorSlot()
                && itemStack != null && itemStack.isSimilar(worlds.getWorldSelectorItemStack())) {
            if (itemStackHeld != null && itemStackHeld.getType() != Material.AIR) {
                itemStack.setAmount(itemStackHeld.getAmount() + itemStack.getAmount());
            }
            playerInventory.setItem(slot, itemStack);
            ((EntityItem) ((CraftItem) event.getItemDrop()).getHandle()).getItemStack().count = 0;
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onFoodLevelChange(FoodLevelChangeEvent event) {
        event.setCancelled(true);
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
        Player player = event.getPlayer();
        if (player.isOp()) {
            return; // allow op to use any
        }
        String commandName = event.getMessage().split(" ")[0].substring(1);
        Command command = ((CraftServer) plugin.getServer()).getCommandMap().getCommand(commandName);
        if (!isCommandWhitelisted(command)) {
            event.setCancelled(true);
        }
    }
}
