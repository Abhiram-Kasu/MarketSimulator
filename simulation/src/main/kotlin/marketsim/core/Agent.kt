package marketsim.core
import kotlin.random.Random
abstract class Agent(val id: AgentId) {
    abstract fun act(snapshot: MarketSnapshot, submit: (Order) -> Unit)
    open fun onTradeConfirmation(trade: Trade) {}
}
data class MarketSnapshot(
    val tick: Tick,
    val lastPrice: Price?,
    val bestBid: Price?,
    val bestAsk: Price?,
    val priceHistory: List<Price>,
    val myOpenOrders: List<Order>,
)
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
class MarketMaker(
    id: AgentId,
    private val spread: Double = 0.02,
    private val orderQty: Quantity = 20,
    private val fallbackPrice: Price = 100.0,
) : Agent(id) {
    override fun act(snapshot: MarketSnapshot, submit: (Order) -> Unit) {
        val mid = snapshot.lastPrice ?: fallbackPrice
        submit(Order(agentId = id, side = OrderSide.BUY,  price = mid * (1 - spread), quantity = orderQty, issuedAt = snapshot.tick))
        submit(Order(agentId = id, side = OrderSide.SELL, price = mid * (1 + spread), quantity = orderQty, issuedAt = snapshot.tick))
    }
}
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
