package marketsim.core
enum class MarketLifecycle { CLOSED, OPEN, CLEARING, SETTLED }
sealed interface MarketState {
    val lifecycle: MarketLifecycle
    fun onEnter(market: Market) {}
    fun onExit(market: Market) {}
    fun submitOrder(market: Market, order: Order): Result<Unit> =
        Result.failure(IllegalStateException("Order submission not allowed in $lifecycle state"))
    fun beginClearing(market: Market): Result<List<Trade>> =
        Result.failure(IllegalStateException("Clearing not allowed in $lifecycle state"))
    fun settle(market: Market): Result<Unit> =
        Result.failure(IllegalStateException("Settlement not allowed in $lifecycle state"))
    fun open(market: Market): Result<Unit> =
        Result.failure(IllegalStateException("Cannot open from $lifecycle state"))
}
object ClosedState : MarketState {
    override val lifecycle = MarketLifecycle.CLOSED
    override fun onEnter(market: Market) {
        market.orderBook.cancelAllPending()
    }
    override fun open(market: Market): Result<Unit> {
        market.transition(OpenState)
        return Result.success(Unit)
    }
}
object OpenState : MarketState {
    override val lifecycle = MarketLifecycle.OPEN
    override fun onEnter(market: Market) {
        market.currentTickVolume = 0
    }
    override fun submitOrder(market: Market, order: Order): Result<Unit> {
        market.orderBook.add(order)
        market.bus.publish(MarketEvent.OrderSubmitted(order, market.currentTick))
        return Result.success(Unit)
    }
    override fun beginClearing(market: Market): Result<List<Trade>> {
        market.transition(ClearingState)
        return ClearingState.beginClearing(market)
    }
}
object ClearingState : MarketState {
    override val lifecycle = MarketLifecycle.CLEARING
    override fun beginClearing(market: Market): Result<List<Trade>> {
        val trades = market.clearingStrategy.clear(
            buys    = market.orderBook.buys,
            sells   = market.orderBook.sells,
            pricing = market.pricingStrategy,
            tick    = market.currentTick,
        )
        trades.forEach { trade ->
            market.allTrades += trade
            market.currentTickVolume += trade.quantity
            market.priceHistory       += trade.price
            market.bus.publish(MarketEvent.TradeExecuted(trade, market.currentTick))
        }
        settle(market)
        return Result.success(trades)
    }
    override fun settle(market: Market): Result<Unit> {
        market.transition(SettledState)
        return Result.success(Unit)
    }
}
object SettledState : MarketState {
    override val lifecycle = MarketLifecycle.SETTLED
    override fun onEnter(market: Market) {
        val metrics = market.buildMetrics()
        market.bus.publish(MarketEvent.TickCompleted(metrics))
    }
    override fun open(market: Market): Result<Unit> {
        market.transition(ClosedState)
        return ClosedState.open(market)
    }
}
