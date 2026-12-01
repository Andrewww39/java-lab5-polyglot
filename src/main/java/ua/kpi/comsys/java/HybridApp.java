package ua.kpi.comsys.java;

import ua.kpi.comsys.polyglot.java.JavaProductRepository;
import ua.kpi.comsys.polyglot.java.PricingSummary;
import ua.kpi.comsys.polyglot.kotlin.JavaProductRepositoryExtensionsKt;
import ua.kpi.comsys.polyglot.kotlin.ProductCatalogOptimizer;

import java.util.List;
import java.util.concurrent.CompletableFuture;

public class HybridApp {
    public static void main(String[] args) {
        System.out.println("=== Java 25 - Kotlin Polyglot Interop Application ===");
        JavaProductRepository repo = new JavaProductRepository();
        System.out.println(JavaProductRepositoryExtensionsKt.storeHeader(repo));
        ProductCatalogOptimizer service = ProductCatalogOptimizer.create(repo);
        CompletableFuture<PricingSummary> future = service.calculateBatchValueAsync(List.of(1L, 2L, 999L));
        PricingSummary summary = future.join();
        System.out.println(summary);
    }
}
