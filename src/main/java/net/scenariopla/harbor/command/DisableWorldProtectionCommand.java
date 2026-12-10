package net.scenariopla.harbor.command;

import net.scenariopla.harbor.HarborReference;
import net.scenariopla.harbor.world.WorldManager;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.BlockCommandSender;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

public class DisableWorldProtectionCommand extends HarborCommand {
    public static final String PERMISSION = "harbor.disable-world-protection";

    private final WorldManager worlds;
    private final HarborReference strings;

    public DisableWorldProtectionCommand(WorldManager worlds, HarborReference strings) {
        super("disable-world-protection", strings);
        this.worlds = worlds;
        this.strings = strings;
        setPermission(PERMISSION);
    }



    @Override
    public List<String> tabComplete(CommandSender sender, String alias, String[] args) throws IllegalArgumentException {
        if (!sender.isOp() || args.length != 1) {
            return Collections.emptyList();
        }
        String prefix = args[0].toLowerCase(Locale.ROOT);
        List<String> names = new ArrayList<>();
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (player.getName().toLowerCase(Locale.ROOT).startsWith(prefix)) {
                names.add(player.getName());
            }
        }
        names.sort(String.CASE_INSENSITIVE_ORDER);
        return names;
    }

    @Override
    public boolean execute(CommandSender sender, String label, String[] args) {
        // this command shouldn't be launched from command blocks
        if (sender instanceof BlockCommandSender) {
            return false;
        }
        // 2+ args: exception
        if (args.length > 1) {
            sender.sendMessage(getFormattedUsage());
            return true;
        }
        // 1 arg
        Player target;
        if (args.length == 1) {
            target = Bukkit.getPlayerExact(args[0]);
            if (target == null) {
                sender.sendMessage(ChatColor.RED + strings.format("commands.disable-world-protection.player-not-found",
                                                                     "player",
                                                                     args[0]));
                return true;
            }
        } else if (sender instanceof Player) {
            // 0 args (current player)
            target = (Player) sender;
        } else {
            // 0 args (console)
            sender.sendMessage(strings.format("commands.disable-world-protection.not-enough-arguments",
                                              "usage",
                                              getUsage()));
            return true;
        }

        boolean isDisabled = !worlds.isWorldProtectionDisabled(target);
        worlds.setWorldProtection(target, !isDisabled);
        String message = strings.format("commands.disable-world-protection." + (isDisabled ? "disabled" : "enabled"),
                                        "player", target.getName());
        sender.sendMessage(message);
        if (target != sender) {
            target.sendMessage(message);
        }
        return true;
    }
}
