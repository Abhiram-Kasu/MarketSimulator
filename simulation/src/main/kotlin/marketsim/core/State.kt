package marketsim.core


// ─── State Pattern ─────────────────────────────────────────────────────────
//
//  The market progresses through a fixed lifecycle each tick:
//
//    CLOSED ──► OPEN ──► CLEARING ──► SETTLED ──► CLOSED (next tick)
//
//  Each MarketState subclass encapsulates the behaviour legal in that state.
//  The Market delegates all lifecycle-dependent operations to its current
//  state object, eliminating scattered conditionals.

enum class MarketLifecycle { CLOSED, OPEN, CLEARING, SETTLED }


sealed interface MarketState {
    val lifecycle: MarketLifecycle

    /** Called once when the market transitions INTO this state. */
    fun onEnter(market: Market) {}

    /** Called once when the market transitions OUT OF this state. */
    fun onExit(market: Market) {}

    /** Agents call this to submit orders. Rejected when market is not OPEN. */
    fun submitOrder(market: Market, order: Order): Result<Unit> =
        Result.failure(IllegalStateException("Order submission not allowed in $lifecycle state"))

    /** Triggered by the simulation engine to advance from OPEN → CLEARING. */
    fun beginClearing(market: Market): Result<List<Trade>> =
        Result.failure(IllegalStateException("Clearing not allowed in $lifecycle state"))

    /** Triggered after clearing to advance to SETTLED. */
    fun settle(market: Market): Result<Unit> =
        Result.failure(IllegalStateException("Settlement not allowed in $lifecycle state"))

    /** Re-opens the market for the next tick. */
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
