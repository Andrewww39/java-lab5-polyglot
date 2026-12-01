package ua.kpi.comsys.polyglot.java;

import java.util.List;
import java.util.Objects;

public record ProductBatchQuery(List<Long> productIds, String categoryFilter) {
    public ProductBatchQuery {
        Objects.requireNonNull(productIds, "productIds must not be null");
        Objects.requireNonNull(categoryFilter, "categoryFilter must not be null");
        if (productIds.isEmpty()) {
            throw new IllegalArgumentException("productIds must not be empty");
        }
        if (categoryFilter.isBlank()) {
            throw new IllegalArgumentException("categoryFilter must not be blank");
        }
        productIds = List.copyOf(productIds);
    }
}
