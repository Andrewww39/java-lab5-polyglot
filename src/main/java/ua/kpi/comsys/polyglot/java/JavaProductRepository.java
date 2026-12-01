package ua.kpi.comsys.polyglot.java;

import org.jspecify.annotations.Nullable;

import java.math.BigDecimal;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

public class JavaProductRepository {
    private final Map<Long, BigDecimal> prices;

    public JavaProductRepository() {
        this.prices = Map.of(
                1L, new BigDecimal("150.00"),
                2L, new BigDecimal("320.50"),
                3L, new BigDecimal("89.99"),
                4L, new BigDecimal("540.00")
        );
    }

    public @Nullable BigDecimal findBasePrice(long productId) {
        try {
            Thread.sleep(ThreadLocalRandom.current().nextLong(150L, 251L));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Price lookup interrupted", e);
        }
        return prices.get(productId);
    }

    public String getStoreLocation() {
        return "KPI-COMSYS-MAIN";
    }
}
