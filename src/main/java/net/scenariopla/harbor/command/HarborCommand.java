package net.scenariopla.harbor.command;

import net.scenariopla.harbor.HarborReference;

import org.bukkit.ChatColor;
import org.bukkit.command.Command;

import java.util.ArrayList;

public abstract class HarborCommand extends Command {
    private final HarborReference strings;

    public HarborCommand(String key,
                         HarborReference strings) {
        super(strings.get(String.format("commands.%s.name", key)),
              strings.get(String.format("commands.%s.description", key)),
              "",
              new ArrayList<>());
        setUsage(strings.format(String.format("commands.%s.usage", key), "name", getName()));
        this.strings = strings;
    }



    public String getFormattedUsage() {
        return ChatColor.RED + strings.format("commands.usage", "usage", getUsage());
    }
}
