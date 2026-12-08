package pluginsfix.iceautomine;

import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.command.PluginCommand;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.plugin.java.JavaPlugin;
import pluginsfix.iceautomine.command.IceAutoMineCommand;
import pluginsfix.iceautomine.command.MineSellCommand;
import pluginsfix.iceautomine.config.MineConfigLoader;
import pluginsfix.iceautomine.domain.MineRuleSet;
import pluginsfix.iceautomine.domain.MineSessionState;
import pluginsfix.iceautomine.domain.MineTier;
import pluginsfix.iceautomine.domain.SellCalculator;
import pluginsfix.iceautomine.domain.WeightedSelector;
import pluginsfix.iceautomine.hook.IceAutoMineExpansion;
import pluginsfix.iceautomine.hook.VaultEconomyHook;
import pluginsfix.iceautomine.listener.MineBlockListener;
import pluginsfix.iceautomine.text.Messages;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;

public final class IceAutoMine extends JavaPlugin {

    private MineSessionState state;
    private Messages messages;
    private IceAutoMineExpansion expansion;
    private VaultEconomyHook economyHook;
    private ScheduledTask tickerTask;
    private final ConcurrentHashMap<Location, Material> pendingOres = new ConcurrentHashMap<>();

    @Override
    public void onEnable() {
        saveDefaultConfig();
        this.messages = new Messages(this);
        this.state = new MineSessionState(MineConfigLoader.load(getConfig()));
        this.economyHook = new VaultEconomyHook(this);

        getServer().getPluginManager().registerEvents(new MineBlockListener(this, state, messages), this);

        PluginCommand adminCommand = getCommand("iceautomine");
        if (adminCommand != null) {
            IceAutoMineCommand executor = new IceAutoMineCommand(this, state, messages);
            adminCommand.setExecutor(executor);
            adminCommand.setTabCompleter(executor);
        }

        PluginCommand sellCommand = getCommand("minesell");
        if (sellCommand != null) {
            sellCommand.setExecutor(new MineSellCommand(this, messages));
        }

        if (getServer().getPluginManager().isPluginEnabled("PlaceholderAPI")) {
            this.expansion = new IceAutoMineExpansion(state, messages);
            this.expansion.register();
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
        restoreAllPendingOres();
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

    public Optional<MineTier> rotateTier(MineTier forcedTier, boolean broadcast) {
        MineRuleSet rules = state.ruleSet();
        Optional<MineTier> applied = state.rotateTier(forcedTier, ThreadLocalRandom.current());
        if (applied.isPresent() && broadcast && rules.broadcastOnTierChange()) {
            messages.broadcast("tier-changed-broadcast", Map.of("tier", applied.get().displayName()));
        }
        return applied;
    }

    public void scheduleOreRegen(Location location, Material originalMaterial) {
        Location blockLoc = location.toBlockLocation();
        if (pendingOres.putIfAbsent(blockLoc, originalMaterial) != null) {
            return;
        }
        state.incrementRegenerating();

        Bukkit.getRegionScheduler().runDelayed(this, blockLoc, ignored -> {
            if (pendingOres.containsKey(blockLoc)) {
                blockLoc.getBlock().setType(Material.COBBLESTONE, false);
            }
        }, 1L);

        long delayTicks = state.ruleSet().regenDelaySeconds() * 20L;
        Bukkit.getRegionScheduler().runDelayed(this, blockLoc, ignored -> restoreSingleOre(blockLoc), delayTicks);
    }

    public int restoreAllPendingOres() {
        int restored = 0;
        for (Map.Entry<Location, Material> entry : pendingOres.entrySet()) {
            Location loc = entry.getKey();
            Material fallback = entry.getValue();
            if (pendingOres.remove(loc, fallback)) {
                state.decrementRegenerating();
                World world = loc.getWorld();
                if (world != null) {
                    Material target = pickOreMaterial(fallback);
                    loc.getBlock().setType(target, false);
                    restored++;
                }
            }
        }
        return restored;
    }

    public void sellPlayerOres(Player player) {
        Optional<Economy> economyOpt = economyHook.getEconomy();
        if (economyOpt.isEmpty()) {
            messages.send(player, "economy-unavailable");
            return;
        }

        Map<String, Double> prices = state.ruleSet().sellPrices();
        PlayerInventory inventory = player.getInventory();
        Map<String, Integer> counts = new HashMap<>();
        ItemStack[] contents = inventory.getStorageContents();
        for (ItemStack item : contents) {
            if (item == null || item.getType().isAir()) {
                continue;
            }
            String key = item.getType().name();
            if (prices.containsKey(key)) {
                counts.merge(key, item.getAmount(), Integer::sum);
            }
        }

        SellCalculator.SellSummary summary = SellCalculator.calculate(counts, prices);
        if (!summary.hasItems()) {
            messages.send(player, "sell-empty");
            return;
        }

        for (int slot = 0; slot < contents.length; slot++) {
            ItemStack item = contents[slot];
            if (item != null && !item.getType().isAir() && prices.containsKey(item.getType().name())) {
                inventory.setItem(slot, null);
            }
        }

        economyOpt.get().depositPlayer(player, summary.totalMoney());
        messages.send(
                player,
                "sell-success",
                Map.of(
                        "count", String.valueOf(summary.itemCount()),
                        "amount", formatMoney(summary.totalMoney())
                )
        );
    }

    private void onSecondTick() {
        if (state.tickSecond()) {
            rotateTier(null, true);
        }
    }

    private void restoreSingleOre(Location blockLoc) {
        Material fallback = pendingOres.remove(blockLoc);
        if (fallback == null) {
            return;
        }
        state.decrementRegenerating();
        Material target = pickOreMaterial(fallback);
        blockLoc.getBlock().setType(target, false);
    }

    private Material pickOreMaterial(Material fallback) {
        MineTier tier = state.currentTier().orElse(null);
        if (tier == null) {
            return fallback;
        }
        String matName = WeightedSelector.selectMaterial(tier, ThreadLocalRandom.current());
        Material parsed = Material.matchMaterial(matName);
        return parsed != null && parsed.isBlock() ? parsed : fallback;
    }

    private static String formatMoney(double amount) {
        DecimalFormatSymbols symbols = DecimalFormatSymbols.getInstance(Locale.US);
        symbols.setGroupingSeparator(' ');
        DecimalFormat df = new DecimalFormat("#,##0.##", symbols);
        return df.format(amount);
    }
}
