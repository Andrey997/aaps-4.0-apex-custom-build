package app.aaps.ui.compose.skin.large

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.aaps.ui.compose.overview.graphs.AxisBounds
import app.aaps.ui.compose.overview.graphs.AxisRange
import app.aaps.ui.compose.overview.graphs.SECOND_TIER_ALPHA
import app.aaps.ui.compose.overview.graphs.niceAxisLabelValues
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/** Where values of an axis with [bounds] are on [area]. */
internal class StripScale(private val area: PlotArea, private val bounds: AxisBounds) {

    fun y(value: Double): Float = area.bottom - (area.bottom - area.top) * ((value - bounds.min) / (bounds.max - bounds.min)).toFloat()

    val zero: Float get() = y(0.0).coerceIn(area.top, area.bottom)
}

/** The parts of one side, inside the plot, as the standard graph draws them. */
internal fun DrawScope.drawStripParts(area: PlotArea, window: ChartWindow, parts: List<StripPart>, scale: StripScale, measurer: TextMeasurer, formatAmount: (Double) -> String) {
    clipRect(area.left, area.top, area.right, area.bottom) {
        parts.forEach { part ->
            when (part.style) {
                StripStyle.COLUMNS  -> drawColumns(area, window, part, scale)
                StripStyle.EXTENDED -> drawExtended(area, window, part, scale)
                else                -> drawSeriesLine(area, window, part, scale)
            }
        }
    }
    // The amounts of extended boluses over their line, at full colour, as a bolus on the BG graph
    parts.filter { it.style == StripStyle.EXTENDED }.forEach { part ->
        part.points.forEach { (time, amount) ->
            val text = formatAmount(amount)
            val layout = measurer.measure(text, TextStyle(fontSize = AMOUNT_TEXT_SP.sp))
            drawLabel(measurer, text, part.color, Offset(area.xAt(time, window), scale.y(amount) - layout.size.height), centerX = true, size = AMOUNT_TEXT_SP)
        }
    }
}

/** Each column reaches to the next point; the last has no width, as with the standard square line. */
private fun DrawScope.drawColumns(area: PlotArea, window: ChartWindow, part: StripPart, scale: StripScale) {
    val color = part.color.copy(alpha = COLUMN_ALPHA)
    part.points.zipWithNext().forEach { (point, next) ->
        if (point.second == 0.0) return@forEach
        val x = area.xAt(point.first, window)
        val y = scale.y(point.second)
        drawRect(color, Offset(x, min(y, scale.zero)), Size(area.xAt(next.first, window) - x, abs(scale.zero - y)))
    }
}

private fun DrawScope.drawExtended(area: PlotArea, window: ChartWindow, part: StripPart, scale: StripScale) {
    val (start, end) = part.points.first() to part.points.last()
    val y = scale.y(start.second)
    drawLine(part.color.copy(alpha = SECOND_TIER_ALPHA), Offset(area.xAt(start.first, window), y), Offset(area.xAt(end.first, window), y), strokeWidth = LINE_DP.dp.toPx())
}

private fun DrawScope.drawSeriesLine(area: PlotArea, window: ChartWindow, part: StripPart, scale: StripScale) {
    val points = part.points.map { Offset(area.xAt(it.first, window), scale.y(it.second)) }
    val line = Path()
    points.forEachIndexed { i, p ->
        if (i == 0) {
            line.moveTo(p.x, p.y)
            return@forEachIndexed
        }
        val previous = points[i - 1]
        // A step goes across first and then up or down, as the standard square and adaptive-step lines
        val step = part.style == StripStyle.STEP_AREA || (part.style == StripStyle.ADAPTIVE_AREA && abs(p.y - previous.y) > abs(p.x - previous.x))
        if (step) line.lineTo(p.x, previous.y)
        line.lineTo(p.x, p.y)
    }
    val withArea = part.style == StripStyle.STEP_AREA || part.style == StripStyle.ADAPTIVE_AREA || part.style == StripStyle.LINE_AREA
    if (withArea && points.size > 1) {
        val fill = Path().apply {
            addPath(line)
            lineTo(points.last().x, scale.zero)
            lineTo(points.first().x, scale.zero)
            close()
        }
        val top = points.minOf { it.y }
        drawPath(fill, Brush.verticalGradient(listOf(part.color.copy(alpha = AREA_ALPHA), Color.Transparent), startY = min(top, scale.zero), endY = max(top, scale.zero)))
    }
    val width = if (part.style == StripStyle.THIN_LINE) THIN_LINE_DP else LINE_DP
    drawPath(line, part.color.copy(alpha = SECOND_TIER_ALPHA), style = Stroke(width = width.dp.toPx()))
}

/**
 * The labels of an axis, on the round values the standard graph labels: left of the plot with a dotted grid line,
 * or for the right axis inside the plot at its right edge, in the colour of its series and with no grid line.
 */
internal fun DrawScope.drawStripAxis(
    area: PlotArea,
    range: AxisRange,
    scale: StripScale,
    bounds: AxisBounds,
    right: Boolean,
    color: Color,
    gridColor: Color,
    measurer: TextMeasurer,
    format: (Double) -> String
) {
    val labelHeight = measurer.measure("0", TextStyle(fontSize = AXIS_TEXT_SP.sp)).size.height.toFloat()
    val dots = PathEffect.dashPathEffect(floatArrayOf(1.dp.toPx(), 4.dp.toPx()))
    niceAxisLabelValues(bounds.min, bounds.max, area.bottom - area.top, labelHeight, range.min, range.max).forEach { value ->
        val y = scale.y(value)
        val text = format(value)
        if (right) {
            val width = measurer.measure(text, TextStyle(fontSize = AXIS_TEXT_SP.sp)).size.width
            drawLabel(measurer, text, color, Offset(area.right - width - 2.dp.toPx(), y), centerY = true, size = AXIS_TEXT_SP)
        } else {
            drawLine(gridColor, Offset(area.left, y), Offset(area.right, y), strokeWidth = 1.dp.toPx(), pathEffect = dots, cap = StrokeCap.Round)
            drawLabel(measurer, text, color, Offset(0f, y), centerY = true, size = AXIS_TEXT_SP)
        }
    }
}

/** The hour lines dotted through the graph and its bottom line solid, both in the grid colour. */
internal fun DrawScope.drawStripFrame(area: PlotArea, window: ChartWindow, hours: List<Long>, gridColor: Color) {
    val dots = PathEffect.dashPathEffect(floatArrayOf(1.dp.toPx(), 4.dp.toPx()))
    hours.forEach { time ->
        val x = area.xAt(time, window)
        drawLine(gridColor, Offset(x, area.top), Offset(x, area.bottom), strokeWidth = 1.dp.toPx(), pathEffect = dots, cap = StrokeCap.Round)
    }
    drawLine(gridColor, Offset(area.left, area.bottom), Offset(area.right, area.bottom), strokeWidth = 1.dp.toPx())
}

/** The fading area under a line starts at this strength, as on the standard graph. */
private const val AREA_ALPHA = 0.3f

/** The strength of a column, as on the standard graph. */
private const val COLUMN_ALPHA = 0.5f
private const val LINE_DP = 2f
private const val THIN_LINE_DP = 1.5f
private const val AXIS_TEXT_SP = 10
private const val AMOUNT_TEXT_SP = 12
