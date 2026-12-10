package net.scenariopla.harbor.command;

import net.scenariopla.harbor.world.WorldManager;

import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.command.defaults.ClearCommand;
import org.bukkit.entity.Player;
import org.bukkit.inventory.PlayerInventory;

public class ClearExceptSelectorCommand extends ClearCommand {
    private final WorldManager worlds;

    public ClearExceptSelectorCommand(WorldManager worlds) {
        super();
        this.worlds = worlds;
    }



    @Override
    public boolean execute(CommandSender sender, String label, String[] args) {
        if (!this.testPermission(sender)) {
            return true;
        }
        Player player = null;
        if (args.length > 0) {
            player = Bukkit.getPlayer(args[0]);
        } else if (sender instanceof Player) {
            player = (Player) sender;
        }
        boolean result = super.execute(sender, label, args);
        if (result && player != null) {
            PlayerInventory playerInventory = player.getInventory();
            playerInventory.setItem(worlds.getWorldSelectorSlot(), worlds.getWorldSelectorItemStack());
        }
        return result;
    }
}
