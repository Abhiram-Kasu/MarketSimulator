package org.abhiramkasu.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import marketsim.core.ClearingMode
import marketsim.core.PricingMode
import kotlin.math.pow
import kotlin.math.round
import org.abhiramkasu.ui.simulation.DashboardUiState
import org.abhiramkasu.ui.simulation.FakeSimulationRunner
import org.abhiramkasu.ui.simulation.PriceChart
import org.abhiramkasu.ui.simulation.SimulationDashboardController
import org.abhiramkasu.ui.simulation.SimulationRunner

@Composable
@Preview
fun App(runnerFactory: () -> SimulationRunner = { FakeSimulationRunner() }) {
    val scope = rememberCoroutineScope()
    val controller = remember(scope, runnerFactory) {
        SimulationDashboardController(scope = scope, runnerFactory = runnerFactory)
    }
    val state = controller.state

    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Color(0xFF7CC4FA),
            secondary = Color(0xFF9ED4A4),
            tertiary = Color(0xFFE8B16E),
            onPrimary = Color.White,
            onSecondary = Color.White,
            onTertiary = Color.White,
            onSurface = Color.White,
            onSurfaceVariant = Color.White,
            onBackground = Color.White,
            onError = Color.White,
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF0B1020),
                            Color(0xFF0F1A33),
                        )
                    )
                )
                .padding(16.dp)
        ) {
            BoxWithConstraints {
                if (maxWidth > 1120.dp) {
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.fillMaxSize()) {
                        ControlPanel(
                            state = state,
                            onStart = controller::start,
                            onStop = controller::stop,
                            onReset = controller::resetView,
                            onTotalTicksChange = { controller.updateForm { s -> s.copy(totalTicks = it) } },
                            onTickDelayChange = { controller.updateForm { s -> s.copy(tickDelayMs = it) } },
                            onRandomBuyersChange = { controller.updateForm { s -> s.copy(randomBuyers = it) } },
                            onRandomSellersChange = { controller.updateForm { s -> s.copy(randomSellers = it) } },
                            onTrendFollowersChange = { controller.updateForm { s -> s.copy(trendFollowers = it) } },
                            onMarketMakersChange = { controller.updateForm { s -> s.copy(marketMakers = it) } },
                            onMinPriceChange = { controller.updateForm { s -> s.copy(minPrice = it) } },
                            onMaxPriceChange = { controller.updateForm { s -> s.copy(maxPrice = it) } },
                            onMaxQuantityChange = { controller.updateForm { s -> s.copy(maxQuantity = it) } },
                            onTrendWindowChange = { controller.updateForm { s -> s.copy(trendWindow = it) } },
                            onTrendOrderQuantityChange = { controller.updateForm { s -> s.copy(trendOrderQuantity = it) } },
                            onMakerSpreadChange = { controller.updateForm { s -> s.copy(makerSpread = it) } },
                            onMakerOrderQuantityChange = { controller.updateForm { s -> s.copy(makerOrderQuantity = it) } },
                            onFallbackPriceChange = { controller.updateForm { s -> s.copy(fallbackPrice = it) } },
                            onPricingModeChange = { controller.updateForm { s -> s.copy(pricingMode = it) } },
                            onClearingModeChange = { controller.updateForm { s -> s.copy(clearingMode = it) } },
                            modifier = Modifier
                                .width(430.dp)
                                .fillMaxHeight(),
                        )
                        Dashboard(state = state, modifier = Modifier.weight(1f).fillMaxHeight())
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.fillMaxSize()) {
                        ControlPanel(
                            state = state,
                            onStart = controller::start,
                            onStop = controller::stop,
                            onReset = controller::resetView,
                            onTotalTicksChange = { controller.updateForm { s -> s.copy(totalTicks = it) } },
                            onTickDelayChange = { controller.updateForm { s -> s.copy(tickDelayMs = it) } },
                            onRandomBuyersChange = { controller.updateForm { s -> s.copy(randomBuyers = it) } },
                            onRandomSellersChange = { controller.updateForm { s -> s.copy(randomSellers = it) } },
                            onTrendFollowersChange = { controller.updateForm { s -> s.copy(trendFollowers = it) } },
                            onMarketMakersChange = { controller.updateForm { s -> s.copy(marketMakers = it) } },
                            onMinPriceChange = { controller.updateForm { s -> s.copy(minPrice = it) } },
                            onMaxPriceChange = { controller.updateForm { s -> s.copy(maxPrice = it) } },
                            onMaxQuantityChange = { controller.updateForm { s -> s.copy(maxQuantity = it) } },
                            onTrendWindowChange = { controller.updateForm { s -> s.copy(trendWindow = it) } },
                            onTrendOrderQuantityChange = { controller.updateForm { s -> s.copy(trendOrderQuantity = it) } },
                            onMakerSpreadChange = { controller.updateForm { s -> s.copy(makerSpread = it) } },
                            onMakerOrderQuantityChange = { controller.updateForm { s -> s.copy(makerOrderQuantity = it) } },
                            onFallbackPriceChange = { controller.updateForm { s -> s.copy(fallbackPrice = it) } },
                            onPricingModeChange = { controller.updateForm { s -> s.copy(pricingMode = it) } },
                            onClearingModeChange = { controller.updateForm { s -> s.copy(clearingMode = it) } },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Dashboard(state = state, modifier = Modifier.weight(1f).fillMaxWidth())
                    }
                }
            }
        }
    }
}

