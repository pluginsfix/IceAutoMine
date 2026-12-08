package pluginsfix.iceautomine.domain;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Random;

import static org.assertj.core.api.Assertions.assertThat;

final class MineSessionStateTest {

    private static MineRuleSet sampleRules() {
        MineBounds bounds = new MineBounds("spawn", 214, 73, -97, 198, 66, -112);
        MineTier normal = new MineTier("normal", "Обычная", 80.0, Map.of("STONE", 70.0, "COAL_ORE", 30.0));
        MineTier mythic = new MineTier("mythic", "Мифическая", 20.0, Map.of("DIAMOND_ORE", 100.0));
        return new MineRuleSet(true, 300, true, true, bounds, List.of(normal, mythic));
    }

    @Test
    void normalizesBoundsAndComputesVolume() {
        MineBounds bounds = sampleRules().bounds();

        assertThat(bounds.minX()).isEqualTo(198);
        assertThat(bounds.maxX()).isEqualTo(214);
        assertThat(bounds.minY()).isEqualTo(66);
        assertThat(bounds.maxY()).isEqualTo(73);
        assertThat(bounds.minZ()).isEqualTo(-112);
        assertThat(bounds.maxZ()).isEqualTo(-97);
        assertThat(bounds.volume()).isEqualTo(17L * 8L * 16L);
        assertThat(bounds.contains("spawn", 200, 70, -105)).isTrue();
        assertThat(bounds.contains("world", 200, 70, -105)).isFalse();
        assertThat(bounds.contains("spawn", 250, 70, -105)).isFalse();
    }

    @Test
    void ticksCountdownAndResetsPercentageOnAdvance() {
        MineSessionState state = new MineSessionState(sampleRules());
        long volume = state.ruleSet().bounds().volume();

        for (int i = 0; i < volume / 2; i++) {
            state.recordBlockBreak();
        }
        assertThat(state.remainingPercentage()).isEqualTo(50);

        for (int i = 0; i < 299; i++) {
            assertThat(state.tickSecond()).isFalse();
        }
        assertThat(state.formattedTimeRemaining()).isEqualTo("00:01");
        assertThat(state.tickSecond()).isTrue();

        MineTier forced = state.ruleSet().findTier("mythic").orElseThrow();
        state.advanceReset(forced, new Random(42));

        assertThat(state.currentTier()).contains(forced);
        assertThat(state.secondsUntilReset()).isEqualTo(300);
        assertThat(state.formattedTimeRemaining()).isEqualTo("05:00");
        assertThat(state.remainingPercentage()).isEqualTo(100);
    }

    @Test
    void selectsWeightedTierAndMaterialDeterministically() {
        MineRuleSet rules = sampleRules();
        Random random = new Random(12345L);

        MineTier selected = WeightedSelector.selectTier(rules.tiers(), random).orElseThrow();
        assertThat(selected.id()).isIn("normal", "mythic");

        String mat = WeightedSelector.selectMaterial(rules.findTier("mythic").orElseThrow(), random);
        assertThat(mat).isEqualTo("DIAMOND_ORE");
    }
}
