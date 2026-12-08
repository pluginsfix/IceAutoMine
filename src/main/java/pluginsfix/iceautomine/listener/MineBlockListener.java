package pluginsfix.iceautomine.listener;

import org.bukkit.GameMode;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import pluginsfix.iceautomine.IceAutoMine;
import pluginsfix.iceautomine.domain.MineSessionState;
import pluginsfix.iceautomine.text.Messages;

import java.util.Objects;

public final class MineBlockListener implements Listener {

    private static final String BYPASS_PERMISSION = "iceautomine.bypass";

    private final IceAutoMine plugin;
    private final MineSessionState state;
    private final Messages messages;

    public MineBlockListener(IceAutoMine plugin, MineSessionState state, Messages messages) {
        this.plugin = Objects.requireNonNull(plugin, "plugin");
        this.state = Objects.requireNonNull(state, "state");
        this.messages = Objects.requireNonNull(messages, "messages");
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBlockBreak(BlockBreakEvent event) {
        Player player = event.getPlayer();
        Block block = event.getBlock();
        boolean bypass = player.getGameMode() == GameMode.CREATIVE && player.hasPermission(BYPASS_PERMISSION);
        MineSessionState.BreakDecision decision = state.evaluateBreak(
                block.getWorld().getName(),
                block.getX(),
                block.getY(),
                block.getZ(),
                block.getType().name(),
                bypass
        );
        if (decision == MineSessionState.BreakDecision.OUTSIDE_MINE) {
            return;
        }
        if (decision == MineSessionState.BreakDecision.PROTECTED_BLOCK) {
            event.setCancelled(true);
            messages.send(player, "cannot-break-here");
            return;
        }
        plugin.scheduleOreRegen(block.getLocation(), block.getType());
    }
}