@Composable
private fun Dashboard(state: DashboardUiState, modifier: Modifier = Modifier) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp), modifier = modifier) {
        Header(state = state)

        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f)),
            modifier = Modifier.fillMaxWidth().weight(1f),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Live Price", style = MaterialTheme.typography.titleMedium.copy(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)))
                PriceChart(points = state.pricePoints, modifier = Modifier.fillMaxWidth().weight(1f))
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.84f)),
            modifier = Modifier.fillMaxWidth().height(180.dp),
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text("Event Log", style = MaterialTheme.typography.titleMedium.copy(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)))
                Spacer(modifier = Modifier.height(8.dp))
                LazyColumn(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    items(state.logs.reversed()) { log ->
                        Text(log, style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)))
                    }
                }
            }
        }
    }
}

@Composable
private fun Header(state: DashboardUiState) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.82f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("MarketSim Dashboard", style = MaterialTheme.typography.headlineSmall.copy(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)))
            Text("${getPlatform().name} | ${state.statusText}", style = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                StatTile("Tick", state.currentTick.toString(), Modifier.weight(1f))
                StatTile("Last", state.lastPrice?.let { formatDecimal(it, 2) } ?: "-", Modifier.weight(1f))
                StatTile("Spread", state.spread?.let { formatDecimal(it, 3) } ?: "-", Modifier.weight(1f))
                StatTile("Trades", state.totalTrades.toString(), Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                StatTile("Lifecycle", state.lifecycle, Modifier.weight(1f))
                StatTile("Volume", state.volumeThisTick.toString(), Modifier.weight(1f))
                StatTile("Cum. Vol", state.cumulativeVolume.toString(), Modifier.weight(1f))
                StatTile("Open Orders", state.openOrders.toString(), Modifier.weight(1f))
            }
        }
    }
}

private fun formatDecimal(value: Double, decimals: Int): String {
    val scale = 10.0.pow(decimals)
    val rounded = round(value * scale) / scale
    return rounded.toString()
}

@Composable
private fun StatTile(label: String, value: String, modifier: Modifier = Modifier) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)),
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium.copy(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)))
            Text(value, style = MaterialTheme.typography.titleMedium.copy(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)))
        }
    }
}

