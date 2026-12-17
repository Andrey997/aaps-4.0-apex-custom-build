package app.aaps.ui.compose.skin.large

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.aaps.core.interfaces.overview.graph.GraphDataPoint
import app.aaps.core.interfaces.overview.graph.SecondaryGraph
import app.aaps.core.interfaces.overview.graph.SeriesType
import app.aaps.core.ui.CoreUiStrings
import app.aaps.core.keys.interfaces.TextRef
import app.aaps.core.ui.compose.LocalDecimalFormatter
import app.aaps.core.ui.compose.rowAction
import app.aaps.core.ui.compose.stringResource
import app.aaps.ui.compose.overview.graphs.GraphViewModel
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/** One series drawn in a strip: its points, and bars instead of a line where the sign matters most. */
private class StripSeries(val type: SeriesType, val points: List<GraphDataPoint>, val color: Color, val bars: Boolean = false)

/**
 * The graphs below the BG graph, the same set and the same heights as in the standard look (the graph settings are
 * shared). They are under the first screen, as in the standard look: the screen scrolls to them. Each graph is a
 * card with its names and its pencil lying over the top of it, and its scale at the left in white; its series are drawn in the same time window as the BG graph and move with it, each
 * to its own scale, with a line at zero when the values go both ways. Deviations are bars: green over zero, red
 * under it.
 */
