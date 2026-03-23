package marketsim.core

import java.time.Instant
import java.util.UUID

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
    val id: OrderId        = UUID.randomUUID().toString(),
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
    val id: String         = UUID.randomUUID().toString(),
    val buyOrderId: OrderId,
    val sellOrderId: OrderId,
    val buyerAgentId: AgentId,
    val sellerAgentId: AgentId,
    val price: Price,
    val quantity: Quantity,
    val tick: Tick,
    val timestamp: Instant = Instant.now(),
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
