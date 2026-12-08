package pluginsfix.iceautomine.config;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import pluginsfix.iceautomine.domain.MineBounds;
import pluginsfix.iceautomine.domain.MineRuleSet;
import pluginsfix.iceautomine.domain.MineTier;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class MineConfigLoader {

    private MineConfigLoader() {
    }

    public static MineRuleSet load(FileConfiguration config) {
        MineBounds bounds = new MineBounds(
                config.getString("mine.world", ""),
                config.getInt("mine.min-x"),
                config.getInt("mine.min-y"),
                config.getInt("mine.min-z"),
                config.getInt("mine.max-x"),
                config.getInt("mine.max-y"),
                config.getInt("mine.max-z")
        );

        List<MineTier> tiers = new ArrayList<>();
        ConfigurationSection tiersSection = config.getConfigurationSection("tiers");
        if (tiersSection != null) {
            for (String tierId : tiersSection.getKeys(false)) {
                ConfigurationSection section = tiersSection.getConfigurationSection(tierId);
                if (section == null) {
                    continue;
                }
                String displayName = section.getString("display-name", tierId);
                double weight = section.getDouble("weight", 1.0);
                Map<String, Double> blocks = new LinkedHashMap<>();
                ConfigurationSection blocksSection = section.getConfigurationSection("blocks");
                if (blocksSection != null) {
                    for (String mat : blocksSection.getKeys(false)) {
                        double blockWeight = blocksSection.getDouble(mat, 0.0);
                        if (blockWeight > 0.0) {
                            blocks.put(mat, blockWeight);
                        }
                    }
                }
                if (!blocks.isEmpty()) {
                    tiers.add(new MineTier(tierId, displayName, weight, blocks));
                }
            }
        }

        Map<String, Double> sellPrices = new LinkedHashMap<>();
        ConfigurationSection pricesSection = config.getConfigurationSection("sell-prices");
        if (pricesSection != null) {
            for (String mat : pricesSection.getKeys(false)) {
                double price = pricesSection.getDouble(mat, 0.0);
                if (price > 0.0) {
                    sellPrices.put(mat, price);
                }
            }
        }

        return new MineRuleSet(
                config.getBoolean("enabled", true),
                config.getInt("regen-delay-seconds", 20),
                config.getInt("tier-interval-seconds", 300),
                config.getBoolean("broadcast-on-tier-change", true),
                config.getBoolean("protect-non-ores", true),
                bounds,
                Set.copyOf(config.getStringList("mineable-ores")),
                tiers,
                sellPrices
        );
    }
}
