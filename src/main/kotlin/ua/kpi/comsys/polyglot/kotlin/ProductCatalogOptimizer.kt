package ua.kpi.comsys.polyglot.kotlin

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.future.future
import ua.kpi.comsys.polyglot.java.JavaProductRepository
import ua.kpi.comsys.polyglot.java.PricingSummary
import ua.kpi.comsys.polyglot.java.ProductBatchQuery
import java.math.BigDecimal
import java.util.concurrent.CompletableFuture
import java.util.concurrent.Executors

class ProductCatalogOptimizer(
    private val repository: JavaProductRepository
) {
    private val loomDispatcher = Executors.newVirtualThreadPerTaskExecutor().asCoroutineDispatcher()

    companion object {
        @JvmStatic
        fun create(repository: JavaProductRepository): ProductCatalogOptimizer =
            ProductCatalogOptimizer(repository)
    }

    suspend fun calculateBatchValue(
        query: ProductBatchQuery,
        defaultPrice: BigDecimal
    ): PricingSummary {
        require(defaultPrice > BigDecimal.ZERO) { "defaultPrice must be greater than zero" }
        return coroutineScope {
            val prices = query.productIds().map { id ->
                async(loomDispatcher) {
                    repository.findBasePrice(id) ?: defaultPrice
                }
            }.awaitAll()
            val sum = prices.fold(BigDecimal.ZERO, BigDecimal::add)
            PricingSummary(prices.size, sum, listOf(query.categoryFilter()))
        }
    }

    @JvmOverloads
    @Throws(IllegalArgumentException::class)
    fun calculateBatchValueAsync(
        productIds: List<Long>,
        defaultPrice: BigDecimal = BigDecimal.TEN,
        categoryFilter: String = "GENERAL"
    ): CompletableFuture<PricingSummary> {
        require(defaultPrice > BigDecimal.ZERO) { "defaultPrice must be greater than zero" }
        val query = ProductBatchQuery(productIds, categoryFilter)
        return CoroutineScope(loomDispatcher).future {
            calculateBatchValue(query, defaultPrice)
        }
    }
}
