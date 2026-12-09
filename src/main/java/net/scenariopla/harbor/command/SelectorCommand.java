package net.scenariopla.harbor.command;

import net.scenariopla.harbor.HarborReference;
import net.scenariopla.harbor.world.WorldManager;

import org.bukkit.command.BlockCommandSender;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Collections;
import java.util.List;

public class SelectorCommand extends HarborCommand {
    private final WorldManager worlds;
    private final HarborReference strings;

    public SelectorCommand(WorldManager worlds, HarborReference strings) {
        super("selector", strings);
        this.worlds = worlds;
        this.strings = strings;
    }



    @Override
    public List<String> tabComplete(CommandSender sender, String alias, String[] args) throws IllegalArgumentException {
        return Collections.emptyList();
    }

    @Override
    public boolean execute(CommandSender sender, String label, String[] args) {
        // this command shouldn't be launched from command blocks
        if (sender instanceof BlockCommandSender) {
            return false;
        }
        // 0 args: selector menu for players, exception for console
        if (args.length == 0) {
            if (sender instanceof Player) {
                ((Player) sender).openInventory(worlds.getSelectorMenuInventory());
            } else {
                sender.sendMessage(strings.format("commands.selector.not-enough-arguments",
                                                  "usage", getUsage()));
            }
            return true;
        }
        // 2+ args: exception
        if (args.length != 1) {
            sender.sendMessage(getFormattedUsage());
            return true;
        }
        // 1 arg: go to the world by its idx, or throw an exception if the index is not valid (starts from 1)
        int index;
        try {
            index = Integer.parseInt(args[0]);
        } catch (NumberFormatException exception) {
            sender.sendMessage(getFormattedUsage());
            return true;
        }
        if (index < 1 || index > worlds.getWorldCount()) {
            sender.sendMessage(getFormattedUsage());
            return true;
        }
        worlds.selectWorld(worlds.getWorldEntry(index - 1),
                                                sender instanceof Player
                                                    ? ((Player) sender).getName()
                                                    : strings.get("commands.selector.console-source"));
        return true;
    }
}
