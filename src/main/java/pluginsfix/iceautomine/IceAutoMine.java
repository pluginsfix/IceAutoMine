package pluginsfix.iceautomine;

import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.command.PluginCommand;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import pluginsfix.iceautomine.command.IceAutoMineCommand;
import pluginsfix.iceautomine.config.MineConfigLoader;
import pluginsfix.iceautomine.domain.MineBounds;
import pluginsfix.iceautomine.domain.MineRuleSet;
import pluginsfix.iceautomine.domain.MineSessionState;
import pluginsfix.iceautomine.domain.MineTier;
import pluginsfix.iceautomine.domain.WeightedSelector;
import pluginsfix.iceautomine.hook.IceAutoMineExpansion;
import pluginsfix.iceautomine.listener.MineBlockListener;
import pluginsfix.iceautomine.text.Messages;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;

public final class IceAutoMine extends JavaPlugin {

    private MineSessionState state;
    private Messages messages;
    private IceAutoMineExpansion expansion;
    private ScheduledTask tickerTask;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        this.messages = new Messages(this);
        this.state = new MineSessionState(MineConfigLoader.load(getConfig()));

        getServer().getPluginManager().registerEvents(new MineBlockListener(state), this);

        PluginCommand command = getCommand("iceautomine");
        if (command != null) {
            IceAutoMineCommand executor = new IceAutoMineCommand(this, state, messages);
            command.setExecutor(executor);
            command.setTabCompleter(executor);
        }

        if (getServer().getPluginManager().isPluginEnabled("PlaceholderAPI")) {
            this.expansion = new IceAutoMineExpansion(state, messages);
            this.expansion.register();
        }

        if (state.ruleSet().enabled() && state.ruleSet().bounds().isValid()) {
            resetMine(null, false);
        }

        this.tickerTask = Bukkit.getGlobalRegionScheduler().runAtFixedRate(
                this,
                ignored -> onSecondTick(),
                20L,
                20L
        );
    }

    @Override
    public void onDisable() {
        if (tickerTask != null) {
            tickerTask.cancel();
            tickerTask = null;
        }
        if (expansion != null) {
            expansion.unregister();
            expansion = null;
        }
    }

    public void reloadPluginState() {
        reloadConfig();
        if (messages != null) {
            messages.reload();
        }
        if (state != null) {
            state.reload(MineConfigLoader.load(getConfig()));
        }
    }

    public void updateMinePosition(String worldName, int x, int y, int z, boolean first) {
        getConfig().set("mine.world", worldName);
        if (first) {
            getConfig().set("mine.min-x", x);
            getConfig().set("mine.min-y", y);
            getConfig().set("mine.min-z", z);
        } else {
            getConfig().set("mine.max-x", x);
            getConfig().set("mine.max-y", y);
            getConfig().set("mine.max-z", z);
        }
        saveConfig();
        state.reload(MineConfigLoader.load(getConfig()));
    }

    public Optional<MineTier> resetMine(MineTier forcedTier, boolean broadcast) {
        MineRuleSet rules = state.ruleSet();
        MineBounds bounds = rules.bounds();
        if (!bounds.isValid()) {
            return Optional.empty();
        }
        World world = Bukkit.getWorld(bounds.worldName());
        if (world == null) {
            return Optional.empty();
        }

        Optional<MineTier> applied = state.advanceReset(forcedTier, ThreadLocalRandom.current());
        if (applied.isEmpty()) {
            return Optional.empty();
        }
        MineTier tier = applied.get();

        if (rules.teleportPlayersUp()) {
            teleportPlayersInsideMine(world, bounds);
        }

        fillByChunks(world, bounds, tier);

        if (broadcast && rules.broadcastOnReset()) {
            messages.broadcast("reset-broadcast", Map.of("tier", tier.displayName()));
        }
        return applied;
    }

    private void onSecondTick() {
        if (state.tickSecond()) {
            resetMine(null, true);
        }
    }

    private void teleportPlayersInsideMine(World world, MineBounds bounds) {
        double safeY = bounds.maxY() + 1.1;
        for (Player player : world.getPlayers()) {
            Location loc = player.getLocation();
            if (bounds.contains(world.getName(), loc.getBlockX(), loc.getBlockY(), loc.getBlockZ())) {
                Location target = new Location(world, loc.getX(), safeY, loc.getZ(), loc.getYaw(), loc.getPitch());
                player.getScheduler().run(this, ignored -> player.teleportAsync(target), null);
            }
        }
    }

    private void fillByChunks(World world, MineBounds bounds, MineTier tier) {
        int minChunkX = bounds.minX() >> 4;
        int maxChunkX = bounds.maxX() >> 4;
        int minChunkZ = bounds.minZ() >> 4;
        int maxChunkZ = bounds.maxZ() >> 4;

        for (int cx = minChunkX; cx <= maxChunkX; cx++) {
            for (int cz = minChunkZ; cz <= maxChunkZ; cz++) {
                int startX = Math.max(bounds.minX(), cx << 4);
                int endX = Math.min(bounds.maxX(), (cx << 4) + 15);
                int startZ = Math.max(bounds.minZ(), cz << 4);
                int endZ = Math.min(bounds.maxZ(), (cz << 4) + 15);

                Location anchor = new Location(world, startX, bounds.minY(), startZ);
                Bukkit.getRegionScheduler().execute(this, anchor, () -> {
                    ThreadLocalRandom random = ThreadLocalRandom.current();
                    for (int x = startX; x <= endX; x++) {
                        for (int z = startZ; z <= endZ; z++) {
                            for (int y = bounds.minY(); y <= bounds.maxY(); y++) {
                                String matName = WeightedSelector.selectMaterial(tier, random);
                                Material material = Material.matchMaterial(matName);
                                if (material != null && material.isBlock()) {
                                    world.getBlockAt(x, y, z).setType(material, false);
                                }
                            }
                        }
                    }
                });
            }
        }
    }
}
