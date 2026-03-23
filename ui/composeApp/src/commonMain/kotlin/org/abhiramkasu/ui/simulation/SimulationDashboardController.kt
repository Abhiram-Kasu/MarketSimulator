package org.abhiramkasu.ui.simulation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import marketsim.core.SimulationTickSnapshot

data class DashboardUiState(
    val form: SimulationFormState = SimulationFormState(),
    val isRunning: Boolean = false,
    val currentTick: Int = 0,
    val lifecycle: String = "IDLE",
    val lastPrice: Double? = null,
    val spread: Double? = null,
    val volumeThisTick: Int = 0,
    val cumulativeVolume: Int = 0,
    val openOrders: Int = 0,
    val totalTrades: Int = 0,
    val pricePoints: List<ChartPoint> = emptyList(),
    val logs: List<String> = listOf("Ready."),
    val statusText: String = "Configure parameters and start the simulation.",
    val validationError: String? = null,
)

class SimulationDashboardController(
    private val scope: CoroutineScope,
    private val runnerFactory: () -> SimulationRunner,
) {
    var state by mutableStateOf(DashboardUiState())
        private set

    private var runJob: Job? = null

    fun updateForm(transform: (SimulationFormState) -> SimulationFormState) {
        if (state.isRunning) return
        state = state.copy(
            form = transform(state.form),
            validationError = null,
        )
    }

    fun start() {
        if (state.isRunning) return

        val config = state.form.toConfigOrError().getOrElse { error ->
            state = state.copy(validationError = error.message ?: "Invalid configuration.")
            return
        }

        val runner = runnerFactory()
        state = DashboardUiState(
            form = state.form,
            isRunning = true,
            logs = listOf("Simulation started with ${config.totalTicks} ticks."),
            statusText = "Running...",
        )

        runJob = scope.launch {
            try {
                runner.updates(config).collectLatest { update ->
                    when (update) {
                        is SimulationUpdate.Log -> appendLog(update.message)
                        is SimulationUpdate.Tick -> onTick(update.snapshot)
                        is SimulationUpdate.Finished -> {
                            appendLog("Simulation ended at tick ${update.finalTick} with ${update.totalTrades} trades.")
                            state = state.copy(
                                isRunning = false,
                                statusText = "Completed.",
                            )
                        }
                    }
                }
            } catch (_: CancellationException) {
                appendLog("Simulation stopped by user.")
                state = state.copy(isRunning = false, statusText = "Stopped.")
            } catch (error: Throwable) {
                appendLog("Error: ${error.message ?: "Unknown failure"}")
                state = state.copy(
                    isRunning = false,
                    statusText = "Failed.",
                    validationError = error.message,
                )
            }
        }
    }

    fun stop() {
        runJob?.cancel()
        runJob = null
    }

    fun resetView() {
        stop()
        state = DashboardUiState(
            form = state.form,
            logs = listOf("View reset. Start to run again."),
        )
    }

    private fun onTick(snapshot: SimulationTickSnapshot) {
        val updatedSeries = buildList {
            addAll(state.pricePoints.takeLast(299))
            snapshot.lastPrice?.let { add(ChartPoint(snapshot.tick, it)) }
        }

        state = state.copy(
            currentTick = snapshot.tick,
            lifecycle = snapshot.lifecycle.name,
            lastPrice = snapshot.lastPrice,
            spread = snapshot.bidAskSpread,
            volumeThisTick = snapshot.volumeThisTick,
            cumulativeVolume = snapshot.cumulativeVolume,
            openOrders = snapshot.openOrders,
            totalTrades = snapshot.totalTrades,
            pricePoints = updatedSeries,
            statusText = "Tick ${snapshot.tick} processed.",
        )
    }

    private fun appendLog(message: String) {
        state = state.copy(logs = (state.logs + message).takeLast(120))
    }
}

