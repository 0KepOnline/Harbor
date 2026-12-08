package net.scenariopla.harbor;

import net.scenariopla.harbor.listener.InventoryListener;
import net.scenariopla.harbor.listener.PlayerListener;
import net.scenariopla.harbor.listener.WorldProtectionListener;
import net.scenariopla.harbor.world.WorldManager;

import org.bukkit.plugin.java.JavaPlugin;

import java.io.IOException;

@SuppressWarnings("unused")
public final class Main extends JavaPlugin {
    private HarborReference strings;
    private WorldManager worlds;

    @Override
    public void onEnable() {
        if (!getDataFolder().isDirectory() && !getDataFolder().mkdirs()) {
            throw new IllegalStateException(getDataFolder().getPath());
        }
        strings = HarborReference.load(this);
        worlds = new WorldManager(this, strings);
        try {
            worlds.init();
        } catch (IOException exception) {
            getLogger().severe(strings.format("messages.error", "details", exception.getMessage()));
            throw new IllegalStateException(exception);
        }

        getServer().getPluginManager().registerEvents(new PlayerListener(this, worlds, strings), this);
        getServer().getPluginManager().registerEvents(new InventoryListener(worlds), this);
        new WorldProtectionListener(this, worlds).register();
    }

    @Override
    public void onDisable() {
        if (worlds != null) {
            worlds.shutdown();
        }
    }
}
