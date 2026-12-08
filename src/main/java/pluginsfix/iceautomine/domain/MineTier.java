package pluginsfix.iceautomine.domain;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

public record MineTier(
        String id,
        String displayName,
        double weight,
        Map<String, Double> blockWeights
) {
    public MineTier {
        id = id == null ? "" : id.trim().toLowerCase(Locale.ROOT);
        displayName = displayName == null ? "" : displayName;
        weight = Math.max(0.0, weight);
        Map<String, Double> normalized = new LinkedHashMap<>();
        if (blockWeights != null) {
            for (Map.Entry<String, Double> entry : blockWeights.entrySet()) {
                if (entry.getKey() != null && entry.getValue() != null && entry.getValue() > 0.0) {
                    String key = entry.getKey().trim().toUpperCase(Locale.ROOT);
                    if (!key.isEmpty()) {
                        normalized.put(key, entry.getValue());
                    }
                }
            }
        }
        blockWeights = Collections.unmodifiableMap(normalized);
    }
}
