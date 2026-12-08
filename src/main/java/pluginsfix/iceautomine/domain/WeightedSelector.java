package pluginsfix.iceautomine.domain;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.random.RandomGenerator;

public final class WeightedSelector {

    private WeightedSelector() {
    }

    public static Optional<MineTier> selectTier(List<MineTier> tiers, RandomGenerator random) {
        if (tiers == null || tiers.isEmpty()) {
            return Optional.empty();
        }
        double totalWeight = 0.0;
        for (MineTier tier : tiers) {
            if (!tier.blockWeights().isEmpty() && tier.weight() > 0.0) {
                totalWeight += tier.weight();
            }
        }
        if (totalWeight <= 0.0) {
            return Optional.of(tiers.get(0));
        }
        double roll = random.nextDouble() * totalWeight;
        double cumulative = 0.0;
        for (MineTier tier : tiers) {
            if (tier.blockWeights().isEmpty() || tier.weight() <= 0.0) {
                continue;
            }
            cumulative += tier.weight();
            if (roll <= cumulative) {
                return Optional.of(tier);
            }
        }
        return Optional.of(tiers.get(tiers.size() - 1));
    }

    public static String selectMaterial(MineTier tier, RandomGenerator random) {
        if (tier == null || tier.blockWeights().isEmpty()) {
            return "STONE";
        }
        double totalWeight = 0.0;
        for (double w : tier.blockWeights().values()) {
            if (w > 0.0) {
                totalWeight += w;
            }
        }
        if (totalWeight <= 0.0) {
            return tier.blockWeights().keySet().iterator().next();
        }
        double roll = random.nextDouble() * totalWeight;
        double cumulative = 0.0;
        String last = "STONE";
        for (Map.Entry<String, Double> entry : tier.blockWeights().entrySet()) {
            double w = entry.getValue();
            if (w <= 0.0) {
                continue;
            }
            last = entry.getKey();
            cumulative += w;
            if (roll <= cumulative) {
                return last;
            }
        }
        return last;
    }
}
