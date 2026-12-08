package pluginsfix.iceautomine.domain;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

public record MineRuleSet(
        boolean enabled,
        int resetIntervalSeconds,
        boolean broadcastOnReset,
        boolean teleportPlayersUp,
        MineBounds bounds,
        List<MineTier> tiers
) {
    public MineRuleSet {
        resetIntervalSeconds = Math.max(10, resetIntervalSeconds);
        tiers = tiers == null ? List.of() : List.copyOf(tiers);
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
}
