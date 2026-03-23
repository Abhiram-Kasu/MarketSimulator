package org.abhiramkasu.ui.simulation

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import marketsim.core.MarketLifecycle
import marketsim.core.SimulationTickSnapshot
import marketsim.core.SimulationUiConfig
import kotlin.random.Random

interface SimulationRunner {
    fun updates(config: SimulationUiConfig): Flow<SimulationUpdate>
}

class FakeSimulationRunner(
    private val random: Random = Random.Default,
) : SimulationRunner {
    override fun updates(config: SimulationUiConfig): Flow<SimulationUpdate> = flow {
        var price = (config.minPrice + config.maxPrice) / 2.0
        var cumulativeVolume = 0
        var totalTrades = 0

        emit(SimulationUpdate.Log("Running in demo mode for this platform."))

        repeat(config.totalTicks) { index ->
            val tick = index + 1
            val drift = random.nextDouble(-1.4, 1.4)
            price = (price + drift).coerceIn(config.minPrice * 0.85, config.maxPrice * 1.15)

            val volumeThisTick = random.nextInt(10, 120)
            cumulativeVolume += volumeThisTick
            totalTrades += random.nextInt(2, 10)

            emit(
                SimulationUpdate.Tick(
                    SimulationTickSnapshot(
                        tick = tick,
                        lifecycle = MarketLifecycle.SETTLED,
                        lastPrice = price,
                        bidAskSpread = random.nextDouble(0.1, 1.8),
                        volumeThisTick = volumeThisTick,
                        cumulativeVolume = cumulativeVolume,
                        openOrders = random.nextInt(20, 180),
                        totalTrades = totalTrades,
                    )
                )
            )
            emit(SimulationUpdate.Log("Tick $tick cleared (${config.clearingMode.label})."))

            if (config.tickDelayMs > 0) delay(config.tickDelayMs)
        }

        emit(SimulationUpdate.Finished(finalTick = config.totalTicks, totalTrades = totalTrades))
    }
}

