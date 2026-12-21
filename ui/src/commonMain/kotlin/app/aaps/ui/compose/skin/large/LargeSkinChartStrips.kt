package app.aaps.ui.compose.skin.large

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.aaps.core.interfaces.overview.graph.GraphConfig
import app.aaps.core.interfaces.overview.graph.SecondaryGraph
import app.aaps.core.interfaces.overview.graph.SeriesType
import app.aaps.core.interfaces.utils.DecimalFormatter
import app.aaps.core.ui.CoreUiStrings
import app.aaps.core.ui.compose.AapsTheme
import app.aaps.core.ui.compose.LocalDateUtil
import app.aaps.core.ui.compose.LocalDecimalFormatter
import app.aaps.core.ui.compose.rowAction
import app.aaps.core.ui.compose.stringResource
import app.aaps.ui.compose.overview.graphs.COLUMN_SERIES
import app.aaps.ui.compose.overview.graphs.CONFIGURABLE_SERIES
import app.aaps.ui.compose.overview.graphs.GraphSeriesBottomSheet
import app.aaps.ui.compose.overview.graphs.GraphViewModel
import app.aaps.ui.compose.overview.graphs.formatBolusLabel
import app.aaps.ui.compose.overview.graphs.graphAxes
import app.aaps.ui.compose.overview.graphs.graphSides
import app.aaps.ui.compose.overview.graphs.rememberSeriesColors
import app.aaps.ui.compose.overview.graphs.seriesListLabel
import kotlin.math.abs
import kotlin.math.round

/**
 * The graphs below the BG graph, by the rules of the standard look: the same settings, up to two series a graph, the
 * first against the left axis and the second against the right one unless they have one unit, the zeros of both axes
 * on one height, the colours and the line of every series as there. The graphs lie one under the other in one card,
 * in the time window of the BG graph, and move with it. Each graph has its name and its pencil at the bottom right;
 * "Add graph" under them opens the sheet of the standard look.
 */
@Composable
internal fun LargeChartStrips(vm: GraphViewModel, graphs: List<SecondaryGraph>, view: LargeChartView, selection: LargeChartSelection, editable: Boolean) {
    val palette = LocalLargeSkinPalette.current
    val readings = vm.bucketedDataFlow.collectAsStateWithLifecycle()
    val nowState = vm.nowTimestamp.collectAsStateWithLifecycle()
    val window = view.window(nowState.value)
    val data = stripData(vm)
    val colors = StripColors(rememberSeriesColors(), AapsTheme.elementColors.extendedBolus)
    val hours = hourMarks(window, LocalDateUtil.current).map { it.first }
    val measurer = rememberTextMeasurer()
    val decimalFormatter = LocalDecimalFormatter.current
    var editing by remember { mutableIntStateOf(-1) }

    if (graphs.isNotEmpty()) {
        Surface(shape = RoundedCornerShape(22.dp), color = palette.card, modifier = Modifier.fillMaxWidth()) {
            // The same side room as the BG graph, so the hours of all graphs are one under the other
            Column(modifier = Modifier.padding(start = 4.dp, end = 8.dp, top = 4.dp, bottom = 4.dp)) {
                graphs.forEachIndexed { index, graph ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(graph.height.dp - REMOVED_TIME_LABELS_HEIGHT)
                    ) {
                        Canvas(
                            modifier = Modifier
                                .fillMaxSize()
                                .chartGestures(view, selection, readings, nowState)
                        ) {
                            val area = plotArea(size.width, size.height, density, withRows = false)
                            val sides = graphSides(graph.series)
                            val left = StripSide.of(sides.left, data, colors, window)
                            val right = StripSide.of(sides.right, data, colors, window)
                            val axes = graphAxes(left.range, right.range)
                            val leftScale = StripScale(area, axes.left)
                            val rightScale = axes.right?.let { StripScale(area, it) }
                            fun format(value: Double) = axisText(value, decimalFormatter)
                            fun amount(value: Double) = formatBolusLabel(value, decimalFormatter)
                            drawFuture(area, window, nowState.value, palette)
                            drawStripFrame(area, window, hours, palette.divider)
                            left.range?.let { drawStripAxis(area, it, leftScale, axes.left, right = false, palette.text, palette.divider, measurer, ::format) }
                            // Columns are drawn first, so the line of the other axis stays on top of them
                            val rightFirst = sides.right.any { it in COLUMN_SERIES }
                            if (rightFirst && rightScale != null) drawStripParts(area, window, right.parts, rightScale, measurer, ::amount)
                            drawStripParts(area, window, left.parts, leftScale, measurer, ::amount)
                            if (!rightFirst && rightScale != null) drawStripParts(area, window, right.parts, rightScale, measurer, ::amount)
                            val rightRange = right.range
                            if (rightRange != null && rightScale != null && axes.right != null) {
                                drawStripAxis(area, rightRange, rightScale, axes.right, right = true, colors.series.colorFor(sides.right.first()), palette.divider, measurer, ::format)
                            }
                            selection.reading?.let { r ->
                                val x = area.xAt(r.timestamp, window)
                                drawLine(palette.text.copy(alpha = 0.5f), Offset(x, area.top), Offset(x, area.bottom))
                            }
                        }
                        StripName(
                            name = seriesListLabel(graph.series),
                            onEdit = if (editable) ({ editing = index }) else null,
                            modifier = Modifier.align(Alignment.BottomEnd)
                        )
                    }
                }
            }
        }
    }
    if (editing in graphs.indices) LargeGraphEditSheet(vm, editing) { editing = -1 }
    if (editable && graphs.size < GraphConfig.MAX_SECONDARY_GRAPHS) LargeAddGraph(vm)
}

