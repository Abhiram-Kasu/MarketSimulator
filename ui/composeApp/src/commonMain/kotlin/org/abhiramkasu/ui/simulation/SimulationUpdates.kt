package org.abhiramkasu.ui.simulation

import marketsim.core.SimulationTickSnapshot

sealed interface SimulationUpdate {
    data class Tick(val snapshot: SimulationTickSnapshot) : SimulationUpdate
    data class Log(val message: String) : SimulationUpdate
    data class Finished(val finalTick: Int, val totalTrades: Int) : SimulationUpdate
}

