package ua.kpi.comsys.polyglot

import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import ua.kpi.comsys.polyglot.java.JavaProductRepository
import ua.kpi.comsys.polyglot.java.ProductBatchQuery
import ua.kpi.comsys.polyglot.kotlin.ProductCatalogOptimizer
import java.math.BigDecimal

class ProductCatalogOptimizerTest {

    @Test
    fun calculateBatchValueAggregatesKnownAndFallbackPrices() = runBlocking {
        val optimizer = ProductCatalogOptimizer.create(JavaProductRepository())
        val query = ProductBatchQuery(listOf(1L, 4L, 777L), "HARDWARE")

        val summary = optimizer.calculateBatchValue(query, BigDecimal("30.00"))

        assertEquals(3, summary.processedCount())
        assertEquals(0, BigDecimal("720.00").compareTo(summary.totalCatalogValue()))
        assertEquals(listOf("HARDWARE"), summary.categories())
    }

    @Test
    fun calculateBatchValueRejectsNonPositiveDefaultPrice() {
        val optimizer = ProductCatalogOptimizer.create(JavaProductRepository())
        val query = ProductBatchQuery(listOf(1L), "HARDWARE")

        assertThrows(IllegalArgumentException::class.java) {
            runBlocking {
                optimizer.calculateBatchValue(query, BigDecimal.ZERO)
            }
        }
    }
}
