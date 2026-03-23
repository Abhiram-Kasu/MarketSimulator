package org.abhiramkasu.ui

import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import org.abhiramkasu.ui.simulation.jvm.JvmSimulationRunner

fun main() = application {
    Window(
        onCloseRequest = ::exitApplication,
        title = "MarketSim Dashboard",
    ) {
        App(runnerFactory = { JvmSimulationRunner() })
    }
}