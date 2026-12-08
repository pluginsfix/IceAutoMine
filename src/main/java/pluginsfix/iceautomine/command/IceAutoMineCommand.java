package pluginsfix.iceautomine.command;

import org.bukkit.Location;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import pluginsfix.iceautomine.IceAutoMine;
import pluginsfix.iceautomine.domain.MineSessionState;
import pluginsfix.iceautomine.domain.MineTier;
import pluginsfix.iceautomine.text.Messages;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

public final class IceAutoMineCommand implements CommandExecutor, TabCompleter {

    private static final String ADMIN_PERMISSION = "iceautomine.admin";
    private static final List<String> SUBCOMMANDS = List.of("tier", "restore", "setpos1", "setpos2", "status", "sell", "reload");

    private final IceAutoMine plugin;
    private final MineSessionState state;
    private final Messages messages;

    public IceAutoMineCommand(IceAutoMine plugin, MineSessionState state, Messages messages) {
        this.plugin = Objects.requireNonNull(plugin, "plugin");
        this.state = Objects.requireNonNull(state, "state");
        this.messages = Objects.requireNonNull(messages, "messages");
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission(ADMIN_PERMISSION)) {
            messages.send(sender, "no-permission");
            return true;
        }
        if (args.length == 0) {
            messages.send(sender, "unknown-command");
            return true;
        }

        String sub = args[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "reload" -> {
                plugin.reloadPluginState();
                messages.send(sender, "reloaded");
            }
            case "status" -> sendStatus(sender);
            case "setpos1" -> handleSetPos(sender, true);
            case "setpos2" -> handleSetPos(sender, false);
            case "tier" -> handleTier(sender, args);
            case "restore" -> {
                int count = plugin.restoreAllPendingOres();
                messages.send(sender, "restored-done", Map.of("count", String.valueOf(count)));
            }
            case "sell" -> {
                if (!(sender instanceof Player player)) {
                    messages.send(sender, "player-only");
                } else {
                    plugin.sellPlayerOres(player);
                }
            }
            default -> messages.send(sender, "unknown-command");
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!sender.hasPermission(ADMIN_PERMISSION)) {
            return List.of();
        }
        if (args.length == 1) {
            String prefix = args[0].toLowerCase(Locale.ROOT);
            return SUBCOMMANDS.stream().filter(s -> s.startsWith(prefix)).toList();
        }
        if (args.length == 2 && "tier".equalsIgnoreCase(args[0])) {
            String prefix = args[1].toLowerCase(Locale.ROOT);
            return state.ruleSet().tiers().stream()
                    .map(MineTier::id)
                    .filter(id -> id.startsWith(prefix))
                    .toList();
        }
        return List.of();
    }

    private void handleTier(CommandSender sender, String[] args) {
        MineTier forced = null;
        if (args.length >= 2) {
            Optional<MineTier> found = state.ruleSet().findTier(args[1]);
            if (found.isEmpty()) {
                messages.send(sender, "tier-not-found", Map.of("tier", args[1]));
                return;
            }
            forced = found.get();
        }
        Optional<MineTier> applied = plugin.rotateTier(forced, false);
        String tierName = applied.map(MineTier::displayName)
                .orElseGet(() -> messages.getRaw("empty-tier-placeholder"));
        messages.send(sender, "tier-changed-done", Map.of("tier", tierName));
    }

    private void handleSetPos(CommandSender sender, boolean first) {
        if (!(sender instanceof Player player)) {
            messages.send(sender, "player-only");
            return;
        }
        Location loc = player.getLocation();
        int x = loc.getBlockX();
        int y = loc.getBlockY();
        int z = loc.getBlockZ();
        plugin.updateMinePosition(loc.getWorld().getName(), x, y, z, first);
        messages.send(
                sender,
                first ? "pos1-set" : "pos2-set",
                Map.of("x", String.valueOf(x), "y", String.valueOf(y), "z", String.valueOf(z))
        );
    }

    private void sendStatus(CommandSender sender) {
        String empty = messages.getRaw("empty-tier-placeholder");
        String current = state.currentTier().map(MineTier::displayName).orElse(empty);
        String next = state.nextTier().map(MineTier::displayName).orElse(empty);
        messages.send(
                sender,
                "status",
                Map.of("tier", current, "next", next, "time", state.formattedTimeRemaining())
        );
    }
}
