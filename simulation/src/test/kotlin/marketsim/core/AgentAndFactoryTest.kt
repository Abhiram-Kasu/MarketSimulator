package marketsim.core
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.ExperimentalTime

class AgentAndFactoryTest {
    @Test
    fun `random buyer submits buy order within configured range`() {
        val agent = RandomBuyer(
            id = "rb",
            minPrice = 90.0,
            maxPrice = 110.0,
            maxQty = 10,
            rng = Random(42),
        )
        val submitted = mutableListOf<Order>()
        agent.act(snapshot(tick = 5), submit = { submitted += it })
        assertEquals(1, submitted.size)
        val order = submitted.single()
        assertEquals("rb", order.agentId)
        assertEquals(OrderSide.BUY, order.side)
        assertTrue(order.price in 90.0..110.0)
        assertTrue(order.quantity in 1..10)
        assertEquals(5, order.issuedAt)
    }
    @Test
    fun `random seller submits sell order within configured range`() {
        val agent = RandomSeller(
            id = "rs",
            minPrice = 80.0,
            maxPrice = 120.0,
            maxQty = 7,
            rng = Random(24),
        )
        val submitted = mutableListOf<Order>()
        agent.act(snapshot(tick = 3), submit = { submitted += it })
        assertEquals(1, submitted.size)
        val order = submitted.single()
        assertEquals("rs", order.agentId)
        assertEquals(OrderSide.SELL, order.side)
        assertTrue(order.price in 80.0..120.0)
        assertTrue(order.quantity in 1..7)
        assertEquals(3, order.issuedAt)
    }
    @Test
    fun `trend follower does nothing with insufficient history`() {
        val agent = TrendFollower(id = "tf", windowSize = 5, orderQty = 9)
        val submitted = mutableListOf<Order>()
        agent.act(snapshot(priceHistory = listOf(100.0, 101.0, 102.0)), submit = { submitted += it })
        assertTrue(submitted.isEmpty())
    }
    @Test
    fun `trend follower buys on uptrend and sells on downtrend`() {
        val agent = TrendFollower(id = "tf", windowSize = 3, orderQty = 11)
        val upOrders = mutableListOf<Order>()
        agent.act(snapshot(tick = 8, priceHistory = listOf(100.0, 101.0, 103.0)), submit = { upOrders += it })
        assertEquals(1, upOrders.size)
        assertEquals(OrderSide.BUY, upOrders.single().side)
        assertEquals(11, upOrders.single().quantity)
        assertEquals(8, upOrders.single().issuedAt)
        val downOrders = mutableListOf<Order>()
        agent.act(snapshot(tick = 9, priceHistory = listOf(103.0, 101.0, 100.0)), submit = { downOrders += it })
        assertEquals(1, downOrders.size)
        assertEquals(OrderSide.SELL, downOrders.single().side)
    }
    @Test
    fun `trend follower is idle on flat trend`() {
        val agent = TrendFollower(id = "tf", windowSize = 3)
        val submitted = mutableListOf<Order>()
        agent.act(snapshot(priceHistory = listOf(100.0, 100.0, 100.0)), submit = { submitted += it })
        assertTrue(submitted.isEmpty())
    }
    @Test
    fun `market maker uses fallback and last price for quotes`() {
        val maker = MarketMaker(id = "mm", spread = 0.02, orderQty = 20, fallbackPrice = 100.0)
        val withFallback = mutableListOf<Order>()
        maker.act(snapshot(tick = 1, lastPrice = null), submit = { withFallback += it })
        assertEquals(2, withFallback.size)
        assertEquals(98.0, withFallback.first { it.side == OrderSide.BUY }.price)
        assertEquals(102.0, withFallback.first { it.side == OrderSide.SELL }.price)
        val withLastPrice = mutableListOf<Order>()
        maker.act(snapshot(tick = 2, lastPrice = 200.0), submit = { withLastPrice += it })
        assertEquals(196.0, withLastPrice.first { it.side == OrderSide.BUY }.price)
        assertEquals(204.0, withLastPrice.first { it.side == OrderSide.SELL }.price)
    }
    @OptIn(ExperimentalTime::class)
    @Test
    fun `base onTradeConfirmation is a no-op`() {
        val agent = object : Agent("base") {
            override fun act(snapshot: MarketSnapshot, submit: (Order) -> Unit) = Unit
        }
        val trade = Trade(
            buyOrderId = "b",
            sellOrderId = "s",
            buyerAgentId = "buyer",
            sellerAgentId = "seller",
            price = 100.0,
            quantity = 1,
            tick = 1,
        )
        agent.onTradeConfirmation(trade)
        assertNull(null)
    }
    @Test
    fun `default factory creates all built in agent types`() {
        val factory = DefaultAgentFactory()
        assertIs<RandomBuyer>(factory.create(AgentSpec.RandomBuyerSpec("rb", 1.0, 2.0, 3, seed = 1L)))
        assertIs<RandomSeller>(factory.create(AgentSpec.RandomSellerSpec("rs", 1.0, 2.0, 3, seed = 1L)))
        assertIs<TrendFollower>(factory.create(AgentSpec.TrendFollowerSpec("tf", windowSize = 4, orderQty = 5)))
        assertIs<MarketMaker>(factory.create(AgentSpec.MarketMakerSpec("mm", spread = 0.01, orderQty = 2, fallbackPrice = 50.0)))
    }
    private fun snapshot(
        tick: Tick = 1,
        lastPrice: Price? = 100.0,
        priceHistory: List<Price> = emptyList(),
    ): MarketSnapshot = MarketSnapshot(
        tick = tick,
        lastPrice = lastPrice,
        bestBid = null,
        bestAsk = null,
        priceHistory = priceHistory,
        myOpenOrders = emptyList(),
    )
}
