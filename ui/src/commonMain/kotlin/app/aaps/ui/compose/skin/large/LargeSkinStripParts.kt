package app.aaps.ui.compose.skin.large

import androidx.compose.ui.graphics.Color
import app.aaps.core.interfaces.overview.graph.DeviationDataPoint
import app.aaps.core.interfaces.overview.graph.DeviationType
import app.aaps.core.interfaces.overview.graph.ExtendedBolusGraphPoint
import app.aaps.core.interfaces.overview.graph.GraphDataPoint
import app.aaps.core.interfaces.overview.graph.SeriesType
import app.aaps.ui.compose.overview.graphs.AxisRange
import app.aaps.ui.compose.overview.graphs.COLUMN_SERIES
import app.aaps.ui.compose.overview.graphs.SeriesColors
import app.aaps.ui.compose.overview.graphs.axisRange
import app.aaps.ui.compose.overview.graphs.axisRuleOf
import app.aaps.ui.compose.overview.graphs.deviationColor
import app.aaps.ui.compose.overview.graphs.processStepsColumns
import app.aaps.ui.compose.overview.graphs.timestampToX

/** How a part of a series is drawn, the way the standard graphs below BG draw it. */
internal enum class StripStyle {

    /** A step line with a fading area under it: IOB, absolute IOB. */
    STEP_AREA,

    /** A step on a steep change, else a straight line, with a fading area: COB. */
    ADAPTIVE_AREA,

    /** A straight line with a fading area: activity, BGI. */
    LINE_AREA,

    /** A line only: sensitivity, variable sensitivity, deviation slope. */
    LINE,

    /** A thin line only: heart rate. */
    THIN_LINE,

    /** Columns, each up to the next point: deviations, steps. */
    COLUMNS,

    /** A level line with its amount at both ends: an extended bolus on the IOB graph. */
    EXTENDED
}

/** One drawn part of a series: its points as (time, value) in time order. */
internal class StripPart(val style: StripStyle, val color: Color, val points: List<Pair<Long, Double>>)

/** What the graphs below BG are drawn from, as the graph view model gives it. */
internal class StripData(
    val iob: List<GraphDataPoint> = emptyList(),
    val absIob: List<GraphDataPoint> = emptyList(),
    val cob: List<GraphDataPoint> = emptyList(),
    val activity: List<List<GraphDataPoint>> = emptyList(),
    val bgi: List<List<GraphDataPoint>> = emptyList(),
    val deviations: List<DeviationDataPoint> = emptyList(),
    val ratio: List<GraphDataPoint> = emptyList(),
    val varSens: List<GraphDataPoint> = emptyList(),
    val devSlopeMax: List<GraphDataPoint> = emptyList(),
    val devSlopeMin: List<GraphDataPoint> = emptyList(),
    val heartRate: List<List<GraphDataPoint>> = emptyList(),
    val steps: List<GraphDataPoint> = emptyList(),
    val extended: List<ExtendedBolusGraphPoint> = emptyList()
)

/** The colours of the parts that are not the colour of their series. */
internal class StripColors(val series: SeriesColors, val extendedBolus: Color)

/**
 * The parts of series [type] between [from] and [to], with the data and the rules of the standard graph: the
 * sensitivity shifted to 100 %, the deviations in one column set per type, the heart rate broken where the watch sent
 * nothing, the steps as columns that end when the watch sent nothing. Parts with no points are left out.
 */
