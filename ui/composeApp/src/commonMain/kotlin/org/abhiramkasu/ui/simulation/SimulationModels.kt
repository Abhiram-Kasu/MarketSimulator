package org.abhiramkasu.ui.simulation

import marketsim.core.ClearingMode
import marketsim.core.PricingMode
import marketsim.core.SimulationUiConfig
import kotlin.math.max

data class SimulationFormState(
    val totalTicks: String = "120",
    val tickDelayMs: String = "120",
    val randomBuyers: String = "12",
    val randomSellers: String = "12",
    val trendFollowers: String = "4",
    val marketMakers: String = "3",
    val minPrice: String = "95.0",
    val maxPrice: String = "105.0",
    val maxQuantity: String = "25",
    val trendWindow: String = "5",
    val trendOrderQuantity: String = "8",
    val makerSpread: String = "0.02",
    val makerOrderQuantity: String = "15",
    val fallbackPrice: String = "100.0",
    val pricingMode: PricingMode = PricingMode.MIDPOINT,
    val clearingMode: ClearingMode = ClearingMode.CONTINUOUS_DOUBLE_AUCTION,
)

data class ChartPoint(val tick: Int, val price: Double)


fun SimulationFormState.toConfigOrError(): Result<SimulationUiConfig> = runCatching {
    val parsedTotalTicks = parseInt(totalTicks, "Total ticks", min = 1)
    val parsedTickDelayMs = parseLong(tickDelayMs, "Tick delay", min = 0L)

    val parsedRandomBuyers = parseInt(randomBuyers, "Random buyers", min = 0)
    val parsedRandomSellers = parseInt(randomSellers, "Random sellers", min = 0)
    val parsedTrendFollowers = parseInt(trendFollowers, "Trend followers", min = 0)
    val parsedMarketMakers = parseInt(marketMakers, "Market makers", min = 0)

    val parsedMinPrice = parseDouble(minPrice, "Min price", min = 0.01)
    val parsedMaxPrice = parseDouble(maxPrice, "Max price", min = parsedMinPrice)
    val parsedMaxQty = parseInt(maxQuantity, "Max quantity", min = 1)

    val parsedTrendWindow = parseInt(trendWindow, "Trend window", min = 2)
    val parsedTrendOrderQty = parseInt(trendOrderQuantity, "Trend order quantity", min = 1)

    val parsedMakerSpread = parseDouble(makerSpread, "Maker spread", min = 0.0001)
    val parsedMakerOrderQty = parseInt(makerOrderQuantity, "Maker order quantity", min = 1)
    val parsedFallbackPrice = parseDouble(fallbackPrice, "Fallback price", min = 0.01)

    val agentCount = parsedRandomBuyers + parsedRandomSellers + parsedTrendFollowers + parsedMarketMakers
    require(agentCount > 0) { "At least one agent is required." }

    SimulationUiConfig(
        totalTicks = parsedTotalTicks,
        tickDelayMs = parsedTickDelayMs,
        randomBuyers = parsedRandomBuyers,
        randomSellers = parsedRandomSellers,
        trendFollowers = parsedTrendFollowers,
        marketMakers = parsedMarketMakers,
        minPrice = parsedMinPrice,
        maxPrice = max(parsedMaxPrice, parsedMinPrice),
        maxQuantity = parsedMaxQty,
        trendWindow = parsedTrendWindow,
        trendOrderQuantity = parsedTrendOrderQty,
        makerSpread = parsedMakerSpread,
        makerOrderQuantity = parsedMakerOrderQty,
        fallbackPrice = parsedFallbackPrice,
        pricingMode = pricingMode,
        clearingMode = clearingMode,
    )
}

private fun parseInt(raw: String, label: String, min: Int): Int {
    val value = raw.trim().toIntOrNull() ?: error("$label must be a valid integer.")
    require(value >= min) { "$label must be >= $min." }
    return value
}

private fun parseLong(raw: String, label: String, min: Long): Long {
    val value = raw.trim().toLongOrNull() ?: error("$label must be a valid integer.")
    require(value >= min) { "$label must be >= $min." }
    return value
}

private fun parseDouble(raw: String, label: String, min: Double): Double {
    val value = raw.trim().toDoubleOrNull() ?: error("$label must be a valid number.")
    require(value >= min) { "$label must be >= $min." }
    return value
}

