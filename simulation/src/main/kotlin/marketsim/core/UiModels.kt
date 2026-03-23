package marketsim.core

enum class PricingMode(val label: String) {
    BUYER("Buyer"),
    SELLER("Seller"),
    MIDPOINT("Midpoint"),
    UNIFORM_AUCTION("Uniform Auction"),
}

enum class ClearingMode(val label: String) {
    CONTINUOUS_DOUBLE_AUCTION("Continuous Double Auction"),
    CALL_AUCTION("Call Auction"),
}

data class SimulationUiConfig(
    val totalTicks: Int,
    val tickDelayMs: Long,
    val randomBuyers: Int,
    val randomSellers: Int,
    val trendFollowers: Int,
    val marketMakers: Int,
    val minPrice: Double,
    val maxPrice: Double,
    val maxQuantity: Int,
    val trendWindow: Int,
    val trendOrderQuantity: Int,
    val makerSpread: Double,
    val makerOrderQuantity: Int,
    val fallbackPrice: Double,
    val pricingMode: PricingMode,
    val clearingMode: ClearingMode,
)

data class SimulationTickSnapshot(
    val tick: Int,
    val lifecycle: MarketLifecycle,
    val lastPrice: Double?,
    val bidAskSpread: Double?,
    val volumeThisTick: Int,
    val cumulativeVolume: Int,
    val openOrders: Int,
    val totalTrades: Int,
)

fun SimulationUiConfig.toSimulationConfig(): SimulationConfig {
    val pricing = when (pricingMode) {
        PricingMode.BUYER -> BuyerPricingStrategy
        PricingMode.SELLER -> SellerPricingStrategy
        PricingMode.MIDPOINT -> MidpointPricingStrategy
        PricingMode.UNIFORM_AUCTION -> UniformAuctionPricingStrategy()
    }

    val clearing = when (clearingMode) {
        ClearingMode.CONTINUOUS_DOUBLE_AUCTION -> ContinuousDoubleAuctionStrategy
        ClearingMode.CALL_AUCTION -> CallAuctionStrategy
    }

    return SimulationConfig(
        totalTicks = totalTicks,
        agentSpecs = toAgentSpecs(),
        pricingStrategy = pricing,
        clearingStrategy = clearing,
        orderBookPruneAge = 25,
    )
}

private fun SimulationUiConfig.toAgentSpecs(): List<AgentSpec> {
    val specs = mutableListOf<AgentSpec>()

    repeat(randomBuyers) { index ->
        specs += AgentSpec.RandomBuyerSpec(
            id = "rb-${index + 1}",
            minPrice = minPrice,
            maxPrice = maxPrice,
            maxQty = maxQuantity,
            seed = (index + 1).toLong(),
        )
    }

    repeat(randomSellers) { index ->
        specs += AgentSpec.RandomSellerSpec(
            id = "rs-${index + 1}",
            minPrice = minPrice,
            maxPrice = maxPrice,
            maxQty = maxQuantity,
            seed = (index + 500).toLong(),
        )
    }

    repeat(trendFollowers) { index ->
        specs += AgentSpec.TrendFollowerSpec(
            id = "tf-${index + 1}",
            windowSize = trendWindow,
            orderQty = trendOrderQuantity,
        )
    }

    repeat(marketMakers) { index ->
        specs += AgentSpec.MarketMakerSpec(
            id = "mm-${index + 1}",
            spread = makerSpread,
            orderQty = makerOrderQuantity,
            fallbackPrice = fallbackPrice,
        )
    }

    return specs
}

