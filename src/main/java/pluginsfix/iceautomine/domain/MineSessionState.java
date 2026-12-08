package pluginsfix.iceautomine.domain;

import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.random.RandomGenerator;

public final class MineSessionState {

    private volatile MineRuleSet ruleSet;
    private volatile MineTier currentTier;
    private volatile MineTier nextTier;
    private final AtomicInteger secondsUntilReset = new AtomicInteger();
    private final AtomicLong brokenBlocks = new AtomicLong();

    public MineSessionState(MineRuleSet ruleSet) {
        this.ruleSet = Objects.requireNonNull(ruleSet, "ruleSet");
        this.secondsUntilReset.set(ruleSet.resetIntervalSeconds());
        RandomGenerator random = ThreadLocalRandom.current();
        this.currentTier = WeightedSelector.selectTier(ruleSet.tiers(), random).orElse(null);
        this.nextTier = WeightedSelector.selectTier(ruleSet.tiers(), random).orElse(null);
    }

    public MineRuleSet ruleSet() {
        return ruleSet;
    }

    public void reload(MineRuleSet updated) {
        this.ruleSet = Objects.requireNonNull(updated, "updated");
        if (secondsUntilReset.get() > updated.resetIntervalSeconds()) {
            secondsUntilReset.set(updated.resetIntervalSeconds());
        }
        if (currentTier != null) {
            currentTier = updated.findTier(currentTier.id())
                    .orElseGet(() -> WeightedSelector.selectTier(updated.tiers(), ThreadLocalRandom.current()).orElse(null));
        }
        if (nextTier != null) {
            nextTier = updated.findTier(nextTier.id())
                    .orElseGet(() -> WeightedSelector.selectTier(updated.tiers(), ThreadLocalRandom.current()).orElse(null));
        }
    }

    public Optional<MineTier> currentTier() {
        return Optional.ofNullable(currentTier);
    }

    public Optional<MineTier> nextTier() {
        return Optional.ofNullable(nextTier);
    }

    public int secondsUntilReset() {
        return Math.max(0, secondsUntilReset.get());
    }

    public String formattedTimeRemaining() {
        int total = secondsUntilReset();
        int minutes = total / 60;
        int seconds = total % 60;
        return String.format("%02d:%02d", minutes, seconds);
    }

    public void recordBlockBreak() {
        brokenBlocks.incrementAndGet();
    }

    public int remainingPercentage() {
        long volume = ruleSet.bounds().volume();
        if (volume <= 0) {
            return 100;
        }
        long broken = Math.min(volume, Math.max(0L, brokenBlocks.get()));
        long remaining = volume - broken;
        return (int) Math.round((remaining * 100.0) / volume);
    }

    public boolean tickSecond() {
        if (!ruleSet.enabled()) {
            return false;
        }
        int remaining = secondsUntilReset.decrementAndGet();
        return remaining <= 0;
    }

    public Optional<MineTier> advanceReset(MineTier forcedTier, RandomGenerator random) {
        MineTier target = forcedTier != null ? forcedTier : nextTier;
        if (target == null) {
            target = WeightedSelector.selectTier(ruleSet.tiers(), random).orElse(null);
        }
        this.currentTier = target;
        this.nextTier = WeightedSelector.selectTier(ruleSet.tiers(), random).orElse(null);
        this.secondsUntilReset.set(ruleSet.resetIntervalSeconds());
        this.brokenBlocks.set(0L);
        return Optional.ofNullable(target);
    }
}
