package marketsim.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class StrategyTest {

    @Test
    fun `pricing strategies return expected execution prices`() {
        val buy = Order(agentId = "b1", side = OrderSide.BUY, price = 110.0, quantity = 10, issuedAt = 1)
        val sell = Order(agentId = "s1", side = OrderSide.SELL, price = 100.0, quantity = 10, issuedAt = 1)

        assertEquals(110.0, BuyerPricingStrategy.determinePrice(buy, sell))
        assertEquals(100.0, SellerPricingStrategy.determinePrice(buy, sell))
        assertEquals(105.0, MidpointPricingStrategy.determinePrice(buy, sell))

        val uniform = UniformAuctionPricingStrategy()
        uniform.setEquilibriumPrice(103.5)
        assertEquals(103.5, uniform.determinePrice(buy, sell))
    }

    @Test
    fun `cda clears crossing orders and supports partial fills`() {
        val buy = Order(agentId = "buyer", side = OrderSide.BUY, price = 102.0, quantity = 10, issuedAt = 1)
        val sell = Order(agentId = "seller", side = OrderSide.SELL, price = 101.0, quantity = 4, issuedAt = 1)

        val trades = ContinuousDoubleAuctionStrategy.clear(
            buys = listOf(buy),
            sells = listOf(sell),
            pricing = MidpointPricingStrategy,
            tick = 3,
        )

        assertEquals(1, trades.size)
        assertEquals(101.5, trades.single().price)
        assertEquals(4, trades.single().quantity)
        assertEquals(OrderStatus.PARTIALLY_FILLED, buy.status)
        assertEquals(6, buy.remainingQty)
        assertEquals(OrderStatus.FILLED, sell.status)
        assertEquals(0, sell.remainingQty)
    }

    @Test
    fun `cda ignores cancelled and filled orders and stops at non crossing`() {
        val cancelledBuy = Order(agentId = "b0", side = OrderSide.BUY, price = 200.0, quantity = 1, issuedAt = 1).apply {
            status = OrderStatus.CANCELLED
            remainingQty = 0
        }
        val filledSell = Order(agentId = "s0", side = OrderSide.SELL, price = 1.0, quantity = 1, issuedAt = 1).apply {
            status = OrderStatus.FILLED
            remainingQty = 0
        }

        val nonCrossingBuy = Order(agentId = "b1", side = OrderSide.BUY, price = 99.0, quantity = 5, issuedAt = 1)
        val nonCrossingSell = Order(agentId = "s1", side = OrderSide.SELL, price = 100.0, quantity = 5, issuedAt = 1)

        val trades = ContinuousDoubleAuctionStrategy.clear(
            buys = listOf(cancelledBuy, nonCrossingBuy),
            sells = listOf(filledSell, nonCrossingSell),
            pricing = MidpointPricingStrategy,
            tick = 1,
        )

        assertTrue(trades.isEmpty())
        assertEquals(OrderStatus.PENDING, nonCrossingBuy.status)
        assertEquals(OrderStatus.PENDING, nonCrossingSell.status)
    }

    @Test
    fun `call auction returns empty when no equilibrium price exists`() {
        val trades = CallAuctionStrategy.clear(
            buys = emptyList(),
            sells = emptyList(),
            pricing = UniformAuctionPricingStrategy(),
            tick = 1,
        )

        assertTrue(trades.isEmpty())
    }

    @Test
    fun `call auction computes equilibrium and clears at uniform price`() {
        val buys = listOf(
            Order(agentId = "b1", side = OrderSide.BUY, price = 110.0, quantity = 5, issuedAt = 1),
            Order(agentId = "b2", side = OrderSide.BUY, price = 105.0, quantity = 15, issuedAt = 1),
            Order(agentId = "b3", side = OrderSide.BUY, price = 100.0, quantity = 20, issuedAt = 1),
        )
        val sells = listOf(
            Order(agentId = "s1", side = OrderSide.SELL, price = 95.0, quantity = 10, issuedAt = 1),
            Order(agentId = "s2", side = OrderSide.SELL, price = 100.0, quantity = 10, issuedAt = 1),
            Order(agentId = "s3", side = OrderSide.SELL, price = 105.0, quantity = 5, issuedAt = 1),
        )

        val pricing = UniformAuctionPricingStrategy()
        val trades = CallAuctionStrategy.clear(
            buys = buys,
            sells = sells,
            pricing = pricing,
            tick = 7,
        )

        assertTrue(trades.isNotEmpty())
        // For this book, max executable volume is achieved first at p=100.
        assertTrue(trades.all { it.price == 100.0 })
        assertEquals(20, trades.sumOf { it.quantity })
    }
}


