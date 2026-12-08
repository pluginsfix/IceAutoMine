package pluginsfix.iceautomine.domain;

import java.util.Locale;
import java.util.Map;

public final class SellCalculator {

    public record SellSummary(int itemCount, double totalMoney) {
        public boolean hasItems() {
            return itemCount > 0 && totalMoney > 0.0;
        }
    }

    private SellCalculator() {
    }

    public static SellSummary calculate(Map<String, Integer> inventoryCounts, Map<String, Double> prices) {
        if (inventoryCounts == null || inventoryCounts.isEmpty() || prices == null || prices.isEmpty()) {
            return new SellSummary(0, 0.0);
        }
        int count = 0;
        double total = 0.0;
        for (Map.Entry<String, Integer> entry : inventoryCounts.entrySet()) {
            String key = entry.getKey();
            Integer amount = entry.getValue();
            if (key == null || amount == null || amount <= 0) {
                continue;
            }
            Double unitPrice = prices.get(key.trim().toUpperCase(Locale.ROOT));
            if (unitPrice != null && unitPrice > 0.0) {
                count += amount;
                total += unitPrice * amount;
            }
        }
        return new SellSummary(count, total);
    }
}
