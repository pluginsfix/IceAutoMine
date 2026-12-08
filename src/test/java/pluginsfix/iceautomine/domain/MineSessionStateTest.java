package pluginsfix.iceautomine.domain;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

final class MineSessionStateTest {

    private static MineRuleSet sampleRules() {
        MineBounds bounds = new MineBounds("spawn", 238, 84, -78, 180, 65, -135);
        MineTier normal = new MineTier("normal", "Обычная", 80.0, Map.of("COAL_ORE", 70.0, "IRON_ORE", 30.0));
        MineTier mythic = new MineTier("mythic", "Мифическая", 20.0, Map.of("DIAMOND_ORE", 100.0));
        return new MineRuleSet(
                true,
                20,
                300,
                true,
                true,
                bounds,
                Set.of("COAL_ORE", "IRON_ORE", "DIAMOND_ORE"),
                List.of(normal, mythic),
                Map.of("COAL", 8.0, "DIAMOND", 75.0)
        );
    }

    @Test
    void evaluatesOreBreakAndProtectsNonOres() {
        MineSessionState state = new MineSessionState(sampleRules());

        assertThat(state.evaluateBreak("spawn", 200, 70, -105, "COAL_ORE", false))
                .isEqualTo(MineSessionState.BreakDecision.MINE_ORE);
        assertThat(state.evaluateBreak("spawn", 200, 70, -105, "COBBLESTONE", false))
                .isEqualTo(MineSessionState.BreakDecision.PROTECTED_BLOCK);
        assertThat(state.evaluateBreak("spawn", 200, 70, -105, "COBBLESTONE", true))
                .isEqualTo(MineSessionState.BreakDecision.OUTSIDE_MINE);
        assertThat(state.evaluateBreak("world", 200, 70, -105, "COBBLESTONE", false))
                .isEqualTo(MineSessionState.BreakDecision.OUTSIDE_MINE);
    }

    @Test
    void ticksTierCountdownAndTracksRegeneratingCount() {
        MineSessionState state = new MineSessionState(sampleRules());

        state.incrementRegenerating();
        state.incrementRegenerating();
        assertThat(state.regeneratingCount()).isEqualTo(2);
        state.decrementRegenerating();
        assertThat(state.regeneratingCount()).isEqualTo(1);

        for (int i = 0; i < 299; i++) {
            assertThat(state.tickSecond()).isFalse();
        }
        assertThat(state.formattedTimeRemaining()).isEqualTo("00:01");
        assertThat(state.tickSecond()).isTrue();

        MineTier forced = state.ruleSet().findTier("mythic").orElseThrow();
        state.rotateTier(forced, new Random(42));
        assertThat(state.currentTier()).contains(forced);
        assertThat(state.formattedTimeRemaining()).isEqualTo("05:00");
    }

    @Test
    void calculatesSellSummaryCorrectly() {
        SellCalculator.SellSummary summary = SellCalculator.calculate(
                Map.of("coal", 10, "DIAMOND", 2, "DIRT", 64),
                sampleRules().sellPrices()
        );

        assertThat(summary.hasItems()).isTrue();
        assertThat(summary.itemCount()).isEqualTo(12);
        assertThat(summary.totalMoney()).isEqualTo(230.0);
        assertThat(SellCalculator.calculate(Map.of("DIRT", 10), sampleRules().sellPrices()).hasItems()).isFalse();
    }
}
