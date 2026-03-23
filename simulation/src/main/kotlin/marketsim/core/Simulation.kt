package marketsim.core

// ─── Simulation Configuration ──────────────────────────────────────────────

data class SimulationConfig(
    val totalTicks: Int,
    val agentSpecs: List<AgentSpec>,
    val pricingStrategy: PricingStrategy   = MidpointPricingStrategy,
    val clearingStrategy: ClearingStrategy = ContinuousDoubleAuctionStrategy,
    val orderBookPruneAge: Tick            = 20,
    val agentFactory: AgentFactory         = DefaultAgentFactory(),
)

// ─── Simulation Engine ─────────────────────────────────────────────────────
//
//  Drives the market through [totalTicks] discrete time steps.
//  Each tick:
//    1. Open the market
//    2. Let every agent act (submit orders)
//    3. Begin clearing (match orders → trades)
//    4. Market auto-settles, emitting TickCompleted via the bus
//    5. Prune stale orders from the book
//
//  Callers wire up observers BEFORE calling run().

class Simulation(private val config: SimulationConfig) {

    val market: Market = Market(
        pricingStrategy  = config.pricingStrategy,
        clearingStrategy = config.clearingStrategy,
    )

    val bus: MarketEventBus get() = market.bus

    private val agents: List<Agent> = config.agentSpecs.map { config.agentFactory.create(it) }

    /**
     * Registers the [observer] with the event bus before the run begins.
     * Returns [this] for a fluent builder-style setup.
     */
    fun addObserver(observer: MarketObserver): Simulation {
        bus.subscribe(observer)
        return this
    }

    /**
     * Runs the full simulation synchronously.
     * Returns a summary of all trades executed.
     */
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
        // 1. Open
        market.open().getOrThrow()

        // 2. Agents act
        agents.forEach { agent ->
            val snapshot = buildSnapshot(agent)
            agent.act(snapshot) { order ->
                market.submitOrder(order).getOrElse {
                    // Log but don't crash — a single agent's bad order shouldn't halt the sim
                    System.err.println("[WARN] Agent ${agent.id} order rejected: ${it.message}")
                }
            }
        }

        // 3. Clear (state machine handles CLEARING → SETTLED internally)
        market.beginClearing().getOrThrow()

        // 4. Prune old orders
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

// ─── Simulation Result ─────────────────────────────────────────────────────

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
