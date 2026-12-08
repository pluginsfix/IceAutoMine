package pluginsfix.iceautomine.command;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import pluginsfix.iceautomine.IceAutoMine;
import pluginsfix.iceautomine.text.Messages;

import java.util.Objects;

public final class MineSellCommand implements CommandExecutor {

    private static final String USE_PERMISSION = "iceautomine.use";

    private final IceAutoMine plugin;
    private final Messages messages;

    public MineSellCommand(IceAutoMine plugin, Messages messages) {
        this.plugin = Objects.requireNonNull(plugin, "plugin");
        this.messages = Objects.requireNonNull(messages, "messages");
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission(USE_PERMISSION)) {
            messages.send(sender, "no-permission");
            return true;
        }
        if (!(sender instanceof Player player)) {
            messages.send(sender, "player-only");
            return true;
        }
        plugin.sellPlayerOres(player);
        return true;
    }
}
