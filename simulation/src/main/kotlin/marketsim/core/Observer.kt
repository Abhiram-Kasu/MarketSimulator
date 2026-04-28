package marketsim.core
sealed class MarketEvent {
    data class StateChanged(
        val previous: MarketLifecycle,
        val next: MarketLifecycle,
        val tick: Tick,
    ) : MarketEvent()
    data class OrderSubmitted(val order: Order, val tick: Tick) : MarketEvent()
    data class OrderCancelled(val order: Order, val tick: Tick) : MarketEvent()
    data class TradeExecuted(val trade: Trade, val tick: Tick) : MarketEvent()
    data class TickCompleted(val metrics: MarketMetrics) : MarketEvent()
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
class MetricsObserver : MarketObserver {
    private val _history = mutableListOf<MarketMetrics>()
    val history: List<MarketMetrics> get() = _history.toList()
    override fun onEvent(event: MarketEvent) {
        if (event is MarketEvent.TickCompleted) _history += event.metrics
    }
}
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
class TradeCollector : MarketObserver {
    private val _trades = mutableListOf<Trade>()
    val trades: List<Trade> get() = _trades.toList()
    override fun onEvent(event: MarketEvent) {
        if (event is MarketEvent.TradeExecuted) _trades += event.trade
    }
}
