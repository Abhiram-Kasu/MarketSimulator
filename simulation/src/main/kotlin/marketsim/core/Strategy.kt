package marketsim.core
import kotlin.time.ExperimentalTime
interface PricingStrategy {
    fun determinePrice(buyOrder: Order, sellOrder: Order): Price
}
object BuyerPricingStrategy : PricingStrategy {
    override fun determinePrice(buyOrder: Order, sellOrder: Order): Price = buyOrder.price
}
object SellerPricingStrategy : PricingStrategy {
    override fun determinePrice(buyOrder: Order, sellOrder: Order): Price = sellOrder.price
}
object MidpointPricingStrategy : PricingStrategy {
    override fun determinePrice(buyOrder: Order, sellOrder: Order): Price =
        (buyOrder.price + sellOrder.price) / 2.0
}
class UniformAuctionPricingStrategy(private var equilibriumPrice: Price = 0.0) : PricingStrategy {
    fun setEquilibriumPrice(p: Price) { equilibriumPrice = p }
    override fun determinePrice(buyOrder: Order, sellOrder: Order): Price = equilibriumPrice
}
interface ClearingStrategy {
    fun clear(
        buys: List<Order>,
        sells: List<Order>,
        pricing: PricingStrategy,
        tick: Tick,
    ): List<Trade>
}
object ContinuousDoubleAuctionStrategy : ClearingStrategy {
    @OptIn(ExperimentalTime::class)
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
            if (buy.price < sell.price) break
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
object CallAuctionStrategy : ClearingStrategy {
    override fun clear(
        buys: List<Order>,
        sells: List<Order>,
        pricing: PricingStrategy,
        tick: Tick,
    ): List<Trade> {
        val equilibrium = findEquilibriumPrice(buys, sells)
            ?: return emptyList()
        if (pricing is UniformAuctionPricingStrategy) pricing.setEquilibriumPrice(equilibrium)
        val eligibleBuys  = buys.filter  { it.price >= equilibrium }
                                .sortedByDescending { it.price }
                                .toMutableList()
        val eligibleSells = sells.filter { it.price <= equilibrium }
                                 .sortedBy { it.price }
                                 .toMutableList()
        return ContinuousDoubleAuctionStrategy.clear(eligibleBuys, eligibleSells, pricing, tick)
    }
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
