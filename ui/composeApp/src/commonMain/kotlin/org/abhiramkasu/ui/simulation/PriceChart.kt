package org.abhiramkasu.ui.simulation

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.onPointerEvent
import androidx.compose.ui.text.intl.Locale
import androidx.compose.ui.unit.dp
import io.github.koalaplot.core.style.LineStyle
import io.github.koalaplot.core.util.ExperimentalKoalaPlotApi
import io.github.koalaplot.core.xygraph.FloatLinearAxisModel
import io.github.koalaplot.core.xygraph.Point
import io.github.koalaplot.core.xygraph.XYGraph
import io.github.koalaplot.core.line.LinePlot
import io.github.koalaplot.core.util.toString

@OptIn(ExperimentalKoalaPlotApi::class, ExperimentalComposeUiApi::class)
@Composable
fun PriceChart(
    points: List<ChartPoint>,
    modifier: Modifier = Modifier,
) {
    val targetColor = if (points.size < 2) {
        MaterialTheme.colorScheme.primary
    } else {
        val lastPrice = points.last().price
        val prevPrice = points[points.size - 2].price
        if (lastPrice >= prevPrice) Color.Green else Color.Red
    }

    val animatedColor by animateColorAsState(targetColor, animationSpec = tween(200))
    val surfaceVariant = MaterialTheme.colorScheme.surfaceVariant
    
    val lineStyle = remember(animatedColor) {
        LineStyle(
            brush = SolidColor(animatedColor),
            strokeWidth = 2.dp
        )
    }

    Box(modifier = modifier.background(surfaceVariant.copy(alpha = 0.35f))) {
        if (points.size < 2) {
            Text(
                text = "Waiting for market ticks...",
                modifier = Modifier.align(Alignment.Center),
                color = Color.White,
                style = MaterialTheme.typography.bodyMedium,
            )
            return@Box
        }

        val minPrice = points.minOf { it.price }.toFloat()
        val maxPrice = points.maxOf { it.price }.toFloat()
        val minTick = points.minOf { it.tick }.toFloat()
        val maxTick = points.maxOf { it.tick }.toFloat()

        // Padding for the graph area
        val yRange = (maxPrice - minPrice).coerceAtLeast(1f)
        val xRange = (maxTick - minTick).coerceAtLeast(1f)
        val yBuffer = yRange * 0.1f
        val xBuffer = xRange * 0.05f
        
        val targetMinX = (minTick - xBuffer)
        val targetMaxX = (maxTick + xBuffer)
        val targetMinY = (minPrice - yBuffer)
        val targetMaxY = (maxPrice + yBuffer)

        val animatedMinX by animateFloatAsState(targetMinX, animationSpec = tween(300))
        val animatedMaxX by animateFloatAsState(targetMaxX, animationSpec = tween(300))
        val animatedMinY by animateFloatAsState(targetMinY, animationSpec = tween(300))
        val animatedMaxY by animateFloatAsState(targetMaxY, animationSpec = tween(300))

        val data = remember(points) { 
            points.map { Point(it.tick.toFloat(), it.price.toFloat()) }
        }

        XYGraph(
            xAxisModel = FloatLinearAxisModel(
                range = (0f)..(animatedMaxX),
            ),
            yAxisModel = FloatLinearAxisModel(
                range = (animatedMinY)..(animatedMaxY),
            ),
            modifier = Modifier.fillMaxSize().padding(16.dp),
            
        ) {
            LinePlot(
                data = data,
                lineStyle = lineStyle,
                    symbol = {
                        var isOver by remember { mutableStateOf(false) }
                        Box(modifier = Modifier.onPointerEvent(PointerEventType.Enter){ isOver = true }.onPointerEvent(
                            PointerEventType.Exit) { isOver = false}.background(color = animatedColor.copy(alpha = if (isOver) 1f else 0f)).clip(shape = if(isOver) RoundedCornerShape(4.dp) else CircleShape).padding(5.dp),  ){
                            
                            if (isOver){
                                
                            Text("$${it.y.toString(2)}", style = MaterialTheme.typography.bodyMedium.copy(color = Color.White.copy(alpha =if (isOver) 1f else 0f )))
                            }else {
                                Text("")
                            }
                            
                        }
                    }
            )
        }
        
        
        
    }
}
