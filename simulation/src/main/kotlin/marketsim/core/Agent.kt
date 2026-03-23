package marketsim.core

import kotlin.random.Random

// ─── Agent Abstraction ─────────────────────────────────────────────────────

/**
 * A market participant. Each tick the simulation calls [act], giving the agent
 * a read-only view of the current market and a callback to submit orders.
 */
abstract class Agent(val id: AgentId) {

    /** Called once per tick while the market is OPEN. */
    abstract fun act(snapshot: MarketSnapshot, submit: (Order) -> Unit)

    /** Called after each trade that involved this agent. */
    open fun onTradeConfirmation(trade: Trade) {}
}

/** Read-only view of market state exposed to agents each tick. */
data class MarketSnapshot(
    val tick: Tick,
    val lastPrice: Price?,
    val bestBid: Price?,
    val bestAsk: Price?,
    val priceHistory: List<Price>,
    val myOpenOrders: List<Order>,
)

// ─── Concrete Agent Implementations ───────────────────────────────────────

/**
 * Submits random buy orders within a configurable price band.
 * Useful as a baseline noise trader for stress-testing.
 */
class RandomBuyer(
    id: AgentId,
    private val minPrice: Price,
    private val maxPrice: Price,
    private val maxQty: Quantity,
    private val rng: Random = Random.Default,
) : Agent(id) {

    override fun act(snapshot: MarketSnapshot, submit: (Order) -> Unit) {
        val price = minPrice + rng.nextDouble() * (maxPrice - minPrice)
        val qty   = rng.nextInt(1, maxQty + 1)
        submit(
            Order(
                agentId  = id,
                side     = OrderSide.BUY,
                price    = price,
                quantity = qty,
                issuedAt = snapshot.tick,
            )
        )
    }
}

/**
 * Submits random sell orders within a configurable price band.
 */
class RandomSeller(
    id: AgentId,
    private val minPrice: Price,
    private val maxPrice: Price,
    private val maxQty: Quantity,
    private val rng: Random = Random.Default,
) : Agent(id) {

    override fun act(snapshot: MarketSnapshot, submit: (Order) -> Unit) {
        val price = minPrice + rng.nextDouble() * (maxPrice - minPrice)
        val qty   = rng.nextInt(1, maxQty + 1)
        submit(
            Order(
                agentId  = id,
                side     = OrderSide.SELL,
                price    = price,
                quantity = qty,
                issuedAt = snapshot.tick,
            )
        )
    }
}

/**
 * Trend-following agent: buys when price is rising, sells when falling.
 * Requires at least [windowSize] ticks of history before acting.
 */
class TrendFollower(
    id: AgentId,
    private val windowSize: Int = 5,
    private val orderQty: Quantity = 10,
) : Agent(id) {

    override fun act(snapshot: MarketSnapshot, submit: (Order) -> Unit) {
        val history = snapshot.priceHistory
        if (history.size < windowSize) return

        val recent   = history.takeLast(windowSize)
        val trend    = recent.last() - recent.first()
        val midPrice = recent.average()
        
        if (trend > 0) {
            submit(Order(agentId = id, side = OrderSide.BUY,  price = midPrice * 1.01, quantity = orderQty, issuedAt = snapshot.tick))
        } else if (trend < 0) {
            submit(Order(agentId = id, side = OrderSide.SELL, price = midPrice * 0.99, quantity = orderQty, issuedAt = snapshot.tick))
        }
    }
}

/**
 * Market maker: always posts a bid and an ask around the last known price,
 * earning the spread.
 */
class MarketMaker(
    id: AgentId,
    private val spread: Double = 0.02,      // 2% half-spread on each side
    private val orderQty: Quantity = 20,
    private val fallbackPrice: Price = 100.0,
) : Agent(id) {

    override fun act(snapshot: MarketSnapshot, submit: (Order) -> Unit) {
        val mid = snapshot.lastPrice ?: fallbackPrice
        submit(Order(agentId = id, side = OrderSide.BUY,  price = mid * (1 - spread), quantity = orderQty, issuedAt = snapshot.tick))
        submit(Order(agentId = id, side = OrderSide.SELL, price = mid * (1 + spread), quantity = orderQty, issuedAt = snapshot.tick))
    }
}

// ─── Factory Pattern ───────────────────────────────────────────────────────
//
//  AgentFactory decouples agent construction from the simulation engine.
//  The engine calls factory.create(spec) without knowing how agents are built.

sealed class AgentSpec {
    data class RandomBuyerSpec(
        val id: AgentId,
        val minPrice: Price,
        val maxPrice: Price,
        val maxQty: Quantity,
        val seed: Long? = null,
    ) : AgentSpec()

    data class RandomSellerSpec(
        val id: AgentId,
        val minPrice: Price,
        val maxPrice: Price,
        val maxQty: Quantity,
        val seed: Long? = null,
    ) : AgentSpec()

    data class TrendFollowerSpec(
        val id: AgentId,
        val windowSize: Int = 5,
        val orderQty: Quantity = 10,
    ) : AgentSpec()

    data class MarketMakerSpec(
        val id: AgentId,
        val spread: Double = 0.02,
        val orderQty: Quantity = 20,
        val fallbackPrice: Price = 100.0,
    ) : AgentSpec()
}

interface AgentFactory {
    fun create(spec: AgentSpec): Agent
}

/**
 * Default factory: constructs all built-in agent types from their specs.
 * Register custom agent types by extending this class and overriding [create].
 */
open class DefaultAgentFactory : AgentFactory {
    override fun create(spec: AgentSpec): Agent = when (spec) {
        is AgentSpec.RandomBuyerSpec  -> RandomBuyer(
            id       = spec.id,
            minPrice = spec.minPrice,
            maxPrice = spec.maxPrice,
            maxQty   = spec.maxQty,
            rng      = spec.seed?.let { Random(it) } ?: Random.Default,
        )
        is AgentSpec.RandomSellerSpec -> RandomSeller(
            id       = spec.id,
            minPrice = spec.minPrice,
            maxPrice = spec.maxPrice,
            maxQty   = spec.maxQty,
            rng      = spec.seed?.let { Random(it) } ?: Random.Default,
        )
        is AgentSpec.TrendFollowerSpec -> TrendFollower(
            id         = spec.id,
            windowSize = spec.windowSize,
            orderQty   = spec.orderQty,
        )
        is AgentSpec.MarketMakerSpec  -> MarketMaker(
            id            = spec.id,
            spread        = spec.spread,
            orderQty      = spec.orderQty,
            fallbackPrice = spec.fallbackPrice,
        )
    }
}
