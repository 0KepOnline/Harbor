package net.scenariopla.harbor.command;

import org.bukkit.command.CommandSender;
import org.bukkit.command.defaults.HelpCommand;
import org.bukkit.craftbukkit.v1_5_R3.CraftServer;
import org.bukkit.craftbukkit.v1_5_R3.entity.CraftPlayer;
import org.bukkit.permissions.Permission;

import java.util.HashSet;
import java.util.Set;

public class PermissionedHelpCommand extends HelpCommand {

    private static final class PermissionedPlayer extends CraftPlayer {
        private final Set<String> commandsWhitelisted;

        public PermissionedPlayer(CraftPlayer player, Set<String> commandsWhitelisted) {
            super((CraftServer) player.getServer(), player.getHandle());
            this.commandsWhitelisted = commandsWhitelisted;
        }

        @Override
        public boolean hasPermission(Permission permission) {
            return hasPermission(permission.getName());
        }
        @Override
        public boolean hasPermission(String name) {
            return commandsWhitelisted.contains(name);
        }
    }


    private final Set<String> commandsWhitelisted;

    public PermissionedHelpCommand(Set<String> commandsWhitelisted) {
        this.commandsWhitelisted = new HashSet<>(commandsWhitelisted);
        this.commandsWhitelisted.add(getPermission());
    }



    @Override
    public boolean execute(CommandSender sender, String label, String[] args) {
        if (sender instanceof CraftPlayer && !sender.isOp()) {
            sender = new PermissionedPlayer((CraftPlayer) sender, commandsWhitelisted);
        }
        return super.execute(sender, label, args);
    }
}
