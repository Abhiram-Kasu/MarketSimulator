package marketsim.core



// ─── Observer Pattern ──────────────────────────────────────────────────────
//
//  The Market publishes typed MarketEvents to a MarketEventBus.
//  Observers register against the bus and are notified without any coupling
//  to the core simulation engine.
//
//  UI, logging, and metrics components all implement MarketObserver and
//  subscribe to the bus independently.

// ─── Event Hierarchy ───────────────────────────────────────────────────────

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

// ─── Observer Interface ────────────────────────────────────────────────────

interface MarketObserver {
    fun onEvent(event: MarketEvent)
}

// ─── Event Bus ─────────────────────────────────────────────────────────────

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

// ─── Built-in Observers ────────────────────────────────────────────────────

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
class LoggingObserver(private val verbose: Boolean = false) : MarketObserver {
    override fun onEvent(event: MarketEvent) {
        when (event) {
            is MarketEvent.TradeExecuted  ->
                println("[T${event.tick}] TRADE  qty=${event.trade.quantity} @ ${event.trade.price}")
            is MarketEvent.StateChanged   ->
                println("[T${event.tick}] STATE  ${event.previous} → ${event.next}")
            is MarketEvent.TickCompleted  ->
                if (verbose) println("[T${event.metrics.tick}] TICK   vol=${event.metrics.volumeThisTick} lastPx=${event.metrics.lastPrice}")
            is MarketEvent.SimulationEnded ->
                println("SIMULATION ENDED  totalTrades=${event.totalTrades}  finalTick=${event.finalTick}")
            else -> if (verbose) println(event)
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
