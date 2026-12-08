package pluginsfix.iceautomine.domain;

import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public record MineRuleSet(
        boolean enabled,
        int regenDelaySeconds,
        int tierIntervalSeconds,
        boolean broadcastOnTierChange,
        boolean protectNonOres,
        MineBounds bounds,
        Set<String> mineableOres,
        List<MineTier> tiers,
        Map<String, Double> sellPrices
) {
    public MineRuleSet {
        regenDelaySeconds = Math.max(1, regenDelaySeconds);
        tierIntervalSeconds = Math.max(10, tierIntervalSeconds);
        mineableOres = normalizeUpperSet(mineableOres);
        tiers = tiers == null ? List.of() : List.copyOf(tiers);
        sellPrices = normalizePriceMap(sellPrices);
    }

    public Optional<MineTier> findTier(String id) {
        if (id == null || id.isBlank()) {
            return Optional.empty();
        }
        String normalized = id.trim().toLowerCase(Locale.ROOT);
        return tiers.stream()
                .filter(tier -> tier.id().equals(normalized))
                .findFirst();
    }

    public boolean isMineableOre(String materialName) {
        if (materialName == null || materialName.isBlank()) {
            return false;
        }
        return mineableOres.contains(materialName.trim().toUpperCase(Locale.ROOT));
    }

    private static Set<String> normalizeUpperSet(Set<String> raw) {
        if (raw == null || raw.isEmpty()) {
            return Set.of();
        }
        Set<String> out = new HashSet<>();
        for (String entry : raw) {
            if (entry != null) {
                String trimmed = entry.trim().toUpperCase(Locale.ROOT);
                if (!trimmed.isEmpty()) {
                    out.add(trimmed);
                }
            }
        }
        return Collections.unmodifiableSet(out);
    }

    private static Map<String, Double> normalizePriceMap(Map<String, Double> raw) {
        if (raw == null || raw.isEmpty()) {
            return Map.of();
        }
        Map<String, Double> out = new LinkedHashMap<>();
        for (Map.Entry<String, Double> entry : raw.entrySet()) {
            if (entry.getKey() != null && entry.getValue() != null && entry.getValue() > 0.0) {
                String key = entry.getKey().trim().toUpperCase(Locale.ROOT);
                if (!key.isEmpty()) {
                    out.put(key, entry.getValue());
                }
            }
        }
        return Collections.unmodifiableMap(out);
    }
}
