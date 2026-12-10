package net.scenariopla.harbor.world;

import net.scenariopla.harbor.HarborReference;
import net.scenariopla.harbor.inventory.CustomInventoryFactory;
import net.scenariopla.harbor.task.Babysitter;
import net.scenariopla.harbor.util.AnvilUtils;
import net.scenariopla.harbor.util.WorldsListReader;

import net.minecraft.server.v1_5_R3.*;
import org.bukkit.Bukkit;
import org.bukkit.Difficulty;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.WorldCreator;
import org.bukkit.craftbukkit.v1_5_R3.CraftServer;
import org.bukkit.craftbukkit.v1_5_R3.CraftWorld;
import org.bukkit.craftbukkit.v1_5_R3.entity.CraftPlayer;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.craftbukkit.v1_5_R3.inventory.CraftInventory;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.java.JavaPlugin;
import org.json.simple.parser.JSONParser;
import org.json.simple.parser.ParseException;

import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.*;

public final class WorldManager {
    public final static int SELECTOR_SLOT_DEFAULT = 4;


    private final JavaPlugin plugin;
    private final HarborReference strings;
    private final MinecraftServer minecraftServer;

    private World holderPlace; // placeholder world ("world")
    private final List<WorldEntry> worldEntries = new ArrayList<>();
    private WorldEntry currentEntry;
    private World overworld;
    private World nether;
    private World end;
    private final Set<String> protectionDisabledPlayers = new HashSet<>();

    private Inventory selectorMenuInventory;
    private ItemStack worldSelectorItemStack;
    private int worldSelectorSlot;

    private int namesakeCounter;
    private volatile boolean switching;

    public WorldManager(JavaPlugin plugin, HarborReference strings) {
        this.plugin = plugin;
        this.strings = strings;
        minecraftServer = ((CraftServer) Bukkit.getServer()).getServer();
        worldSelectorSlot = strings.getInt("menu.selector-slot");
        if (worldSelectorSlot < 0 || worldSelectorSlot > 8) {
            worldSelectorSlot = SELECTOR_SLOT_DEFAULT;
        }
    }

    public void init() throws IOException {
        holderPlace = Bukkit.getWorlds().get(0);

        cleanup();
        loadWorlds();
        selectLastWorld();

        String worldName = getNewTemporaryWorldName();
        try {
            AnvilUtils.copyWorld(currentEntry.getDir(), worldName, strings);
        } catch (IOException exception) {
            AnvilUtils.deleteWorldCopies(worldName);
            throw exception;
        }
        createWorlds(worldName);
        compileWorldSelectorMenu();
        new Babysitter(plugin, this).start();
    }



    private void loadWorlds() throws IOException {
        File worldsDir = new File(plugin.getDataFolder(), AnvilUtils.WORLDS_DIRECTORY);
        if (!worldsDir.exists()) {
            Files.createDirectory(worldsDir.toPath());
        }
        File worldsFile = new File(plugin.getDataFolder(), strings.get("worlds-list"));
        if (!worldsFile.isFile()) {
            throw new IOException(strings.format("messages.error",
                                                 "details",
                                                 "Unable to locate " + worldsFile.getPath()));
        }

        WorldsListReader worldsListReader = new WorldsListReader();
        try (Reader fileReader = new InputStreamReader(Files.newInputStream(worldsFile.toPath()),
                StandardCharsets.UTF_8)) {
            new JSONParser().parse(fileReader, worldsListReader);
        } catch (ParseException exception) {
            throw new IOException(strings.format("messages.error",
                                                 "details",
                                                 "Invalid JSON in " + worldsFile.getPath() + ": " + exception));
        } catch (IOException exception) {
            throw new IOException(strings.format("messages.error",
                                                 "details",
                                                 worldsFile.getPath() + ": " + exception.getMessage()));
        }

        for (Map.Entry<String, String> entry : worldsListReader.getResult().entrySet()) {
            if (worldEntries.size() >= HarborReference.MAX_WORLDS_COUNT) {
                break;
            }
            String dirName = entry.getKey();
            File worldDir = new File(worldsDir, dirName).getCanonicalFile();
            if (!worldDir.toPath().startsWith(worldsDir.getCanonicalFile().toPath())) {
                throw new IOException(strings.format("messages.error",
                                                     "details",
                                                     "Wrong world dir path: " + dirName));
            }
            worldEntries.add(new WorldEntry(worldDir, entry.getValue(), strings));
        }
        if (worldEntries.isEmpty()) {
            throw new IOException(strings.format("messages.error",
                                                 "details",
                                                 "Worlds list is empty: " + worldsFile.getPath()));
        }
    }

