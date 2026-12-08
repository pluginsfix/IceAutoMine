package pluginsfix.iceautomine.hook;

import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.OfflinePlayer;
import pluginsfix.iceautomine.domain.MineSessionState;
import pluginsfix.iceautomine.domain.MineTier;
import pluginsfix.iceautomine.text.Messages;

import java.util.Objects;

public final class IceAutoMineExpansion extends PlaceholderExpansion {

    private final MineSessionState state;
    private final Messages messages;

    public IceAutoMineExpansion(MineSessionState state, Messages messages) {
        this.state = Objects.requireNonNull(state, "state");
        this.messages = Objects.requireNonNull(messages, "messages");
    }

    @Override
    public String getIdentifier() {
        return "iceautomine";
    }

    @Override
    public String getAuthor() {
        return "pluginsfix";
    }

    @Override
    public String getVersion() {
        return "2.0.0";
    }

    @Override
    public boolean persist() {
        return true;
    }

    @Override
    public String onRequest(OfflinePlayer player, String params) {
        if (params == null) {
            return null;
        }
        return switch (params.toLowerCase()) {
            case "tier" -> state.currentTier()
                    .map(MineTier::displayName)
                    .orElseGet(() -> messages.getRaw("empty-tier-placeholder"));
            case "next_tier" -> state.nextTier()
                    .map(MineTier::displayName)
                    .orElseGet(() -> messages.getRaw("empty-tier-placeholder"));
            case "time" -> state.formattedTimeRemaining();
            case "time_seconds" -> String.valueOf(state.secondsUntilTierChange());
            case "regenerating" -> String.valueOf(state.regeneratingCount());
            default -> null;
        };
    }
}
