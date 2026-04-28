package marketsim.core
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertSame
import kotlin.test.assertTrue
import kotlin.time.ExperimentalTime

class ObserverAndSimulationTest {
    @OptIn(ExperimentalTime::class)
    @Test
    fun `logging observer handles all event branches and prints correctly`() {
        val output = StringBuilder();
        val loggerFunction: (String) -> Unit = { output.append(it) }
        val logger = LoggingObserver(verbose = true, loggerFunction)
        val trade = Trade(
            buyOrderId = "b",
            sellOrderId = "s",
            buyerAgentId = "ba",
            sellerAgentId = "sa",
            price = 100.5,
            quantity = 1,
            tick = 1,
        )
        val metrics = MarketMetrics(1, 100.5, 0.5, 1, 1, listOf(100.5), 0)
        logger.onEvent(MarketEvent.StateChanged(MarketLifecycle.CLOSED, MarketLifecycle.OPEN, tick = 1))
        logger.onEvent(
            MarketEvent.OrderSubmitted(
                Order(
                    agentId = "x",
                    side = OrderSide.BUY,
                    price = 1.0,
                    quantity = 1,
                    issuedAt = 1
                ), tick = 1
            )
        )
        logger.onEvent(
            MarketEvent.OrderCancelled(
                Order(
                    agentId = "x",
                    side = OrderSide.BUY,
                    price = 1.0,
                    quantity = 1,
                    issuedAt = 1
                ), tick = 1
            )
        )
        logger.onEvent(MarketEvent.TradeExecuted(trade, tick = 1))
        logger.onEvent(MarketEvent.TickCompleted(metrics))
        logger.onEvent(MarketEvent.SimulationEnded(totalTrades = 1, finalTick = 1))
        val text = output.toString()
        assertContains(text, "STATE")
        assertContains(text, "TRADE")
        assertContains(text, "TICK")
        assertContains(text, "SIMULATION ENDED")
    }
    @Test
    fun `event bus subscribe unsubscribe and publish works`() {
        val bus = MarketEventBus()
        val a = Recorder()
        val b = Recorder()
        val event = MarketEvent.SimulationEnded(totalTrades = 1, finalTick = 2)
        bus.subscribe(a)
        bus.subscribe(b)
        bus.publish(event)
        assertEquals(listOf<MarketEvent>(event), a.events)
        assertEquals(listOf<MarketEvent>(event), b.events)
        bus.unsubscribe(b)
        val event2 = MarketEvent.SimulationEnded(totalTrades = 2, finalTick = 3)
        bus.publish(event2)
        assertEquals(listOf<MarketEvent>(event, event2), a.events)
        assertEquals(listOf<MarketEvent>(event), b.events)
    }
    @OptIn(ExperimentalTime::class)
    @Test
    fun `metrics observer and trade collector collect only their event types`() {
        val metricsObserver = MetricsObserver()
        val tradeCollector = TradeCollector()
        val trade = Trade(
            buyOrderId = "b",
            sellOrderId = "s",
            buyerAgentId = "ba",
            sellerAgentId = "sa",
            price = 101.0,
            quantity = 2,
            tick = 1,
        )
        val metrics = MarketMetrics(
            tick = 1,
            lastPrice = 101.0,
            bidAskSpread = 1.0,
            volumeThisTick = 2,
            cumulativeVolume = 2,
            priceHistory = listOf(101.0),
            openOrders = 0,
        )
        metricsObserver.onEvent(MarketEvent.TradeExecuted(trade, tick = 1))
        tradeCollector.onEvent(MarketEvent.TickCompleted(metrics))
        assertTrue(metricsObserver.history.isEmpty())
        assertTrue(tradeCollector.trades.isEmpty())
        metricsObserver.onEvent(MarketEvent.TickCompleted(metrics))
        tradeCollector.onEvent(MarketEvent.TradeExecuted(trade, tick = 1))
        assertEquals(listOf(metrics), metricsObserver.history)
        assertEquals(listOf(trade), tradeCollector.trades)
    }
    @Test
    fun `simulation run emits events and returns result with derived stats`() {
        val config = SimulationConfig(
            totalTicks = 3,
            agentSpecs = listOf(
                AgentSpec.MarketMakerSpec(id = "mm", spread = 0.01, orderQty = 5, fallbackPrice = 100.0),
                AgentSpec.RandomBuyerSpec(id = "rb", minPrice = 100.0, maxPrice = 101.0, maxQty = 5, seed = 123L),
                AgentSpec.RandomSellerSpec(id = "rs", minPrice = 99.0, maxPrice = 100.0, maxQty = 5, seed = 999L),
            ),
            pricingStrategy = MidpointPricingStrategy,
            clearingStrategy = ContinuousDoubleAuctionStrategy,
            orderBookPruneAge = 1,
        )
        val simulation = Simulation(config)
        val recorder = Recorder()
        val metricsObserver = MetricsObserver()
        val returned = simulation.addObserver(recorder)
        simulation.addObserver(metricsObserver)
        assertSame(simulation, returned)
        val result = simulation.run()
        assertEquals(3, result.totalTicks)
        assertTrue(result.trades.isNotEmpty())
        assertTrue(result.totalVolume > 0)
        assertFalse(result.priceHistory.isEmpty())
        assertTrue(result.averagePrice != null)
        assertTrue(result.priceRange != null)
        assertEquals(3, metricsObserver.history.size)
        assertTrue(recorder.events.last() is MarketEvent.SimulationEnded)
    }
    @Test
    fun `simulation result derived properties handle empty history`() {
        val result = SimulationResult(
            trades = emptyList(),
            priceHistory = emptyList(),
            totalTicks = 0,
        )
        assertEquals(0, result.totalVolume)
        assertEquals(null, result.averagePrice)
        assertEquals(null, result.priceRange)
    }
    private class Recorder : MarketObserver {
        val events = mutableListOf<MarketEvent>()
        override fun onEvent(event: MarketEvent) {
            events += event
        }
    }
}
