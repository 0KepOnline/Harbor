package net.scenariopla.harbor.task;

import net.minecraft.server.v1_5_R3.EntityPlayer;
import net.scenariopla.harbor.world.WorldManager;

import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.craftbukkit.v1_5_R3.entity.CraftPlayer;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

public final class Babysitter implements Runnable {
    public static final double BABYSITTER_MIN_Y = -32;
    public static final long BABYSITTER_TIMER_TICKS = 20; // 1s


    private final JavaPlugin plugin;
    private final WorldManager worlds;

    public Babysitter(JavaPlugin plugin, WorldManager worlds) {
        this.plugin = plugin;
        this.worlds = worlds;
    }

    public void start() {
        Bukkit.getScheduler().runTaskTimer(plugin, this, BABYSITTER_TIMER_TICKS, BABYSITTER_TIMER_TICKS);
    }


    
    private void run(World world) {
        if (world == null) {
            return;
        }
        for (Player player : world.getPlayers()) {
            EntityPlayer entityPlayer = ((CraftPlayer) player).getHandle();
            // tp back if fell
            if (entityPlayer.locY < BABYSITTER_MIN_Y) {
                player.teleport(worlds.getSpawnPoint());
            }
            entityPlayer.updateInventory(entityPlayer.activeContainer);
        }
    }

    @Override
    public void run() {
        run(worlds.getOverworld());
        run(worlds.getNether());
        run(worlds.getEnd());
    }
}
