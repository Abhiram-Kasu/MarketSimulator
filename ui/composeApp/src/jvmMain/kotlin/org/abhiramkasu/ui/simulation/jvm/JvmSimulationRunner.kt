package org.abhiramkasu.ui.simulation.jvm

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import marketsim.core.MarketEvent
import marketsim.core.MarketObserver
import marketsim.core.Simulation
import marketsim.core.SimulationTickSnapshot
import marketsim.core.SimulationUiConfig
import marketsim.core.toSimulationConfig
import org.abhiramkasu.ui.simulation.SimulationRunner
import org.abhiramkasu.ui.simulation.SimulationUpdate

class JvmSimulationRunner : SimulationRunner {
    override fun updates(config: SimulationUiConfig): Flow<SimulationUpdate> = callbackFlow {
        val simulation = Simulation(config.toSimulationConfig())

        var totalTrades = 0

        val observer = object : MarketObserver {
            override fun onEvent(event: MarketEvent) {
                when (event) {
                    is MarketEvent.StateChanged -> {
                        trySend(SimulationUpdate.Log("Tick ${event.tick}: ${event.previous} -> ${event.next}"))
                    }

                    is MarketEvent.TradeExecuted -> {
                        totalTrades += 1
                    }

                    is MarketEvent.TickCompleted -> {
                        trySend(
                            SimulationUpdate.Tick(
                                SimulationTickSnapshot(
                                    tick = event.metrics.tick,
                                    lifecycle = simulation.market.lifecycle,
                                    lastPrice = event.metrics.lastPrice,
                                    bidAskSpread = event.metrics.bidAskSpread,
                                    volumeThisTick = event.metrics.volumeThisTick,
                                    cumulativeVolume = event.metrics.cumulativeVolume,
                                    openOrders = event.metrics.openOrders,
                                    totalTrades = totalTrades,
                                )
                            )
                        )
                        if (config.tickDelayMs > 0L) Thread.sleep(config.tickDelayMs)
                    }

                    is MarketEvent.SimulationEnded -> {
                        trySend(SimulationUpdate.Finished(event.finalTick, event.totalTrades))
                    }

                    else -> Unit
                }
            }
        }

        simulation.addObserver(observer)

        val runJob = launch(Dispatchers.Default) {
            try {
                trySend(
                    SimulationUpdate.Log(
                        "Running JVM simulation using ${config.pricingMode.label} pricing + ${config.clearingMode.label} clearing."
                    )
                )
                simulation.run()
            } catch (error: Throwable) {
                close(error)
            } finally {
                close()
            }
        }

        awaitClose {
            runJob.cancel()
        }
    }
}


