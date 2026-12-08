package pluginsfix.iceautomine.domain;

import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.random.RandomGenerator;

public final class MineSessionState {

    public enum BreakDecision {
        OUTSIDE_MINE,
        MINE_ORE,
        PROTECTED_BLOCK
    }

    private volatile MineRuleSet ruleSet;
    private volatile MineTier currentTier;
    private volatile MineTier nextTier;
    private final AtomicInteger secondsUntilTierChange = new AtomicInteger();
    private final AtomicInteger regeneratingOres = new AtomicInteger();

    public MineSessionState(MineRuleSet ruleSet) {
        this.ruleSet = Objects.requireNonNull(ruleSet, "ruleSet");
        this.secondsUntilTierChange.set(ruleSet.tierIntervalSeconds());
        RandomGenerator random = ThreadLocalRandom.current();
        this.currentTier = WeightedSelector.selectTier(ruleSet.tiers(), random).orElse(null);
        this.nextTier = WeightedSelector.selectTier(ruleSet.tiers(), random).orElse(null);
    }

    public MineRuleSet ruleSet() {
        return ruleSet;
    }

    public void reload(MineRuleSet updated) {
        this.ruleSet = Objects.requireNonNull(updated, "updated");
        if (secondsUntilTierChange.get() > updated.tierIntervalSeconds()) {
            secondsUntilTierChange.set(updated.tierIntervalSeconds());
        }
        if (currentTier != null) {
            currentTier = updated.findTier(currentTier.id())
                    .orElseGet(() -> WeightedSelector.selectTier(updated.tiers(), ThreadLocalRandom.current()).orElse(null));
        } else {
            currentTier = WeightedSelector.selectTier(updated.tiers(), ThreadLocalRandom.current()).orElse(null);
        }
        if (nextTier != null) {
            nextTier = updated.findTier(nextTier.id())
                    .orElseGet(() -> WeightedSelector.selectTier(updated.tiers(), ThreadLocalRandom.current()).orElse(null));
        } else {
            nextTier = WeightedSelector.selectTier(updated.tiers(), ThreadLocalRandom.current()).orElse(null);
        }
    }

    public BreakDecision evaluateBreak(String world, int x, int y, int z, String materialName, boolean bypass) {
        MineRuleSet current = this.ruleSet;
        if (!current.enabled() || !current.bounds().contains(world, x, y, z)) {
            return BreakDecision.OUTSIDE_MINE;
        }
        if (current.isMineableOre(materialName)) {
            return BreakDecision.MINE_ORE;
        }
        if (current.protectNonOres() && !bypass) {
            return BreakDecision.PROTECTED_BLOCK;
        }
        return BreakDecision.OUTSIDE_MINE;
    }

    public Optional<MineTier> currentTier() {
        return Optional.ofNullable(currentTier);
    }

    public Optional<MineTier> nextTier() {
        return Optional.ofNullable(nextTier);
    }

    public int secondsUntilTierChange() {
        return Math.max(0, secondsUntilTierChange.get());
    }

    public String formattedTimeRemaining() {
        int total = secondsUntilTierChange();
        int minutes = total / 60;
        int seconds = total % 60;
        return String.format("%02d:%02d", minutes, seconds);
    }

    public void incrementRegenerating() {
        regeneratingOres.incrementAndGet();
    }

    public void decrementRegenerating() {
        regeneratingOres.updateAndGet(v -> Math.max(0, v - 1));
    }

    public int regeneratingCount() {
        return Math.max(0, regeneratingOres.get());
    }

    public boolean tickSecond() {
        if (!ruleSet.enabled()) {
            return false;
        }
        int remaining = secondsUntilTierChange.decrementAndGet();
        return remaining <= 0;
    }

    public Optional<MineTier> rotateTier(MineTier forcedTier, RandomGenerator random) {
        MineTier target = forcedTier != null ? forcedTier : nextTier;
        if (target == null) {
            target = WeightedSelector.selectTier(ruleSet.tiers(), random).orElse(null);
        }
        this.currentTier = target;
        this.nextTier = WeightedSelector.selectTier(ruleSet.tiers(), random).orElse(null);
        this.secondsUntilTierChange.set(ruleSet.tierIntervalSeconds());
        return Optional.ofNullable(target);
    }
}