@Composable
internal fun LargeChartStrips(vm: GraphViewModel, graphs: List<SecondaryGraph>, view: LargeChartView, selection: LargeChartSelection, editable: Boolean) {
    if (graphs.isEmpty()) return
    val palette = LocalLargeSkinPalette.current
    val readings = vm.bucketedDataFlow.collectAsStateWithLifecycle()
    val nowState = vm.nowTimestamp.collectAsStateWithLifecycle()
    val window = view.window(nowState.value)
    val iob by vm.iobGraphFlow.collectAsStateWithLifecycle()
    val absIob by vm.absIobGraphFlow.collectAsStateWithLifecycle()
    val cob by vm.cobGraphFlow.collectAsStateWithLifecycle()
    val activity by vm.activityGraphFlow.collectAsStateWithLifecycle()
    val bgi by vm.bgiGraphFlow.collectAsStateWithLifecycle()
    val deviations by vm.deviationsGraphFlow.collectAsStateWithLifecycle()
    val ratio by vm.ratioGraphFlow.collectAsStateWithLifecycle()
    val devSlope by vm.devSlopeGraphFlow.collectAsStateWithLifecycle()
    val varSens by vm.varSensGraphFlow.collectAsStateWithLifecycle()
    val heartRate by vm.heartRateGraphFlow.collectAsStateWithLifecycle()
    val steps by vm.stepsGraphFlow.collectAsStateWithLifecycle()

    fun seriesOf(type: SeriesType): List<StripSeries> {
        val color = seriesColor(type, palette)
        return when (type) {
            SeriesType.IOB             -> listOf(StripSeries(type, iob.iob, color))
            SeriesType.ABS_IOB         -> listOf(StripSeries(type, absIob.absIob, color))
            SeriesType.COB             -> listOf(StripSeries(type, cob.cob, color))
            SeriesType.ACTIVITY        -> listOf(StripSeries(type, activity.activity, color))
            SeriesType.BGI             -> listOf(StripSeries(type, bgi.bgi, color))
            SeriesType.DEVIATIONS      -> listOf(StripSeries(type, deviations.deviations.map { GraphDataPoint(it.timestamp, it.value) }, color, bars = true))
            SeriesType.SENSITIVITY     -> listOf(StripSeries(type, ratio.ratio, color))
            SeriesType.VAR_SENSITIVITY -> listOf(StripSeries(type, varSens.varSens, color))
            SeriesType.DEV_SLOPE       -> listOf(StripSeries(type, devSlope.dsMax, color), StripSeries(type, devSlope.dsMin, palette.low))
            SeriesType.HEART_RATE      -> listOf(StripSeries(type, heartRate.segments.flatten(), color))
            SeriesType.STEPS           -> listOf(StripSeries(type, steps.steps, color, bars = true))
            SeriesType.PREDICTIONS     -> emptyList()
        }
    }

    val measurer = rememberTextMeasurer()
    val decimalFormatter = LocalDecimalFormatter.current
    // Small values with one decimal, as IOB; large ones whole, as steps and heart rate
    fun formatScale(value: Double): String = if (abs(value) < 10.0) decimalFormatter.to1Decimal(value) else decimalFormatter.to0Decimal(value)

    var editing by remember { mutableIntStateOf(-1) }
    graphs.forEachIndexed { index, graph ->
        val types = graph.series
        val series = types.flatMap { seriesOf(it) }.map { s -> StripSeries(s.type, s.points.filter { it.timestamp in window.start..window.end }, s.color, s.bars) }
        LargeCard(contentPadding = 4.dp, spacing = 0.dp) {
            // The names and the pencil lie over the graph, so the graph has all the height of its setting
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(graph.height.dp)
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .chartGestures(view, selection, readings, nowState)
                ) {
                    val area = plotArea(size.width, size.height, density, withRows = false).copy(top = NAMES_ROOM_DP.dp.toPx())
                    series.firstOrNull { it.points.isNotEmpty() }?.let { drawStripScale(area, StripRange.of(it.points), palette, measurer, ::formatScale) }
                    series.forEach { drawStripSeries(area, window, it, palette) }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(start = Y_LABELS_WIDTH + 4.dp, top = 1.dp)
                ) {
                    types.forEach { type ->
                        Text(
                            text = stringResource(seriesShortName(type)),
                            color = seriesColor(type, palette),
                            fontSize = 11.sp,
                            lineHeight = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                // The pencil of the standard look: the series, the height, remove the graph. Not in simple mode.
                if (editable) {
                    IconButton(
                        onClick = { editing = index },
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(32.dp)
                    ) {
                        Icon(Icons.Filled.Edit, contentDescription = rowAction(CoreUiStrings.switch_to_edit, types.map { stringResource(seriesShortName(it)) }.joinToString(" / ")), tint = palette.textMuted, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
    if (editing in graphs.indices) LargeGraphEditSheet(vm, editing) { editing = -1 }
}

/** The value range of a series on its strip: from its lowest to its highest value, zero always in it. */
private class StripRange(val low: Double, val high: Double) {

    fun yAt(area: PlotArea, value: Double): Float = area.bottom - (area.bottom - area.top) * ((value - low) / (high - low)).toFloat()

    companion object {

        fun of(points: List<GraphDataPoint>): StripRange {
            val low = min(0.0, points.minOf { it.value })
            val high = max(0.0, points.maxOf { it.value }).takeIf { it > low } ?: (low + 1.0)
            return StripRange(low, high)
        }
    }
}

/** The scale at the left of a strip in white, as on the BG graph: the highest value, zero and the lowest under zero. */
private fun DrawScope.drawStripScale(area: PlotArea, range: StripRange, palette: LargeSkinPalette, measurer: TextMeasurer, format: (Double) -> String) {
    listOfNotNull(range.high, 0.0, range.low.takeIf { it < 0.0 }).forEach { value ->
        val y = range.yAt(area, value)
        drawLine(palette.divider, Offset(area.left, y), Offset(area.right, y), strokeWidth = 1f)
        drawLabel(measurer, format(value), palette.text, Offset(0f, y), centerY = true, size = 10)
    }
}

private fun DrawScope.drawStripSeries(area: PlotArea, window: ChartWindow, series: StripSeries, palette: LargeSkinPalette) {
    val points = series.points.sortedBy { it.timestamp }
    if (points.isEmpty()) return
    val range = StripRange.of(points)
    fun yAt(value: Double): Float = range.yAt(area, value)
    val zero = yAt(0.0)
    if (series.bars) {
        val width = 3.dp.toPx()
        points.forEach { p ->
            val y = yAt(p.value)
            val color = if (series.type == SeriesType.DEVIATIONS && p.value < 0) palette.low else series.color
            drawRect(color, Offset(area.xAt(p.timestamp, window) - width / 2f, min(y, zero)), Size(width, abs(zero - y)))
        }
        return
    }
    val line = Path()
    points.forEachIndexed { i, p ->
        val x = area.xAt(p.timestamp, window)
        if (i == 0) line.moveTo(x, yAt(p.value)) else line.lineTo(x, yAt(p.value))
    }
    val fill = Path().apply {
        addPath(line)
        lineTo(area.xAt(points.last().timestamp, window), zero)
        lineTo(area.xAt(points.first().timestamp, window), zero)
        close()
    }
    drawPath(fill, series.color.copy(alpha = 0.18f))
    drawPath(line, series.color, style = Stroke(width = 1.8.dp.toPx()))
}

/** The short name of a series, as the standard graphs name them. */
private fun seriesShortName(type: SeriesType): TextRef = when (type) {
    SeriesType.IOB             -> CoreUiStrings.iob
    SeriesType.ABS_IOB         -> CoreUiStrings.abs_insulin_shortname
    SeriesType.COB             -> CoreUiStrings.cob
    SeriesType.BGI             -> CoreUiStrings.bgi_shortname
    SeriesType.DEVIATIONS      -> CoreUiStrings.deviation_shortname
    SeriesType.SENSITIVITY     -> CoreUiStrings.sensitivity_shortname
    SeriesType.VAR_SENSITIVITY -> CoreUiStrings.variable_sensitivity_shortname
    SeriesType.DEV_SLOPE       -> CoreUiStrings.devslope_shortname
    SeriesType.HEART_RATE      -> CoreUiStrings.heartRate_shortname
    SeriesType.STEPS           -> CoreUiStrings.steps_shortname
    SeriesType.ACTIVITY        -> CoreUiStrings.activity_shortname
    SeriesType.PREDICTIONS     -> CoreUiStrings.predictions_shortname
}

/** Room over a strip for the names of its series. */
private const val NAMES_ROOM_DP = 16f
