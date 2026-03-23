@file:OptIn(kotlin.time.ExperimentalTime::class)

package marketsim.core

import kotlinx.datetime.Instant
import kotlin.random.Random

// ─── Primitive Domain Types ────────────────────────────────────────────────

typealias AgentId   = String
typealias OrderId   = String
typealias Price     = Double
typealias Quantity  = Int
typealias Tick      = Int

enum class OrderSide { BUY, SELL }

enum class OrderStatus { PENDING, PARTIALLY_FILLED, FILLED, CANCELLED }

// ─── Order ─────────────────────────────────────────────────────────────────

data class Order(
    val id: OrderId        = newId("ord"),
    val agentId: AgentId,
    val side: OrderSide,
    val price: Price,
    val quantity: Quantity,
    val issuedAt: Tick,
    var remainingQty: Quantity = quantity,
    var status: OrderStatus    = OrderStatus.PENDING,
)

// ─── Trade ─────────────────────────────────────────────────────────────────

data class Trade(
    val id: String         = newId("trd"),
    val buyOrderId: OrderId,
    val sellOrderId: OrderId,
    val buyerAgentId: AgentId,
    val sellerAgentId: AgentId,
    val price: Price,
    val quantity: Quantity,
    val tick: Tick,
    val timestamp: Instant = Instant.parse("1970-01-01T00:00:00Z"),
)

// ─── Market Metrics ─────────────────────────────────────────────────────────

data class MarketMetrics(
    val tick: Tick,
    val lastPrice: Price?,
    val bidAskSpread: Double?,
    val volumeThisTick: Quantity,
    val cumulativeVolume: Quantity,
    val priceHistory: List<Price>,
    val openOrders: Int,
)

private fun newId(prefix: String): String {
    val token = Random.nextLong().toString(16).removePrefix("-")
    return "$prefix-$token"
}

