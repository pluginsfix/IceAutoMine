package pluginsfix.iceautomine.listener;

import org.bukkit.block.Block;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import pluginsfix.iceautomine.domain.MineBounds;
import pluginsfix.iceautomine.domain.MineSessionState;

import java.util.Objects;

public final class MineBlockListener implements Listener {

    private final MineSessionState state;

    public MineBlockListener(MineSessionState state) {
        this.state = Objects.requireNonNull(state, "state");
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBlockBreak(BlockBreakEvent event) {
        Block block = event.getBlock();
        MineBounds bounds = state.ruleSet().bounds();
        if (bounds.contains(block.getWorld().getName(), block.getX(), block.getY(), block.getZ())) {
            state.recordBlockBreak();
        }
    }
}
