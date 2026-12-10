package net.scenariopla.harbor;

import net.scenariopla.harbor.command.DisableWorldProtectionCommand;
import net.scenariopla.harbor.command.NoOpCommand;
import net.scenariopla.harbor.command.PermissionedHelpCommand;
import net.scenariopla.harbor.command.SelectorCommand;
import net.scenariopla.harbor.listener.InventoryListener;
import net.scenariopla.harbor.listener.PlayerListener;
import net.scenariopla.harbor.listener.WorldProtectionListener;
import net.scenariopla.harbor.world.WorldManager;

import org.bukkit.command.SimpleCommandMap;
import org.bukkit.command.defaults.VanillaCommand;
import org.bukkit.craftbukkit.v1_5_R3.CraftServer;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.IOException;
import java.util.ArrayList;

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

        registerListeners();
        registerCommands();
    }

    @Override
    public void onDisable() {
        if (worlds != null) {
            worlds.shutdown();
        }
    }


    private void registerListeners() {
        new PlayerListener(this, worlds).register();
        new InventoryListener(this, worlds).register();
        new WorldProtectionListener(this, worlds).register();
    }

    private void registerCommands() {
        SimpleCommandMap commandMap = ((CraftServer) getServer()).getCommandMap();
        String fallbackPrefix = strings.get("commands.fallback-prefix");

        commandMap.register(fallbackPrefix,
                            new PermissionedHelpCommand(PlayerListener.getWhitelistedCommands(commandMap)));
        commandMap.register(fallbackPrefix, new SelectorCommand(worlds, strings));
        commandMap.register(fallbackPrefix, new DisableWorldProtectionCommand(worlds, strings));

        for (VanillaCommand vanillaCommand : new ArrayList<>(commandMap.getFallbackCommands())) {
            if (HarborReference.NO_OP_COMMANDS.contains(vanillaCommand.getClass())) {
                commandMap.register(fallbackPrefix, new NoOpCommand(vanillaCommand));
            }
        }
        getServer().getScheduler().runTask(this, () -> PlayerListener.filterTabCompletion(commandMap));
    }
}