@Composable
private fun ControlPanel(
    state: DashboardUiState,
    onStart: () -> Unit,
    onStop: () -> Unit,
    onReset: () -> Unit,
    onTotalTicksChange: (String) -> Unit,
    onTickDelayChange: (String) -> Unit,
    onRandomBuyersChange: (String) -> Unit,
    onRandomSellersChange: (String) -> Unit,
    onTrendFollowersChange: (String) -> Unit,
    onMarketMakersChange: (String) -> Unit,
    onMinPriceChange: (String) -> Unit,
    onMaxPriceChange: (String) -> Unit,
    onMaxQuantityChange: (String) -> Unit,
    onTrendWindowChange: (String) -> Unit,
    onTrendOrderQuantityChange: (String) -> Unit,
    onMakerSpreadChange: (String) -> Unit,
    onMakerOrderQuantityChange: (String) -> Unit,
    onFallbackPriceChange: (String) -> Unit,
    onPricingModeChange: (PricingMode) -> Unit,
    onClearingModeChange: (ClearingMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f)),
        modifier = modifier,
    ) {
        LazyColumn(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item { Text("Configuration", style = MaterialTheme.typography.titleLarge.copy(color = MaterialTheme.colorScheme.onSurface), ) }
            item {
                if (state.validationError != null) {
                    Text(state.validationError, color = MaterialTheme.colorScheme.error)
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(onClick = onStart, enabled = !state.isRunning, modifier = Modifier.weight(1f)) { Text("Start") }
                    OutlinedButton(onClick = onStop, enabled = state.isRunning, modifier = Modifier.weight(1f)) { Text("Stop") }
                    TextButton(onClick = onReset, modifier = Modifier.weight(1f)) { Text("Reset") }
                }
            }

            item { SectionTitle("Runtime") }
            item { NumberField("Total ticks", state.form.totalTicks, onTotalTicksChange, !state.isRunning) }
            item { NumberField("Tick delay (ms)", state.form.tickDelayMs, onTickDelayChange, !state.isRunning) }

            item { SectionTitle("Agents") }
            item { NumberField("Random buyers", state.form.randomBuyers, onRandomBuyersChange, !state.isRunning) }
            item { NumberField("Random sellers", state.form.randomSellers, onRandomSellersChange, !state.isRunning) }
            item { NumberField("Trend followers", state.form.trendFollowers, onTrendFollowersChange, !state.isRunning) }
            item { NumberField("Market makers", state.form.marketMakers, onMarketMakersChange, !state.isRunning) }

            item { SectionTitle("Price Range") }
            item { NumberField("Min price", state.form.minPrice, onMinPriceChange, !state.isRunning) }
            item { NumberField("Max price", state.form.maxPrice, onMaxPriceChange, !state.isRunning) }
            item { NumberField("Max quantity", state.form.maxQuantity, onMaxQuantityChange, !state.isRunning) }

            item { SectionTitle("Trend Follower") }
            item { NumberField("Trend window", state.form.trendWindow, onTrendWindowChange, !state.isRunning) }
            item { NumberField("Trend order qty", state.form.trendOrderQuantity, onTrendOrderQuantityChange, !state.isRunning) }

            item { SectionTitle("Market Maker") }
            item { NumberField("Maker spread", state.form.makerSpread, onMakerSpreadChange, !state.isRunning) }
            item { NumberField("Maker order qty", state.form.makerOrderQuantity, onMakerOrderQuantityChange, !state.isRunning) }
            item { NumberField("Fallback price", state.form.fallbackPrice, onFallbackPriceChange, !state.isRunning) }

            item { SectionTitle("Strategies") }
            item {
                EnumSelector(
                    label = "Pricing",
                    value = state.form.pricingMode,
                    values = PricingMode.entries,
                    enabled = !state.isRunning,
                    toLabel = { it.label },
                    onSelect = onPricingModeChange,
                )
            }
            item {
                EnumSelector(
                    label = "Clearing",
                    value = state.form.clearingMode,
                    values = ClearingMode.entries,
                    enabled = !state.isRunning,
                    toLabel = { it.label },
                    onSelect = onClearingModeChange,
                )
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium.copy(color = MaterialTheme.colorScheme.onSurface), maxLines = 1)
}

@Composable
private fun NumberField(label: String, value: String, onValueChange: (String) -> Unit, enabled: Boolean) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        enabled = enabled,
        singleLine = true,
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = Color.White,
            unfocusedTextColor = Color.White,
            focusedLabelColor = Color.White,
            unfocusedLabelColor = Color.White,
            cursorColor = Color.White,
            focusedBorderColor = Color(0xFF7CC4FA),
            unfocusedBorderColor = Color.White.copy(alpha = 0.6f),
        ),
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun <T> EnumSelector(
    label: String,
    value: T,
    values: List<T>,
    enabled: Boolean,
    toLabel: (T) -> String,
    onSelect: (T) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf(value) }

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(color = MaterialTheme.colorScheme.onSurface),
            maxLines = 1
        )
        Spacer(modifier = Modifier.height(6.dp))


        // Using horizontalScroll or FlowRow here might be needed if you have many values!
        FlowRow(
            modifier = Modifier
                .fillMaxWidth()
                .selectableGroup(),
            // horizontalArrangement handles the gap between items on the SAME row
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            // verticalArrangement handles the gap between DIFFERENT rows when they wrap
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            values.forEach { candidate ->
                val isSelected = (candidate == selected)

                OutlinedButton(
                    onClick = {
                        selected = candidate
                        onSelect(candidate)
                    },
                    // Notice we REMOVED Modifier.weight(1f) here so they size to their text naturally
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                        contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                    ),
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                    )
                ) {
                    Text(text = toLabel(candidate))
                }
            }
        }
    }
        
    
}