/** The name of a graph and its pencil, as on the standard graphs. No pencil in simple mode. */
@Composable
private fun StripName(name: String, onEdit: (() -> Unit)?, modifier: Modifier) {
    val palette = LocalLargeSkinPalette.current
    Row(verticalAlignment = Alignment.CenterVertically, modifier = modifier.padding(end = 4.dp)) {
        Text(text = name, style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
        if (onEdit != null) {
            IconButton(onClick = onEdit, modifier = Modifier.size(EDIT_BUTTON_SIZE)) {
                Icon(Icons.Filled.Edit, contentDescription = rowAction(CoreUiStrings.switch_to_edit, name), tint = palette.textMuted, modifier = Modifier.size(16.dp))
            }
        }
    }
}

/** "Add graph" of the standard look: the sheet for a new graph, which is added when the sheet closes with a series. */
@Composable
private fun LargeAddGraph(vm: GraphViewModel) {
    var open by remember { mutableStateOf(false) }
    TextButton(onClick = { open = true }, modifier = Modifier.fillMaxWidth()) {
        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(4.dp))
        Text(stringResource(CoreUiStrings.graph_add), style = MaterialTheme.typography.labelMedium)
    }
    if (!open) return
    var series by remember { mutableStateOf(emptyList<SeriesType>()) }
    var height by remember { mutableIntStateOf(GraphConfig.DEFAULT_GRAPH_HEIGHT_DP) }
    GraphSeriesBottomSheet(
        title = stringResource(CoreUiStrings.graph_new),
        selectedSeries = series,
        availableSeries = CONFIGURABLE_SERIES,
        height = height,
        onHeightChange = { height = it },
        onToggle = { type -> series = withToggled(series, type) },
        onDismiss = {
            val config = vm.graphConfigFlow.value
            if (series.isNotEmpty() && config.secondaryGraphs.size < GraphConfig.MAX_SECONDARY_GRAPHS) {
                vm.updateGraphConfig(config.copy(secondaryGraphs = config.secondaryGraphs + SecondaryGraph(series, height)))
            }
            open = false
        }
    )
}

/** [series] with [type] turned on or off; at most two, the oldest goes, as in the standard look. */
internal fun withToggled(series: List<SeriesType>, type: SeriesType): List<SeriesType> =
    if (type in series) series - type else (series + type).takeLast(2)

/** An axis label: whole values whole, the others with as few decimals as they need, up to two. */
internal fun axisText(value: Double, decimalFormatter: DecimalFormatter): String = when {
    isWhole(value)      -> decimalFormatter.to0Decimal(value)
    isWhole(value * 10) -> decimalFormatter.to1Decimal(value)
    else                -> decimalFormatter.to2Decimal(value)
}

/** The labels are multiples of a step, such as 3 x 0.1, which is not exactly 0.3 in a Double. */
private fun isWhole(value: Double): Boolean = abs(value - round(value)) < WHOLE_EPSILON

/** What the graphs below BG are drawn from: every series, as the view model gives it. */
@Composable
private fun stripData(vm: GraphViewModel): StripData {
    val iob by vm.iobGraphFlow.collectAsStateWithLifecycle()
    val absIob by vm.absIobGraphFlow.collectAsStateWithLifecycle()
    val cob by vm.cobGraphFlow.collectAsStateWithLifecycle()
    val activity by vm.activityGraphFlow.collectAsStateWithLifecycle()
    val bgi by vm.bgiGraphFlow.collectAsStateWithLifecycle()
    val deviations by vm.deviationsGraphFlow.collectAsStateWithLifecycle()
    val ratio by vm.ratioGraphFlow.collectAsStateWithLifecycle()
    val varSens by vm.varSensGraphFlow.collectAsStateWithLifecycle()
    val devSlope by vm.devSlopeGraphFlow.collectAsStateWithLifecycle()
    val heartRate by vm.heartRateGraphFlow.collectAsStateWithLifecycle()
    val steps by vm.stepsGraphFlow.collectAsStateWithLifecycle()
    val treatments by vm.treatmentGraphFlow.collectAsStateWithLifecycle()
    return StripData(
        iob = iob.iob,
        absIob = absIob.absIob,
        cob = cob.cob,
        activity = listOf(activity.activity, activity.activityPrediction),
        bgi = listOf(bgi.bgi, bgi.bgiPrediction),
        deviations = deviations.deviations,
        ratio = ratio.ratio,
        varSens = varSens.varSens,
        devSlopeMax = devSlope.dsMax,
        devSlopeMin = devSlope.dsMin,
        heartRate = heartRate.segments,
        steps = steps.steps,
        extended = treatments.extendedBoluses
    )
}

/** The graphs below BG have no time labels, as on the standard look: they are this much lower than their setting. */
private val REMOVED_TIME_LABELS_HEIGHT = 10.dp
private val EDIT_BUTTON_SIZE = 28.dp
private const val WHOLE_EPSILON = 1e-6
