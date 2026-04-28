package marketsim.core
data class SimulationConfig(
    val totalTicks: Int,
    val agentSpecs: List<AgentSpec>,
    val pricingStrategy: PricingStrategy   = MidpointPricingStrategy,
    val clearingStrategy: ClearingStrategy = ContinuousDoubleAuctionStrategy,
    val orderBookPruneAge: Tick            = 20,
    val agentFactory: AgentFactory         = DefaultAgentFactory(),
)
class Simulation(private val config: SimulationConfig) {
    val market: Market = Market(
        pricingStrategy  = config.pricingStrategy,
        clearingStrategy = config.clearingStrategy,
    )
    val bus: MarketEventBus get() = market.bus
    private val agents: List<Agent> = config.agentSpecs.map { config.agentFactory.create(it) }
    fun addObserver(observer: MarketObserver): Simulation {
        bus.subscribe(observer)
        return this
    }
    fun run(): SimulationResult {
        repeat(config.totalTicks) { tickIndex ->
            market.currentTick = tickIndex + 1
            runTick()
        }
        val totalTrades = market.allTrades.size
        bus.publish(MarketEvent.SimulationEnded(totalTrades, market.currentTick))
        return SimulationResult(
            trades       = market.allTrades.toList(),
            priceHistory = market.priceHistory.toList(),
            totalTicks   = config.totalTicks,
        )
    }
    private fun runTick() {
        market.open().getOrThrow()
        agents.forEach { agent ->
            val snapshot = buildSnapshot(agent)
            agent.act(snapshot) { order ->
                market.submitOrder(order).getOrElse {
                    println("[WARN] Agent ${agent.id} order rejected: ${it.message}")
                }
            }
        }
        market.beginClearing().getOrThrow()
        market.orderBook.pruneSettled(market.currentTick, config.orderBookPruneAge)
    }
    private fun buildSnapshot(agent: Agent): MarketSnapshot = MarketSnapshot(
        tick          = market.currentTick,
        lastPrice     = market.lastPrice,
        bestBid       = market.orderBook.bestBid,
        bestAsk       = market.orderBook.bestAsk,
        priceHistory  = market.priceHistory.toList(),
        myOpenOrders  = market.orderBook.snapshotFor(agent.id),
    )
}
data class SimulationResult(
    val trades: List<Trade>,
    val priceHistory: List<Price>,
    val totalTicks: Int,
) {
    val totalVolume: Quantity get() = trades.sumOf { it.quantity }
    val averagePrice: Price?  get() = if (priceHistory.isEmpty()) null else priceHistory.average()
    val priceRange: ClosedRange<Price>? get() =
        if (priceHistory.isEmpty()) null
        else priceHistory.min()..priceHistory.max()
}
