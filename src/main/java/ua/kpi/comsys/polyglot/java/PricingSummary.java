package ua.kpi.comsys.polyglot.java;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;

public record PricingSummary(int processedCount, BigDecimal totalCatalogValue, List<String> categories) {
    public PricingSummary {
        if (processedCount < 0) {
            throw new IllegalArgumentException("processedCount must not be negative");
        }
        Objects.requireNonNull(totalCatalogValue, "totalCatalogValue must not be null");
        Objects.requireNonNull(categories, "categories must not be null");
        categories = List.copyOf(categories);
    }
}