internal fun stripParts(type: SeriesType, data: StripData, colors: StripColors, from: Long, to: Long): List<StripPart> {
    val color = colors.series.colorFor(type)
    fun shown(points: List<GraphDataPoint>): List<Pair<Long, Double>> =
        points.filter { it.timestamp in from..to && it.value.isFinite() }.sortedBy { it.timestamp }.map { it.timestamp to it.value }
    fun part(style: StripStyle, points: List<GraphDataPoint>, partColor: Color = color) = StripPart(style, partColor, shown(points))
    val parts = when (type) {
        SeriesType.IOB             -> listOf(part(StripStyle.STEP_AREA, data.iob)) + data.extended
            .filter { it.timestamp <= to && it.timestamp + it.duration >= from && it.duration > 0 }
            .map { StripPart(StripStyle.EXTENDED, colors.extendedBolus, listOf(maxOf(it.timestamp, from) to it.amount, minOf(it.timestamp + it.duration, to) to it.amount)) }

        SeriesType.ABS_IOB         -> listOf(part(StripStyle.STEP_AREA, data.absIob))
        SeriesType.COB             -> listOf(part(StripStyle.ADAPTIVE_AREA, data.cob))
        SeriesType.ACTIVITY        -> data.activity.map { part(StripStyle.LINE_AREA, it) }
        SeriesType.BGI             -> data.bgi.map { part(StripStyle.LINE_AREA, it) }
        SeriesType.DEVIATIONS      -> deviationParts(data.deviations, from, to)
        SeriesType.SENSITIVITY     -> listOf(part(StripStyle.LINE, data.ratio.map { GraphDataPoint(it.timestamp, it.value + 100.0) }))
        SeriesType.VAR_SENSITIVITY -> listOf(part(StripStyle.LINE, data.varSens))
        SeriesType.DEV_SLOPE       -> listOf(part(StripStyle.LINE, data.devSlopeMax), part(StripStyle.LINE, data.devSlopeMin, DEV_SLOPE_MIN_COLOR))
        // One line per stretch, at most one reading a minute, as on the standard graph
        SeriesType.HEART_RATE      -> data.heartRate.map { segment -> part(StripStyle.THIN_LINE, segment.distinctBy { it.timestamp / MINUTE_MS }) }
        SeriesType.STEPS           -> listOf(StripPart(StripStyle.COLUMNS, color, stepColumns(data.steps, from, to)))
        SeriesType.PREDICTIONS     -> emptyList()
    }
    return parts.filter { it.points.isNotEmpty() }
}

/** One column set per deviation type: the value where the point has that type, 0 elsewhere, as on the standard graph. */
private fun deviationParts(deviations: List<DeviationDataPoint>, from: Long, to: Long): List<StripPart> {
    val shown = deviations.filter { it.timestamp in from..to && it.value.isFinite() }.sortedBy { it.timestamp }.distinctBy { it.timestamp / MINUTE_MS }
    return DeviationType.entries.mapNotNull { type ->
        val points = shown.map { it.timestamp to if (it.deviationType == type) it.value else 0.0 }
        if (points.any { it.second != 0.0 }) StripPart(StripStyle.COLUMNS, deviationColor(type), points) else null
    }
}

/** The step columns of the standard graph, turned from its minutes back into times. */
private fun stepColumns(steps: List<GraphDataPoint>, from: Long, to: Long): List<Pair<Long, Double>> =
    processStepsColumns(steps, from, 0.0, timestampToX(to, from)).map { (x, value) -> from + (x * MINUTE_MS).toLong() to value }

/** The series of one side of a graph, columns first so a line stays on top, and the axis range of what [window] shows. */
internal class StripSide(val parts: List<StripPart>, val range: AxisRange?) {

    companion object {

        fun of(types: List<SeriesType>, data: StripData, colors: StripColors, window: ChartWindow): StripSide {
            val parts = types.sortedBy { it !in COLUMN_SERIES }.flatMap { stripParts(it, data, colors, window.start - EDGE_MS, window.end + EDGE_MS) }
            val values = parts.flatMap { part -> part.points.filter { it.first in window.start..window.end }.map { it.second } }
            return StripSide(parts, types.firstOrNull()?.let { axisRange(axisRuleOf(it), values) })
        }
    }
}

/** DevSlope min line, magenta, as on the standard graph. */
private val DEV_SLOPE_MIN_COLOR = Color(0xFFFF00FF)
private const val MINUTE_MS = 60_000L

/** The series are taken this far past the edges of the window, so a line runs on to the edge. */
private const val EDGE_MS = 30 * MINUTE_MS