    private void cleanup() {
        File[] worldDirs = Bukkit.getWorldContainer().listFiles();
        if (worldDirs == null) {
            return;
        }
        for (File folder : worldDirs) {
            if (folder.getName().startsWith(HarborReference.TEMPORARY_WORLD_PREFIX)) {
                AnvilUtils.deleteRecursively(folder);
            }
        }
    }

    private String getNewTemporaryWorldName() {
        return HarborReference.TEMPORARY_WORLD_PREFIX + namesakeCounter++;
    }

    private void selectLastWorld() {
        String lastWorldDir = strings.get(HarborReference.LAST_WORLD_KEY, "");
        currentEntry = worldEntries.get(0);
        if (!lastWorldDir.isEmpty()) {
            for (WorldEntry entry : worldEntries) {
                if (entry.getDir().getName().equals(lastWorldDir)) {
                    currentEntry = entry;
                    break;
                }
            }
        }
    }

    private List<World> activeWorlds() {
        List<World> worlds = new ArrayList<>();
        for (World world : Arrays.asList(overworld, nether, end)) {
            if (world != null) {
                worlds.add(world);
            }
        }
        return worlds;
    }

    private void compileWorldSelectorMenu() {
        int worldsCount = worldEntries.size();
        InventoryType inventoryType;
        int inventorySize;
        // most servers just use CHEST and don't care nowadays, even for <=5 options menus, why lol
        if (worldsCount <= CustomInventoryFactory.SLOTS_HOPPER) {
            inventoryType = InventoryType.HOPPER;
            inventorySize = inventoryType.getDefaultSize();
        } else if (worldsCount <= CustomInventoryFactory.SLOTS_DISPENSER) {
            inventoryType = InventoryType.DISPENSER;
            inventorySize = inventoryType.getDefaultSize();
        } else {
            inventoryType = InventoryType.CHEST;
            inventorySize = worldsCount <= 27
                    ? CustomInventoryFactory.SLOTS_CHEST
                    : CustomInventoryFactory.SLOTS_CHEST_DOUBLE;
        }

        selectorMenuInventory = CustomInventoryFactory.create(inventoryType,
                                                             inventorySize,
                                                             strings.get("menu.title"));

        for (int slot = 0; slot < worldsCount; slot++) {
            selectorMenuInventory.setItem(slot, worldEntries.get(slot).getSelectorItemStack());
        }
        Material worldSelectorMaterial = Material.getMaterial(strings.getInt("menu.selector-material"));
        if (worldSelectorMaterial == null) {
            worldSelectorMaterial = Material.NETHER_STAR;
        }
        worldSelectorItemStack = new ItemStack(worldSelectorMaterial);
        ItemMeta worldSelectorItemMeta = worldSelectorItemStack.getItemMeta();
        if (worldSelectorItemMeta != null) {
            worldSelectorItemMeta.setDisplayName(strings.get("menu.selector-name"));
            worldSelectorItemStack.setItemMeta(worldSelectorItemMeta);
        }
    }

    private void takeOver() {
        WorldServer worldServerOverworld = ((CraftWorld) overworld).getHandle();
        String name = overworld.getName();
        if (!Bukkit.unloadWorld(overworld, false)) {
            throw new IllegalStateException("Unable to detach " + name);
        }
        minecraftServer.worlds.add(worldServerOverworld);
        worldServerOverworld.worldData.setName(holderPlace.getName());
        ((CraftServer) Bukkit.getServer()).addWorld(overworld);
        worldServerOverworld.worldData.setName(name);
    }

