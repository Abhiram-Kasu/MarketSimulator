package marketsim.core

// ─── Order Book ────────────────────────────────────────────────────────────

class OrderBook {
    private val _buys  = mutableListOf<Order>()
    private val _sells = mutableListOf<Order>()

    val buys:  List<Order> get() = _buys.toList()
    val sells: List<Order> get() = _sells.toList()

    val bestBid: Price? get() = _buys.filter  { it.status == OrderStatus.PENDING || it.status == OrderStatus.PARTIALLY_FILLED }
                                     .maxOfOrNull { it.price }
    val bestAsk: Price? get() = _sells.filter { it.status == OrderStatus.PENDING || it.status == OrderStatus.PARTIALLY_FILLED }
                                      .minOfOrNull { it.price }

    val openOrderCount: Int get() = (_buys + _sells).count {
        it.status == OrderStatus.PENDING || it.status == OrderStatus.PARTIALLY_FILLED
    }

    fun add(order: Order) = when (order.side) {
        OrderSide.BUY  -> _buys  += order
        OrderSide.SELL -> _sells += order
    }

    fun cancel(orderId: OrderId): Boolean {
        val order = (_buys + _sells).find { it.id == orderId } ?: return false
        if (order.status == OrderStatus.PENDING || order.status == OrderStatus.PARTIALLY_FILLED) {
            order.status = OrderStatus.CANCELLED
            return true
        }
        return false
    }

    fun cancelAllPending() {
        (_buys + _sells).forEach { order ->
            if (order.status == OrderStatus.PENDING || order.status == OrderStatus.PARTIALLY_FILLED)
                order.status = OrderStatus.CANCELLED
        }
    }

    /** Removes fully settled (filled/cancelled) orders older than [age] ticks. */
    fun pruneSettled(currentTick: Tick, age: Tick = 10) {
        val cutoff = currentTick - age
        _buys.removeAll  { it.issuedAt < cutoff && it.status in listOf(OrderStatus.FILLED, OrderStatus.CANCELLED) }
        _sells.removeAll { it.issuedAt < cutoff && it.status in listOf(OrderStatus.FILLED, OrderStatus.CANCELLED) }
    }

    fun snapshotFor(agentId: AgentId): List<Order> =
        (_buys + _sells).filter {
            it.agentId == agentId &&
            (it.status == OrderStatus.PENDING || it.status == OrderStatus.PARTIALLY_FILLED)
        }
}

// ─── Market ────────────────────────────────────────────────────────────────
//
//  The Market is the central aggregate. It owns:
//    • The order book
//    • Its current MarketState (State pattern)
//    • References to the pluggable strategies (Strategy pattern)
//    • The event bus (Observer pattern)
//
//  It does NOT instantiate agents — that is the Simulation's job via the factory.

class Market(
    val pricingStrategy:  PricingStrategy,
    val clearingStrategy: ClearingStrategy,
    val bus: MarketEventBus = MarketEventBus(),
) {
    val orderBook = OrderBook()

    // ── Mutable state (package-private via internal) ──
    internal var currentState: MarketState = ClosedState
    internal var currentTick: Tick = 0
    internal var currentTickVolume: Quantity = 0
    internal val allTrades: MutableList<Trade> = mutableListOf()
    internal val priceHistory: MutableList<Price> = mutableListOf()

    val lifecycle: MarketLifecycle get() = currentState.lifecycle
    val lastPrice: Price?          get() = priceHistory.lastOrNull()
    val totalVolume: Quantity       get() = allTrades.sumOf { it.quantity }

    // ── State transitions ─────────────────────────────────────────────────

    internal fun transition(next: MarketState) {
        val prev = currentState
        currentState.onExit(this)
        currentState = next
        currentState.onEnter(this)
        bus.publish(MarketEvent.StateChanged(previous = prev.lifecycle, next = next.lifecycle, tick = currentTick))
    }

    // ── Public API (delegates to state) ───────────────────────────────────

    fun open(): Result<Unit>                  = currentState.open(this)
    fun submitOrder(order: Order): Result<Unit> = currentState.submitOrder(this, order)
    fun beginClearing(): Result<List<Trade>>  = currentState.beginClearing(this)

    fun cancelOrder(orderId: OrderId): Boolean {
        val cancelled = orderBook.cancel(orderId)
        if (cancelled) {
            val order = (orderBook.buys + orderBook.sells).find { it.id == orderId }
            order?.let { bus.publish(MarketEvent.OrderCancelled(it, currentTick)) }
        }
        return cancelled
    }

    // ── Metrics builder (called by SettledState.onEnter) ──────────────────

    internal fun buildMetrics(): MarketMetrics {
        val bid = orderBook.bestBid
        val ask = orderBook.bestAsk
        return MarketMetrics(
            tick             = currentTick,
            lastPrice        = lastPrice,
            bidAskSpread     = if (bid != null && ask != null) ask - bid else null,
            volumeThisTick   = currentTickVolume,
            cumulativeVolume = totalVolume,
            priceHistory     = priceHistory.toList(),
            openOrders       = orderBook.openOrderCount,
        )
    }
}
