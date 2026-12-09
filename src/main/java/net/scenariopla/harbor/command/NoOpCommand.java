package net.scenariopla.harbor.command;

import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.craftbukkit.v1_5_R3.CraftServer;
import org.bukkit.craftbukkit.v1_5_R3.entity.CraftPlayer;
import org.bukkit.permissions.Permission;

import java.util.ArrayList;
import java.util.List;

public class NoOpCommand extends Command {

    private static final class PretendOpPlayer extends CraftPlayer {
        public PretendOpPlayer(CraftPlayer player) {
            super((CraftServer) player.getServer(), player.getHandle());
        }

        @Override
        public boolean isOp() {
            return true;
        }
        @Override
        public boolean hasPermission(String name) {
            return true;
        }
        @Override
        public boolean hasPermission(Permission permission) {
            return true;
        }
    }

    private final Command delegate;

    public NoOpCommand(Command delegate) {
        super(delegate.getName(),
              delegate.getDescription(),
              delegate.getUsage(),
              new ArrayList<>(delegate.getAliases()));
        this.delegate = delegate;
    }



    @Override
    public List<String> tabComplete(CommandSender sender, String alias, String[] args) throws IllegalArgumentException {
        return delegate.tabComplete(sender, alias, args);
    }

    @Override
    public boolean execute(CommandSender sender, String label, String[] args) {
        if (sender instanceof CraftPlayer && !sender.isOp()) {
            sender = new PretendOpPlayer((CraftPlayer) sender);
        }
        return delegate.execute(sender, label, args);
    }


    public Command getDelegate() {
        return delegate;
    }
}