    private void createWorlds(String worldName) {
        File container = Bukkit.getWorldContainer();
        overworld = createWorld(worldName, World.Environment.NORMAL);
        takeOver(); // takes the first (main) world's place

        String netherName = worldName + AnvilUtils.NETHER_WORLD_SUFFIX;
        nether = new File(container, netherName).isDirectory()
                ? createWorld(netherName, World.Environment.NETHER)
                : null;

        String endName = worldName + AnvilUtils.END_WORLD_SUFFIX;
        end = new File(container, endName).isDirectory()
                ? createWorld(endName, World.Environment.THE_END)
                : null;
        Location endPlatformCoords = getEndTeleportLocation();
        if (endPlatformCoords != null) {
            end.setSpawnLocation(endPlatformCoords.getBlockX(),
                                 endPlatformCoords.getBlockY(),
                                 endPlatformCoords.getBlockZ());
        }
    }

    private World createWorld(String worldName, World.Environment environment) {
        World world = new WorldCreator(worldName).environment(environment).generator(new Void()).createWorld();
        if (world == null) {
            throw new IllegalStateException(worldName);
        }
        Difficulty difficulty = Difficulty.getByValue(minecraftServer.getDifficulty());
        if (difficulty != null) {
            world.setDifficulty(difficulty);
            world.setSpawnFlags(difficulty != Difficulty.PEACEFUL, minecraftServer.getSpawnAnimals());
        }
        return world;
    }

    public Location getSpawnPoint() {
        double[] coords = currentEntry.getCoords();
        float[] rotation = currentEntry.getRotation();
        return new Location(overworld, coords[0], coords[1], coords[2], rotation[0], rotation[1]);
    }

    private void teleportPlayer(Player player) {
        player.leaveVehicle();
        player.eject(); // shouldn't happen
        player.closeInventory();
        pollinateEC(player);
        player.teleport(getSpawnPoint());
    }

