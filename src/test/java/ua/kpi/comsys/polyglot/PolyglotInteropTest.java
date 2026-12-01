package ua.kpi.comsys.polyglot;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import ua.kpi.comsys.polyglot.java.JavaProductRepository;
import ua.kpi.comsys.polyglot.java.PricingSummary;
import ua.kpi.comsys.polyglot.java.ProductBatchQuery;
import ua.kpi.comsys.polyglot.kotlin.JavaProductRepositoryExtensionsKt;
import ua.kpi.comsys.polyglot.kotlin.ProductCatalogOptimizer;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PolyglotInteropTest {

    @Test
    void productBatchQueryRejectsNullArguments() {
        assertThrows(NullPointerException.class, () -> new ProductBatchQuery(null, "TECH"));
        assertThrows(NullPointerException.class, () -> new ProductBatchQuery(List.of(1L), null));
    }

    @Test
    void productBatchQueryRejectsEmptyIds() {
        assertThrows(IllegalArgumentException.class, () -> new ProductBatchQuery(List.of(), "TECH"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", " ", "\t", "\n"})
    void productBatchQueryRejectsBlankCategory(String blankCategory) {
        assertThrows(IllegalArgumentException.class, () -> new ProductBatchQuery(List.of(1L), blankCategory));
    }

    @Test
    void productBatchQueryMakesDefensiveCopy() {
        List<Long> mutableIds = new ArrayList<>(List.of(1L, 2L));
        ProductBatchQuery query = new ProductBatchQuery(mutableIds, "BOOKS");
        mutableIds.add(3L);
        assertEquals(List.of(1L, 2L), query.productIds());
        assertEquals("BOOKS", query.categoryFilter());
    }

    @Test
    void pricingSummaryValidatesArguments() {
        assertThrows(IllegalArgumentException.class, () -> new PricingSummary(-1, BigDecimal.ZERO, List.of()));
        assertThrows(NullPointerException.class, () -> new PricingSummary(1, null, List.of()));
        assertThrows(NullPointerException.class, () -> new PricingSummary(1, BigDecimal.ONE, null));

        PricingSummary summary = new PricingSummary(2, new BigDecimal("470.50"), List.of("GENERAL"));
        assertEquals(2, summary.processedCount());
        assertEquals(0, new BigDecimal("470.50").compareTo(summary.totalCatalogValue()));
        assertEquals(List.of("GENERAL"), summary.categories());
    }

    @Test
    void storeHeaderExtensionReturnsFormattedLocation() {
        JavaProductRepository repo = new JavaProductRepository();
        assertEquals("<< STORE: KPI-COMSYS-MAIN >>", JavaProductRepositoryExtensionsKt.storeHeader(repo));
    }

    @Test
    void calculateBatchValueAsyncSubstitutesDefaultPriceForUnknownProducts() {
        ProductCatalogOptimizer service = ProductCatalogOptimizer.create(new JavaProductRepository());

        PricingSummary singleUnknown = service
                .calculateBatchValueAsync(List.of(999L, 888L), new BigDecimal("25.50"))
                .join();
        assertEquals(2, singleUnknown.processedCount());
        assertEquals(0, new BigDecimal("51.00").compareTo(singleUnknown.totalCatalogValue()));
        assertEquals(List.of("GENERAL"), singleUnknown.categories());
    }

    @Test
    void calculateBatchValueAsyncSupportsAllJvmOverloads() {
        ProductCatalogOptimizer service = ProductCatalogOptimizer.create(new JavaProductRepository());

        PricingSummary oneArg = service.calculateBatchValueAsync(List.of(1L, 2L, 999L)).join();
        assertEquals(3, oneArg.processedCount());
        assertEquals(0, new BigDecimal("480.50").compareTo(oneArg.totalCatalogValue()));
        assertEquals(List.of("GENERAL"), oneArg.categories());

        PricingSummary twoArgs = service
                .calculateBatchValueAsync(List.of(1L, 999L), new BigDecimal("50.00"))
                .join();
        assertEquals(2, twoArgs.processedCount());
        assertEquals(0, new BigDecimal("200.00").compareTo(twoArgs.totalCatalogValue()));
        assertEquals(List.of("GENERAL"), twoArgs.categories());

        PricingSummary threeArgs = service
                .calculateBatchValueAsync(List.of(3L), new BigDecimal("10.00"), "ELECTRONICS")
                .join();
        assertEquals(1, threeArgs.processedCount());
        assertEquals(0, new BigDecimal("89.99").compareTo(threeArgs.totalCatalogValue()));
        assertEquals(List.of("ELECTRONICS"), threeArgs.categories());
    }

    @Test
    void calculateBatchValueAsyncValidatesArgumentsSynchronously() {
        ProductCatalogOptimizer service = ProductCatalogOptimizer.create(new JavaProductRepository());

        assertThrows(IllegalArgumentException.class,
                () -> service.calculateBatchValueAsync(List.of(1L), BigDecimal.ZERO));
        assertThrows(IllegalArgumentException.class,
                () -> service.calculateBatchValueAsync(List.of(1L), new BigDecimal("-5.00")));
        assertThrows(IllegalArgumentException.class,
                () -> service.calculateBatchValueAsync(List.of(), BigDecimal.TEN, "GENERAL"));
        assertThrows(IllegalArgumentException.class,
                () -> service.calculateBatchValueAsync(List.of(1L), BigDecimal.TEN, " "));
    }

    @Test
    void calculateBatchValueAsyncExecutesConcurrentlyOnVirtualThreads() {
        int taskCount = 5;
        CountDownLatch barrier = new CountDownLatch(taskCount);
        AtomicInteger virtualThreadCount = new AtomicInteger();

        JavaProductRepository trackingRepo = new JavaProductRepository() {
            @Override
            public BigDecimal findBasePrice(long productId) {
                if (Thread.currentThread().isVirtual()) {
                    virtualThreadCount.incrementAndGet();
                }
                barrier.countDown();
                try {
                    assertTrue(barrier.await(3, TimeUnit.SECONDS));
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    throw new IllegalStateException("Interrupted during barrier wait", e);
                }
                return new BigDecimal("10.00");
            }
        };

        ProductCatalogOptimizer service = ProductCatalogOptimizer.create(trackingRepo);
        PricingSummary summary = service
                .calculateBatchValueAsync(List.of(1L, 2L, 3L, 4L, 5L), BigDecimal.ONE, "PARALLEL")
                .join();

        assertEquals(taskCount, virtualThreadCount.get());
        assertEquals(taskCount, summary.processedCount());
        assertEquals(0, new BigDecimal("50.00").compareTo(summary.totalCatalogValue()));
    }

    @Test
    void calculateBatchValueAsyncRunsFasterThanSequentialExecution() {
        ProductCatalogOptimizer service = ProductCatalogOptimizer.create(new JavaProductRepository());
        long startNanos = System.nanoTime();
        PricingSummary summary = service
                .calculateBatchValueAsync(List.of(1L, 2L, 3L, 4L, 1L, 2L))
                .join();
        long elapsedMillis = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startNanos);

        assertEquals(6, summary.processedCount());
        assertEquals(0, new BigDecimal("1570.99").compareTo(summary.totalCatalogValue()));
        assertTrue(elapsedMillis < 800L, "Expected parallel execution under 800 ms, took " + elapsedMillis);
    }
}
