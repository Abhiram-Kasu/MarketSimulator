package marketsim.core

// ─── Strategy Pattern ──────────────────────────────────────────────────────
//
//  Two strategy axes:
//    1. PricingStrategy  — determines the execution price for a matched pair
//    2. ClearingStrategy — determines which orders match each other
//
//  The Market holds references to both and delegates all algorithm decisions
//  to them, keeping the market engine itself policy-agnostic.

// ─── Pricing Strategy ──────────────────────────────────────────────────────

/**
 * Encapsulates how the execution price is computed from a matched buy/sell pair.
 */
interface PricingStrategy {
    fun determinePrice(buyOrder: Order, sellOrder: Order): Price
}

/** Always use the buyer's limit price. */
object BuyerPricingStrategy : PricingStrategy {
    override fun determinePrice(buyOrder: Order, sellOrder: Order): Price = buyOrder.price
}

/** Always use the seller's limit price. */
object SellerPricingStrategy : PricingStrategy {
    override fun determinePrice(buyOrder: Order, sellOrder: Order): Price = sellOrder.price
}

/** Midpoint between buyer and seller limit prices. */
object MidpointPricingStrategy : PricingStrategy {
    override fun determinePrice(buyOrder: Order, sellOrder: Order): Price = 
        (buyOrder.price + sellOrder.price) / 2.0
}

/**
 * Uniform price auction: all matched trades clear at the same equilibrium price,
 * defined as the price that maximises traded volume.
 *
 * [equilibriumPrice] is computed externally by the clearing strategy and injected here.
 */
class UniformAuctionPricingStrategy(private var equilibriumPrice: Price = 0.0) : PricingStrategy {
    fun setEquilibriumPrice(p: Price) { equilibriumPrice = p }
    override fun determinePrice(buyOrder: Order, sellOrder: Order): Price = equilibriumPrice
}

// ─── Clearing Strategy ─────────────────────────────────────────────────────

/**
 * Encapsulates how the order book is matched to produce a list of trades.
 */
interface ClearingStrategy {
    fun clear(
        buys: List<Order>,
        sells: List<Order>,
        pricing: PricingStrategy,
        tick: Tick,
    ): List<Trade>
}

/**
 * Continuous double auction (CDA): orders are matched immediately when a
 * crossing pair exists. Buys are sorted descending by price; sells ascending.
 * Partial fills are supported.
 */
object ContinuousDoubleAuctionStrategy : ClearingStrategy {

    override fun clear(
        buys: List<Order>,
        sells: List<Order>,
        pricing: PricingStrategy,
        tick: Tick,
    ): List<Trade> {
        val sortedBuys  = buys.filter  { it.status != OrderStatus.FILLED && it.status != OrderStatus.CANCELLED }
                              .sortedByDescending { it.price }
                              .toMutableList()
        val sortedSells = sells.filter { it.status != OrderStatus.FILLED && it.status != OrderStatus.CANCELLED }
                               .sortedBy { it.price }
                               .toMutableList()

        val trades = mutableListOf<Trade>()
        var buyIndex = 0
        var sellIndex = 0

        while (buyIndex < sortedBuys.size && sellIndex < sortedSells.size) {
            val buy  = sortedBuys[buyIndex]
            val sell = sortedSells[sellIndex]

            if (buy.price < sell.price) break           // no crossing — done

            val execPrice = pricing.determinePrice(buy, sell)
            val execQty   = minOf(buy.remainingQty, sell.remainingQty)

            trades += Trade(
                buyOrderId    = buy.id,
                sellOrderId   = sell.id,
                buyerAgentId  = buy.agentId,
                sellerAgentId = sell.agentId,
                price         = execPrice,
                quantity      = execQty,
                tick          = tick,
            )

            buy.remainingQty  -= execQty
            sell.remainingQty -= execQty

            buy.status  = if (buy.remainingQty  == 0) OrderStatus.FILLED else OrderStatus.PARTIALLY_FILLED
            sell.status = if (sell.remainingQty == 0) OrderStatus.FILLED else OrderStatus.PARTIALLY_FILLED

            if (buy.remainingQty  == 0) buyIndex++
            if (sell.remainingQty == 0) sellIndex++
        }

        return trades
    }
}

/**
 * Batch/call auction: collects all orders and clears at the single price that
 * maximises traded volume at the end of the tick.
 */
object CallAuctionStrategy : ClearingStrategy {

    override fun clear(
        buys: List<Order>,
        sells: List<Order>,
        pricing: PricingStrategy,
        tick: Tick,
    ): List<Trade> {
        val equilibrium = findEquilibriumPrice(buys, sells)
            ?: return emptyList()

        // Inject equilibrium into a uniform pricing strategy if applicable
        if (pricing is UniformAuctionPricingStrategy) pricing.setEquilibriumPrice(equilibrium)

        val eligibleBuys  = buys.filter  { it.price >= equilibrium }
                                .sortedByDescending { it.price }
                                .toMutableList()
        val eligibleSells = sells.filter { it.price <= equilibrium }
                                 .sortedBy { it.price }
                                 .toMutableList()

        // Delegate actual matching to CDA logic at the determined price
        return ContinuousDoubleAuctionStrategy.clear(eligibleBuys, eligibleSells, pricing, tick)
    }

    /** Returns the price p that maximises min(cumBuyQty(p), cumSellQty(p)). */
    private fun findEquilibriumPrice(buys: List<Order>, sells: List<Order>): Price? {
        val candidatePrices = (buys.map { it.price } + sells.map { it.price }).distinct().sorted()
        var bestPrice: Price? = null
        var bestVolume = 0

        for (p in candidatePrices) {
            val buyVol  = buys.filter  { it.price >= p }.sumOf { it.remainingQty }
            val sellVol = sells.filter { it.price <= p }.sumOf { it.remainingQty }
            val vol = minOf(buyVol, sellVol)
            if (vol > bestVolume) { bestVolume = vol; bestPrice = p }
        }
        return bestPrice
    }
}