    private void enterWorld(WorldEntry entry, String worldName) {
        List<World> previousWorlds = activeWorlds();
        try {
            createWorlds(worldName);
            currentEntry = entry;
            protectionDisabledPlayers.clear();

            strings.set(HarborReference.LAST_WORLD_KEY, entry.getDir().getName());
            try {
                strings.save(new File(plugin.getDataFolder(), HarborReference.CONFIG_FILE));
            } catch (IOException exception) {
                plugin.getLogger().warning(strings.format("messages.warning",
                                                          "details",
                                                          "Unable to save "
                                                                  + HarborReference.CONFIG_FILE + ": " + exception));
            }

            for (Player player : Bukkit.getOnlinePlayers()) {
                final String playerName = player.getName();
                EntityPlayer entityPlayer = ((CraftPlayer) player).getHandle();
                if (entityPlayer.dead) {
                    // you normally can't die in Harbor; this exists just to be sure (mostly to prevent a world
                    // from being loaded forever if the player in it has their nbt modified to have Health = 0)
                    Packet205ClientCommand respawnPacket = new Packet205ClientCommand();
                    respawnPacket.a = 1; // respawn
                    entityPlayer.playerConnection.a(respawnPacket);
                    Bukkit.getScheduler().scheduleSyncDelayedTask(plugin, () -> {
                        Player playerRespawned = Bukkit.getPlayerExact(playerName);
                        if (playerRespawned == null) {
                            return;
                        }
                        teleportPlayer(playerRespawned);
                    }, 1L);
                    continue;
                }
                teleportPlayer(player);
            }
            // delay unloading until everyone is teleported
            Bukkit.getScheduler().runTaskLater(plugin, () -> {
                for (World previousWorld : previousWorlds) {
                    if (Bukkit.unloadWorld(previousWorld, false)) {
                        final File previousWorldDir = previousWorld.getWorldFolder();
                        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
                            try {
                                FileIOThread.a.a(); // wait until done
                            } catch (Exception ignored) {
                            }
                            Bukkit.getScheduler().runTask(plugin, () -> {
                                RegionFileCache.a(); // close
                                AnvilUtils.deleteRecursively(previousWorldDir);
                            });
                        });
                    } else {
                        plugin.getLogger().warning(strings.format("messages.warning",
                                                   "details",
                                                   "Unable to unload " + previousWorld.getName()));
                    }
                }
            }, HarborReference.UNLOAD_TIMER_TICKS);
        } finally {
            switching = false;
        }
    }

    public void selectWorld(final WorldEntry entry, Player playerSelecting) {
        selectWorld(entry, playerSelecting.getName());
    }

    public void selectWorld(final WorldEntry entry, String sourceSelecting) {
        if (entry == currentEntry || switching) {
            return;
        }
        switching = true;
        Bukkit.broadcastMessage(strings.format("messages.world-selection",
                                               "source", sourceSelecting,
                                               "world", entry.getTitle()));
        final String temporaryWorldName = getNewTemporaryWorldName();
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            try {
                AnvilUtils.copyWorld(entry.getDir(), temporaryWorldName, strings);
                Bukkit.getScheduler().runTask(plugin, () -> enterWorld(entry, temporaryWorldName));
            } catch (IOException exception) {
                plugin.getLogger().severe(strings.format("messages.operation-failed",
                                                         "details",
                                                         "Making a temporary world copy to "
                                                                 + entry.getDir().getPath() + ": " + exception));
                AnvilUtils.deleteWorldCopies(temporaryWorldName);
                switching = false;
            }
        });
    }

    public void shutdown() {
        if (overworld != null && Bukkit.getWorlds().get(0) == overworld) {
            CraftServer server = (CraftServer) Bukkit.getServer();
            server.addWorld(holderPlace);
            server.addWorld(overworld);
        }
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (isWorldTemporary(player.getWorld())) {
                player.kickPlayer(strings.get("messages.server-closed"));
            }
        }
        List<File> cleanupQueue = new ArrayList<>();
        for (World world : new ArrayList<>(Bukkit.getWorlds())) {
            if (!isWorldTemporary(world)) {
                continue;
            }
            if (Bukkit.unloadWorld(world, false)) {
                cleanupQueue.add(world.getWorldFolder());
            } else {
                plugin.getLogger().warning(strings.format("messages.warning",
                                           "details",
                                           "Unable to unload " + world.getName()));
            }
        }
        try {
            FileIOThread.a.a(); // wait until done
        } catch (Exception ignored) {
        }
        RegionFileCache.a(); // close
        for (File dir : cleanupQueue) {
            AnvilUtils.deleteRecursively(dir);
        }
    }

    public void pollinateEC(Player player) {
        Inventory ecPlayer = player.getEnderChest();
        Inventory ecWorld = currentEntry.getEC();
        for (int slot = 0; slot < ecWorld.getSize(); slot++) {
            ItemStack itemStack = ecWorld.getItem(slot);
            ecPlayer.setItem(slot, itemStack == null ? null : itemStack.clone());
        }
    }

    public Inventory getSelectorMenuInventory() {
        return selectorMenuInventory;
    }

    public boolean isWorldSelectorMenuInventory(Inventory inventory) {
        if (inventory == selectorMenuInventory) {
            return true;
        }
        return inventory instanceof CraftInventory && selectorMenuInventory instanceof CraftInventory
                && ((CraftInventory) inventory).getInventory() == ((CraftInventory) selectorMenuInventory).getInventory();
    }

    public boolean isWorldActive(World world) {
        return world != null && (world == overworld || world == nether || world == end);
    }

    private static boolean isWorldTemporary(World world) {
        return world.getName().startsWith(HarborReference.TEMPORARY_WORLD_PREFIX);
    }

    public ItemStack getWorldSelectorItemStack() {
        return worldSelectorItemStack;
    }

    public int getWorldSelectorSlot() {
        return worldSelectorSlot;
    }

    public int getWorldCount() {
        return worldEntries.size();
    }

    public boolean isSwitching() {
        return switching;
    }

    public WorldEntry getWorldEntry(int index) {
        return worldEntries.get(index);
    }

    public World getOverworld() {
        return overworld;
    }

    public World getNether() {
        return nether;
    }

    public World getEnd() {
        return end;
    }

    public Location getEndTeleportLocation() {
        if (end == null) {
            return null;
        }
        // vanilla end platform
        return minecraftServer.getPlayerList().calculateTarget(getSpawnPoint(), ((CraftWorld) end).getHandle());
    }

    public boolean isWorldProtectionDisabled(Player player) {
        return player != null && protectionDisabledPlayers.contains(player.getName());
    }

    public void setWorldProtection(Player player, boolean worldProtection) {
        if (!worldProtection) {
            protectionDisabledPlayers.add(player.getName());
        } else {
            protectionDisabledPlayers.remove(player.getName());
        }
        ((CraftPlayer) player).getHandle().abilities.canInstantlyBuild = !worldProtection;
    }
}
