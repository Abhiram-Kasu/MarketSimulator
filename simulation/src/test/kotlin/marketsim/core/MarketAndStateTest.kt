package marketsim.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MarketAndStateTest {

    @Test
    fun `order book tracks best bid ask open count and agent snapshot`() {
        val book = OrderBook()
        val buy = Order(agentId = "a1", side = OrderSide.BUY, price = 101.0, quantity = 5, issuedAt = 1)
        val sell = Order(agentId = "a2", side = OrderSide.SELL, price = 103.0, quantity = 8, issuedAt = 1)

        book.add(buy)
        book.add(sell)

        assertEquals(101.0, book.bestBid)
        assertEquals(103.0, book.bestAsk)
        assertEquals(2, book.openOrderCount)
        assertEquals(listOf(buy), book.snapshotFor("a1"))
    }

    @Test
    fun `cancel and cancelAllPending update statuses correctly`() {
        val book = OrderBook()
        val pending = Order(agentId = "a1", side = OrderSide.BUY, price = 100.0, quantity = 1, issuedAt = 1)
        val filled = Order(agentId = "a2", side = OrderSide.SELL, price = 100.0, quantity = 1, issuedAt = 1).apply {
            status = OrderStatus.FILLED
            remainingQty = 0
        }

        book.add(pending)
        book.add(filled)

        assertTrue(book.cancel(pending.id))
        assertEquals(OrderStatus.CANCELLED, pending.status)
        assertFalse(book.cancel(filled.id))

        val p2 = Order(agentId = "a3", side = OrderSide.BUY, price = 101.0, quantity = 1, issuedAt = 1)
        book.add(p2)
        book.cancelAllPending()
        assertEquals(OrderStatus.CANCELLED, p2.status)
    }

    @Test
    fun `pruneSettled removes only old settled orders`() {
        val book = OrderBook()
        val oldFilled = Order(agentId = "a1", side = OrderSide.BUY, price = 100.0, quantity = 1, issuedAt = 1).apply {
            status = OrderStatus.FILLED
            remainingQty = 0
        }
        val oldCancelled = Order(agentId = "a2", side = OrderSide.SELL, price = 101.0, quantity = 1, issuedAt = 1).apply {
            status = OrderStatus.CANCELLED
            remainingQty = 1
        }
        val oldOpen = Order(agentId = "a3", side = OrderSide.BUY, price = 102.0, quantity = 1, issuedAt = 1)
        val newFilled = Order(agentId = "a4", side = OrderSide.SELL, price = 103.0, quantity = 1, issuedAt = 12).apply {
            status = OrderStatus.FILLED
            remainingQty = 0
        }

        listOf(oldFilled, oldCancelled, oldOpen, newFilled).forEach { book.add(it) }

        book.pruneSettled(currentTick = 20, age = 10)

        assertFalse(book.buys.contains(oldFilled))
        assertFalse(book.sells.contains(oldCancelled))
        assertTrue(book.buys.contains(oldOpen))
        assertTrue(book.sells.contains(newFilled))
    }

    @Test
    fun `market state delegation enforces lifecycle and emits events`() {
        val market = Market(
            pricingStrategy = MidpointPricingStrategy,
            clearingStrategy = ContinuousDoubleAuctionStrategy,
        )
        val recording = RecordingObserver()
        market.bus.subscribe(recording)

        val buy = Order(agentId = "buyer", side = OrderSide.BUY, price = 105.0, quantity = 5, issuedAt = 1)
        val sell = Order(agentId = "seller", side = OrderSide.SELL, price = 100.0, quantity = 3, issuedAt = 1)

        // Rejected while closed.
        assertTrue(market.submitOrder(buy).isFailure)

        market.currentTick = 1
        market.open().getOrThrow()

        market.submitOrder(buy).getOrThrow()
        market.submitOrder(sell).getOrThrow()

        val trades = market.beginClearing().getOrThrow()

        assertEquals(1, trades.size)
        assertEquals(102.5, trades.single().price)
        assertEquals(3, trades.single().quantity)
        assertEquals(MarketLifecycle.SETTLED, market.lifecycle)
        assertEquals(3, market.totalVolume)
        assertNotNull(market.lastPrice)

        val stateChanges = recording.events.filterIsInstance<MarketEvent.StateChanged>()
        assertTrue(stateChanges.isNotEmpty())
        assertTrue(recording.events.any { it is MarketEvent.OrderSubmitted })
        assertTrue(recording.events.any { it is MarketEvent.TradeExecuted })
        assertTrue(recording.events.any { it is MarketEvent.TickCompleted })
    }

    @Test
    fun `market cancelOrder publishes event only when cancellation succeeds`() {
        val market = Market(MidpointPricingStrategy, ContinuousDoubleAuctionStrategy)
        val recording = RecordingObserver()
        market.bus.subscribe(recording)

        market.currentTick = 1
        market.open().getOrThrow()

        val order = Order(agentId = "a", side = OrderSide.BUY, price = 10.0, quantity = 1, issuedAt = 1)
        market.submitOrder(order).getOrThrow()

        assertTrue(market.cancelOrder(order.id))
        assertFalse(market.cancelOrder("missing"))

        val cancelledEvents = recording.events.filterIsInstance<MarketEvent.OrderCancelled>()
        assertEquals(1, cancelledEvents.size)
        assertEquals(order.id, cancelledEvents.single().order.id)
    }

    @Test
    fun `invalid state operations return failures`() {
        val market = Market(MidpointPricingStrategy, ContinuousDoubleAuctionStrategy)

        assertTrue(ClosedState.beginClearing(market).isFailure)
        assertTrue(ClosedState.submitOrder(market, Order(agentId = "a", side = OrderSide.BUY, price = 1.0, quantity = 1, issuedAt = 1)).isFailure)
        assertTrue(ClosedState.settle(market).isFailure)

        market.currentTick = 1
        market.open().getOrThrow()
        assertTrue(OpenState.open(market).isFailure)
        assertTrue(OpenState.settle(market).isFailure)

        market.beginClearing().getOrThrow() // now settled
        assertTrue(SettledState.submitOrder(market, Order(agentId = "a", side = OrderSide.BUY, price = 1.0, quantity = 1, issuedAt = 1)).isFailure)
        assertTrue(SettledState.beginClearing(market).isFailure)
        assertTrue(SettledState.settle(market).isFailure)
    }

    @Test
    fun `market state interface default methods return failures`() {
        val market = Market(MidpointPricingStrategy, ContinuousDoubleAuctionStrategy)
        val order = Order(agentId = "a", side = OrderSide.BUY, price = 1.0, quantity = 1, issuedAt = 1)

        // ClosedState does not override submitOrder, beginClearing, or settle
        assertTrue((ClosedState as MarketState).submitOrder(market, order).exceptionOrNull() is IllegalStateException)
        assertTrue((ClosedState as MarketState).beginClearing(market).exceptionOrNull() is IllegalStateException)
        assertTrue((ClosedState as MarketState).settle(market).exceptionOrNull() is IllegalStateException)
        
        // OpenState does not override settle or open
        assertTrue((OpenState as MarketState).settle(market).exceptionOrNull() is IllegalStateException)
        assertTrue((OpenState as MarketState).open(market).exceptionOrNull() is IllegalStateException)
        
        // ClearingState does not override submitOrder or open
        assertTrue((ClearingState as MarketState).submitOrder(market, order).exceptionOrNull() is IllegalStateException)
        assertTrue((ClearingState as MarketState).open(market).exceptionOrNull() is IllegalStateException)
        
        // SettledState does not override submitOrder, beginClearing, or settle
        assertTrue((SettledState as MarketState).submitOrder(market, order).exceptionOrNull() is IllegalStateException)
        assertTrue((SettledState as MarketState).beginClearing(market).exceptionOrNull() is IllegalStateException)
        assertTrue((SettledState as MarketState).settle(market).exceptionOrNull() is IllegalStateException)
    }

    @Test
    fun `buildMetrics exposes spread volume and open order count`() {
        val market = Market(MidpointPricingStrategy, ContinuousDoubleAuctionStrategy)
        market.currentTick = 5
        market.open().getOrThrow()

        val buy = Order(agentId = "b", side = OrderSide.BUY, price = 100.0, quantity = 10, issuedAt = 5)
        val sell = Order(agentId = "s", side = OrderSide.SELL, price = 105.0, quantity = 10, issuedAt = 5)
        market.submitOrder(buy).getOrThrow()
        market.submitOrder(sell).getOrThrow()

        val metrics = market.buildMetrics()
        assertEquals(5, metrics.tick)
        assertNull(metrics.lastPrice)
        assertEquals(5.0, metrics.bidAskSpread)
        assertEquals(0, metrics.volumeThisTick)
        assertEquals(0, metrics.cumulativeVolume)
        assertEquals(2, metrics.openOrders)
        assertTrue(metrics.priceHistory.isEmpty())
    }

    private class RecordingObserver : MarketObserver {
        val events = mutableListOf<MarketEvent>()
        override fun onEvent(event: MarketEvent) {
            events += event
        }
    }
}
