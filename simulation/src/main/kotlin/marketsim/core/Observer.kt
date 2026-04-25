package marketsim.core


sealed class MarketEvent {

    /** Emitted when the market transitions to a new lifecycle state. */
    data class StateChanged(
        val previous: MarketLifecycle,
        val next: MarketLifecycle,
        val tick: Tick,
    ) : MarketEvent()

    /** Emitted when a new order is submitted to the order book. */
    data class OrderSubmitted(val order: Order, val tick: Tick) : MarketEvent()

    /** Emitted when an order is cancelled before full execution. */
    data class OrderCancelled(val order: Order, val tick: Tick) : MarketEvent()

    /** Emitted for every trade that is executed. */
    data class TradeExecuted(val trade: Trade, val tick: Tick) : MarketEvent()

    /** Emitted once per tick after all clearing is complete. */
    data class TickCompleted(val metrics: MarketMetrics) : MarketEvent()

    /** Emitted when the simulation finishes all ticks. */
    data class SimulationEnded(val totalTrades: Int, val finalTick: Tick) : MarketEvent()
}

interface MarketObserver {
    fun onEvent(event: MarketEvent)
}


class MarketEventBus {
    private val observers = mutableListOf<MarketObserver>()

    fun subscribe(observer: MarketObserver) {
        observers += observer
    }

    fun unsubscribe(observer: MarketObserver) {
        observers -= observer
    }

    fun publish(event: MarketEvent) {
        observers.forEach { it.onEvent(event) }
    }
}

/**
 * Accumulates a complete history of market metrics, one entry per tick.
 * Used by the UI layer to render charts.
 */
class MetricsObserver : MarketObserver {
    private val _history = mutableListOf<MarketMetrics>()
    val history: List<MarketMetrics> get() = _history.toList()

    override fun onEvent(event: MarketEvent) {
        if (event is MarketEvent.TickCompleted) _history += event.metrics
    }
}

/**
 * Simple console logger. In production, replace the println calls with a
 * real logging framework (SLF4J, etc.).
 */
class LoggingObserver(private val verbose: Boolean = false, private val loggerCallback: (String) -> Unit) : MarketObserver {
    override fun onEvent(event: MarketEvent) {
        when (event) {
            is MarketEvent.TradeExecuted  ->
                loggerCallback("[T${event.tick}] TRADE  qty=${event.trade.quantity} @ ${event.trade.price}")
            is MarketEvent.StateChanged   ->
                loggerCallback("[T${event.tick}] STATE  ${event.previous} → ${event.next}")
            is MarketEvent.TickCompleted  ->
                if (verbose) loggerCallback("[T${event.metrics.tick}] TICK   vol=${event.metrics.volumeThisTick} lastPx=${event.metrics.lastPrice}")
            is MarketEvent.SimulationEnded ->
                loggerCallback("SIMULATION ENDED  totalTrades=${event.totalTrades}  finalTick=${event.finalTick}")
            else -> if (verbose) loggerCallback(event.toString())
        }
    }
}

/**
 * Collects every executed trade. Used by the persistence layer for batch writes.
 */
class TradeCollector : MarketObserver {
    private val _trades = mutableListOf<Trade>()
    val trades: List<Trade> get() = _trades.toList()

    override fun onEvent(event: MarketEvent) {
        if (event is MarketEvent.TradeExecuted) _trades += event.trade
    }
}
