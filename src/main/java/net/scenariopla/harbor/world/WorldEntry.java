package net.scenariopla.harbor.world;

import net.minecraft.server.v1_5_R3.*;
import net.scenariopla.harbor.HarborReference;

import net.scenariopla.harbor.util.AnvilUtils;
import org.bukkit.craftbukkit.v1_5_R3.inventory.CraftInventory;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.regex.Matcher;

public final class WorldEntry {
    private final File dir;
    private final String title;
    private final ItemStack selectorItemStack;
    private final double[] coords;
    private final float[] rotation;
    private final InventoryEnderChest ec;
    private final long worldSeed;

    public WorldEntry(File dir, String selectorIdDamagePair, HarborReference strings) throws IOException {
        this.dir = dir;
        File levelFile = new File(dir, AnvilUtils.LEVEL_FILE);
        if (!dir.isDirectory()) {
            throw new IOException(strings.format("messages.error",
                                                 "details",
                                                 "World directory not found: " + dir.getPath()));
        }
        if (!levelFile.isFile()) {
            throw new IOException(strings.format("messages.error",
                                                 "details",
                                                 "World dir is missing level.dat: " + dir.getPath()));
        }
        NBTTagCompound nbtTagCompound;
        try (InputStream inputStream = Files.newInputStream(levelFile.toPath())) {
            // decompresses & extracts world root tag
            nbtTagCompound = NBTCompressedStreamTools.a(inputStream).getCompound("Data");
        }
        title = nbtTagCompound.getString("LevelName");

        ///
        ///  TODO:
        ///  This only works for singleplayer worlds, yet it's enough for my needs.
        ///  If you want to actually use this plugin for anything aside demonstrating singleplayer worlds to a few people,
        ///  consider rewriting this. I didn't add any multiplayer world support for purpose.s
        ///
        NBTTagCompound player = nbtTagCompound.getCompound("Player"); // singleplayer
        NBTTagList position = player.getList("Pos");
        NBTTagList rotationList = player.getList("Rotation");
        if (player.getInt("Dimension") == 0
                && position != null && position.size() == 3
                && rotationList != null && rotationList.size() == 2) {
            coords = new double[] {
                    ((NBTTagDouble) position.get(0)).data,
                    ((NBTTagDouble) position.get(1)).data,
                    ((NBTTagDouble) position.get(2)).data
            };
            rotation = new float[] {
                    ((NBTTagFloat) rotationList.get(0)).data,
                    ((NBTTagFloat) rotationList.get(1)).data
            };
        } else {
            // this may be far from the portal, but there's no way to look up the entrance portal anyway
            coords = new double[] {
                    nbtTagCompound.getInt("SpawnX"),
                    nbtTagCompound.getInt("SpawnY"),
                    nbtTagCompound.getInt("SpawnZ")
            };
            rotation = new float[2];
        }
        ec = new InventoryEnderChest();
        ec.a(player.getList("EnderItems")); // read EC container
        worldSeed = nbtTagCompound.getLong("RandomSeed");

        Matcher matcher = HarborReference.WORLD_SELECTOR_ID_PATTERN.matcher(selectorIdDamagePair);
        if (!matcher.matches()) {
            throw new IOException(strings.format("messages.error",
                                                 "details",
                                                 "Wrong id:damage pair: " + selectorIdDamagePair));
        }
        try {
            int itemId = Integer.parseInt(matcher.group(1));
            short damage = matcher.group(2) != null
                    ? Short.parseShort(matcher.group(2))
                    : 0;
            selectorItemStack = new ItemStack(itemId, 1, damage);
            ItemMeta selectorItemMeta = selectorItemStack.getItemMeta();
            if (selectorItemMeta != null) {
                selectorItemMeta.setDisplayName(strings.get("menu.world-name-prefix") + title);
                selectorItemMeta.setLore(generateSelectorLore(nbtTagCompound, strings));
                selectorItemStack.setItemMeta(selectorItemMeta);
            }
        } catch (NumberFormatException exception) {
            throw new IOException(strings.format("messages.error",
                                                 "details",
                                                  "Out of bounds id:damage pair: " + selectorIdDamagePair), exception);
        }
    }



    private static String addSelectorLorePrefix(String loreLine, HarborReference strings) {
        return strings.get("menu.world-lore-prefix") + loreLine;
    }

    private static List<String> generateSelectorLore(NBTTagCompound nbtTagCompound, HarborReference strings) {
        if (nbtTagCompound.isEmpty()) {
            return Collections.singletonList(addSelectorLorePrefix(strings.get("menu.world-lore-empty"), strings));
        }
        List<String> loreLines = new ArrayList<>();
        if (!strings.get("menu.world-lore-seed").isEmpty() && nbtTagCompound.hasKey("RandomSeed"))
        {
            long worldSeed = nbtTagCompound.getLong("RandomSeed");
            loreLines.add(addSelectorLorePrefix(
                    strings.format("menu.world-lore-seed", "seed", String.valueOf(worldSeed)),
                    strings));
        }
        if (!strings.get("menu.world-lore-time").isEmpty() && nbtTagCompound.hasKey("Time"))
        {
            long timePlayedT = nbtTagCompound.getLong("Time");
            loreLines.add(addSelectorLorePrefix(strings.format("menu.world-lore-time",
                                  "time", strings.formatTimeElapsed(timePlayedT / 20),
                                                "ticks", String.valueOf(timePlayedT)),
                                                strings));
        }
        if (!strings.get("menu.world-lore-last-played").isEmpty() && nbtTagCompound.hasKey("LastPlayed"))
        {
            long lastPlayedTimestamp = nbtTagCompound.getLong("LastPlayed");

            loreLines.add(addSelectorLorePrefix(strings.format("menu.world-lore-last-played",
                                               "timestamp", String.valueOf(lastPlayedTimestamp),
                                               "formatted-timestamp", strings.formatTimestamp(lastPlayedTimestamp)),
                                               strings));
        }
        if (!strings.get("menu.world-lore-position").isEmpty() && nbtTagCompound.hasKey("Player")) {
            NBTTagCompound player = nbtTagCompound.getCompound("Player"); // singleplayer
            if (player.hasKey("Pos")) {
                NBTTagList position = player.getList("Pos");
                if (position.size() == 3) {
                    long x = (long) (((NBTTagDouble) position.get(0)).data);
                    long y = (long) (((NBTTagDouble) position.get(1)).data);
                    long z = (long) (((NBTTagDouble) position.get(2)).data);
                    loreLines.add(addSelectorLorePrefix(strings.format("menu.world-lore-position",
                                                        "x", String.valueOf(x),
                                                        "y", String.valueOf(y),
                                                        "z", String.valueOf(z)),
                                                        strings));
                }
            }
        }
        return loreLines;
    }



    public File getDir() {
        return dir;
    }

    public String getTitle() {
        return title;
    }

    public ItemStack getSelectorItemStack() {
        return selectorItemStack;
    }

    public double[] getCoords() {
        return coords.clone(); // immutable by purpose
    }

    public float[] getRotation() {
        return rotation.clone(); // immutable by purpose
    }

    public Inventory getEC() {
        return new CraftInventory(ec);
    }
}
