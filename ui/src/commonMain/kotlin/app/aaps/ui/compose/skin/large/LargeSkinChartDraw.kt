package app.aaps.ui.compose.skin.large

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.aaps.core.interfaces.overview.graph.BasalGraphData
import app.aaps.core.interfaces.overview.graph.BgDataPoint
import app.aaps.core.interfaces.overview.graph.BolusType
import app.aaps.core.interfaces.overview.graph.GraphDataPoint
import app.aaps.core.interfaces.overview.graph.TreatmentGraphData
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** The time shown on the graph. */
internal data class ChartWindow(val start: Long, val end: Long)

/**
 * Where the graph draws. Left of [left] are the bound labels, above [top] room for the dose of a bolus at a high
 * value. Under [bottom] is the belt of events, [belt] high, and under it the hours.
 */
internal data class PlotArea(val left: Float, val top: Float, val right: Float, val bottom: Float, val belt: Float = 0f) {

    fun xAt(timestamp: Long, window: ChartWindow): Float =
        left + (right - left) * ((timestamp - window.start).toFloat() / (window.end - window.start))

    fun timeAt(x: Float, window: ChartWindow): Long =
        window.start + ((x - left) / (right - left) * (window.end - window.start)).toLong()

    fun yAt(value: Double, scale: BgScale): Float =
        bottom - (bottom - top) * ((value - scale.min) / (scale.max - scale.min)).toFloat().coerceIn(0f, 1f)
}

internal fun plotArea(width: Float, height: Float, density: Float, withRows: Boolean = true): PlotArea = PlotArea(
    left = Y_LABELS_WIDTH.value * density,
    top = (if (withRows) LABEL_ROOM_DP else 2f) * density,
    right = width - 2f * density,
    bottom = height - (if (withRows) TIME_AXIS_DP + BELT_DP else 2f) * density,
    belt = if (withRows) BELT_DP * density else 0f
)

/**
 * The BG range of the graph, fitted to the values shown: from a bit under the lowest value to a bit over the
 * highest, so the curve uses all the height. Both bounds of the range always stay in it.
 */
internal data class BgScale(val min: Double, val max: Double) {

    companion object {

        fun of(lowMark: Double, highMark: Double, readings: List<BgDataPoint>, predictions: List<BgDataPoint>, mgdl: Boolean): BgScale {
            val values = readings.map { it.value } + predictions.map { it.value }
            val top = max(highMark, values.maxOrNull() ?: highMark)
            val bottom = min(lowMark, values.minOrNull() ?: lowMark)
            val span = top - bottom
            // Under the lowest value there is room for the basal, so a low reading is not lost in it
            val low = max(0.0, bottom - span * BASAL_ROOM_SHARE)
            // Over the highest value room for the SMB and bolus marks, and the top on a line of the scale, so the
            // highest values have a number over them
            val high = top + span * MARGIN_SHARE
            val step = axisStep(high - low, mgdl)
            return BgScale(low, ceil(high / step) * step)
        }

        private const val MARGIN_SHARE = 0.12
        private const val BASAL_ROOM_SHARE = 0.4
    }
}

/**
 * The BG numbers at the left in white, with faint lines across, and the bounds of the range as dashed lines in their
 * colours with their values. Only the readings take the zone colours.
 */
internal fun DrawScope.drawBgAxis(
    area: PlotArea,
    scale: BgScale,
    lowMark: Double,
    highMark: Double,
    mgdl: Boolean,
    format: (Double) -> String,
    palette: LargeSkinPalette,
    labels: ZoneLabels,
    measurer: TextMeasurer
) {
    val high = area.yAt(highMark, scale)
    val low = area.yAt(lowMark, scale)
    val room = 14.dp.toPx()
    val step = axisStep(scale.max - scale.min, mgdl)
    var value = ceil(scale.min / step) * step
    // A little over the top, so the line at the top is not lost to rounding
    while (value <= scale.max + step / 1000) {
        val y = area.yAt(value, scale)
        if (abs(y - high) > room && abs(y - low) > room && y >= area.top - 1f) {
            drawLine(palette.divider, Offset(area.left, y), Offset(area.right, y), strokeWidth = 1f)
            drawLabel(measurer, format(value), palette.text, Offset(0f, y), centerY = true)
        }
        value += step
    }
    val dash = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx()))
    drawLine(palette.high.copy(alpha = 0.7f), Offset(area.left, high), Offset(area.right, high), strokeWidth = 1.dp.toPx(), pathEffect = dash)
    drawLine(palette.low.copy(alpha = 0.7f), Offset(area.left, low), Offset(area.right, low), strokeWidth = 1.dp.toPx(), pathEffect = dash)
    drawLabel(measurer, labels.high, palette.text, Offset(0f, high), centerY = true, bold = true)
    drawLabel(measurer, labels.low, palette.text, Offset(0f, low), centerY = true, bold = true)
}

internal data class ZoneLabels(val high: String, val low: String)

/** The future, from now to the end of the window, on a slightly lighter ground, so the predictions are not taken for readings. */
internal fun DrawScope.drawFuture(area: PlotArea, window: ChartWindow, now: Long, palette: LargeSkinPalette) {
    val x = area.xAt(now, window).coerceIn(area.left, area.right)
    if (x < area.right) drawRect(palette.text.copy(alpha = 0.05f), Offset(x, area.top), Size(area.right - x, area.bottom - area.top))
    if (x > area.left && x < area.right) drawLine(palette.textMuted.copy(alpha = 0.6f), Offset(x, area.top), Offset(x, area.bottom), strokeWidth = 1.dp.toPx())
}

/**
 * The highest basal rate in the window, of the pump or of the profile. The basal has its own scale, not the BG one:
 * this rate is drawn at a quarter of the height and its value is written over it.
 */
internal fun visibleBasalMax(basal: BasalGraphData, window: ChartWindow, now: Long): Double =
    max(
        basalSteps(basal.actualBasal, window, min(now, window.end)).maxOfOrNull { it.rate } ?: 0.0,
        basalSteps(basal.profileBasal, window, window.end).maxOfOrNull { it.rate } ?: 0.0
    )

/**
 * The basal as the standard graph draws it: from the bottom up, the highest rate in the window at a quarter of the
 * height, with its value as [topLabel] over it. What the pump gives is a solid step line with a light fill under it;
 * the basal of the profile is a dashed step line over it, so a temp basal is seen as the gap between the two.
 */
internal fun DrawScope.drawBasal(
    area: PlotArea,
    window: ChartWindow,
    now: Long,
    basal: BasalGraphData,
    top: Double,
    topLabel: String,
    palette: LargeSkinPalette,
    measurer: TextMeasurer
) {
    if (top <= 0.0) return
    val maxHeight = (area.bottom - area.top) * BASAL_SHARE
    val yOf = { rate: Double -> area.bottom - (rate / top).toFloat().coerceIn(0f, 1f) * maxHeight }
    val actualSteps = basalSteps(basal.actualBasal, window, min(now, window.end))
    val actual = stepPath(actualSteps, area, window, yOf)
    if (actual != null) {
        val fill = Path().apply {
            addPath(actual.path)
            lineTo(actual.endX, area.bottom)
            lineTo(actual.startX, area.bottom)
            close()
        }
        drawPath(fill, palette.basalLabel.copy(alpha = 0.15f))
        drawPath(actual.path, palette.basalLabel.copy(alpha = 0.8f), style = Stroke(width = 1.5.dp.toPx()))
    }
    val profileSteps = basalSteps(basal.profileBasal, window, window.end)
    stepPath(profileSteps, area, window, yOf)?.let {
        drawPath(it.path, palette.basalLabel, style = Stroke(width = 1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx()))))
    }
    // The value of the highest step, inside it under its top: the basal height is not read on the BG numbers, and
    // the number stays clear of the marks over the basal
    (actualSteps + profileSteps).maxByOrNull { it.rate }?.let { step ->
        val x = (area.xAt(step.from, window) + area.xAt(step.to, window)) / 2f
        drawLabel(measurer, topLabel, palette.basalLabel, Offset(x, yOf(step.rate) + 2.dp.toPx()), centerX = true, size = 10)
    }
}

/** One rate of a step line, from [from] to [to]. */
internal data class BasalStep(val from: Long, val to: Long, val rate: Double)

/** The rates in the window: each rate holds until the next one, the last until [until]. */
internal fun basalSteps(points: List<GraphDataPoint>, window: ChartWindow, until: Long): List<BasalStep> {
    val sorted = points.sortedBy { it.timestamp }
    return sorted.mapIndexedNotNull { i, p ->
        val from = max(p.timestamp, window.start)
        val to = min(sorted.getOrNull(i + 1)?.timestamp ?: until, until)
        if (to > from) BasalStep(from, to, p.value) else null
    }
}

private class StepPath(val path: Path, val startX: Float, val endX: Float)

private fun stepPath(steps: List<BasalStep>, area: PlotArea, window: ChartWindow, yOf: (Double) -> Float): StepPath? {
    if (steps.isEmpty()) return null
    val path = Path()
    steps.forEachIndexed { i, step ->
        val y = yOf(step.rate)
        val x1 = area.xAt(step.from, window)
        if (i == 0) path.moveTo(x1, y) else path.lineTo(x1, y)
        path.lineTo(area.xAt(step.to, window), y)
    }
    return StepPath(path, area.xAt(steps.first().from, window), area.xAt(steps.last().to, window))
}

/** A faint line for each hour mark through the graph and the belt, and the hour under them. */
internal fun DrawScope.drawHours(area: PlotArea, window: ChartWindow, hours: List<Pair<Long, String>>, palette: LargeSkinPalette, measurer: TextMeasurer) {
    hours.forEach { (timestamp, label) ->
        val x = area.xAt(timestamp, window)
        drawLine(palette.divider, Offset(x, area.top), Offset(x, area.bottom + area.belt), strokeWidth = 1f)
        drawLabel(measurer, label, palette.text, Offset(x, area.bottom + area.belt + 2.dp.toPx()), centerX = true)
    }
}

/** Where the BG curve is at a time: the reading nearest to it, or null with none within [NEAR_MS]. */
internal class CurveAt(readings: List<BgDataPoint>, private val area: PlotArea, private val scale: BgScale) {

    private val sorted = readings.sortedBy { it.timestamp }

    fun y(timestamp: Long): Float? {
        val nearest = sorted.minByOrNull { abs(it.timestamp - timestamp) } ?: return null
        return if (abs(nearest.timestamp - timestamp) <= NEAR_MS) area.yAt(nearest.value, scale) else null
    }
}

/**
 * Insulin right over the curve, pointing down at it, as insulin pushes the BG down. The bigger the dose, the bigger
 * the triangle, in five sizes. A bolus has its dose over it; an SMB is lighter and has no number. With no reading
 * near, the mark stands at the top.
 */
internal fun DrawScope.drawInsulinMarks(
    area: PlotArea,
    window: ChartWindow,
    curve: CurveAt,
    treatments: TreatmentGraphData,
    showSmb: Boolean,
    showBoluses: Boolean,
    palette: LargeSkinPalette,
    measurer: TextMeasurer
) {
    val gap = MARK_GAP_DP.dp.toPx()
    val labelRoom = MARK_LABEL_DP.dp.toPx()
    treatments.boluses.filter { it.isValid && it.timestamp in window.start..window.end }.forEach { b ->
        val x = area.xAt(b.timestamp, window)
        val smb = b.bolusType == BolusType.SMB
        if (smb && !showSmb || !smb && !showBoluses) return@forEach
        val half = markHalf(b.amount, INSULIN_STEPS).dp.toPx()
        val room = if (smb) 0f else labelRoom
        val tip = ((curve.y(b.timestamp) ?: area.top) - gap).coerceAtLeast(area.top + half * 1.3f + room)
        drawTriangle(x, tip, half, if (smb) palette.insulin else palette.insulinStrong, down = true)
        if (!smb) drawLabel(measurer, b.label, palette.text, Offset(x, tip - half * 1.3f - labelRoom / 2f), centerX = true, centerY = true, bold = true)
    }
}

/**
 * Carbs right under the curve, pointing up at it, as carbs push the BG up, with the grams under them. The more
 * carbs, the bigger the triangle, in five sizes.
 */
internal fun DrawScope.drawCarbsMarks(area: PlotArea, window: ChartWindow, curve: CurveAt, treatments: TreatmentGraphData, palette: LargeSkinPalette, measurer: TextMeasurer) {
    val gap = MARK_GAP_DP.dp.toPx()
    val labelRoom = MARK_LABEL_DP.dp.toPx()
    treatments.carbs.filter { it.isValid && it.timestamp in window.start..window.end }.forEach { c ->
        val x = area.xAt(c.timestamp, window)
        val half = markHalf(c.amount, CARBS_STEPS).dp.toPx()
        val tip = ((curve.y(c.timestamp) ?: area.bottom) + gap).coerceAtMost(area.bottom - half * 1.3f - labelRoom)
        drawTriangle(x, tip, half, palette.carbsStrong, down = false)
        drawLabel(measurer, c.amount.roundToInt().toString(), palette.text, Offset(x, tip + half * 1.3f + labelRoom / 2f), centerX = true, centerY = true, bold = true)
    }
}

/** Half the width of a treatment mark: one size for each step the amount reaches, the largest above the last. */
internal fun markHalf(amount: Double, steps: List<Double>): Float {
    val size = steps.indexOfFirst { amount <= it }.let { if (it < 0) steps.size else it }
    return MARK_HALF_SMALLEST_DP + size * MARK_HALF_GROWTH_DP
}

/** Each prediction as a thin faded line in its own colour, so it is not taken for readings. */
internal fun DrawScope.drawPredictionLines(area: PlotArea, window: ChartWindow, scale: BgScale, lines: List<Pair<Color, List<BgDataPoint>>>) {
    lines.forEach { (color, points) ->
        if (points.size < 2) return@forEach
        val path = Path()
        points.sortedBy { it.timestamp }.forEachIndexed { i, p ->
            val x = area.xAt(p.timestamp, window)
            val y = area.yAt(p.value, scale)
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(path, color.copy(alpha = 0.7f), style = Stroke(width = 1.5.dp.toPx()))
    }
}

/** A triangle with its tip at [tipY], pointing down (insulin, over the graph) or up (carbs, under it). */
private fun DrawScope.drawTriangle(x: Float, tipY: Float, half: Float, color: Color, down: Boolean) {
    val base = if (down) tipY - half * 1.3f else tipY + half * 1.3f
    val path = Path().apply {
        moveTo(x - half, base)
        lineTo(x + half, base)
        lineTo(x, tipY)
        close()
    }
    drawPath(path, color)
}

internal fun DrawScope.drawLabel(
    measurer: TextMeasurer,
    text: String,
    color: Color,
    at: Offset,
    centerX: Boolean = false,
    centerY: Boolean = false,
    bold: Boolean = false,
    size: Int = 11
) {
    val layout = measurer.measure(text, TextStyle(color = color, fontSize = size.sp, fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal))
    val x = if (centerX) at.x - layout.size.width / 2f else at.x
    val y = if (centerY) at.y - layout.size.height / 2f else at.y
    drawText(layout, topLeft = Offset(x.coerceIn(0f, max(0f, this.size.width - layout.size.width)), y.coerceIn(0f, max(0f, this.size.height - layout.size.height))))
}

/** A little room over the plot; the dose of a bolus at a high value stays inside it. */
private const val LABEL_ROOM_DP = 4f

/** Space between a treatment mark and the curve. */
private const val MARK_GAP_DP = 6f

/** Room for the number of a mark: over a bolus, under carbs. */
private const val MARK_LABEL_DP = 14f

/** Five sizes of a treatment mark: up to each step, and above the last one. */
private val INSULIN_STEPS = listOf(0.5, 1.0, 2.0, 5.0)
private val CARBS_STEPS = listOf(10.0, 20.0, 30.0, 40.0)
private const val MARK_HALF_SMALLEST_DP = 5f
private const val MARK_HALF_GROWTH_DP = 2f

/** A reading this near a treatment places its mark; further away the mark stands at the edge. */
private const val NEAR_MS = 10 * 60_000L

/** The highest basal reaches this share of the graph height. */
private const val BASAL_SHARE = 0.25f

/** The step of the BG numbers for a range: the first that gives no more than [AXIS_LINES] lines. */
private fun axisStep(range: Double, mgdl: Boolean): Double =
    (if (mgdl) MGDL_STEPS else MMOL_STEPS).firstOrNull { range / it <= AXIS_LINES } ?: if (mgdl) 100.0 else 10.0

/** Steps of the BG numbers at the left; the first that gives no more than [AXIS_LINES] lines is used. */
private val MMOL_STEPS = listOf(1.0, 2.0, 3.0, 5.0)
private val MGDL_STEPS = listOf(20.0, 25.0, 50.0, 100.0)
private const val AXIS_LINES = 6

/** Room under the belt for the hours. */
private const val TIME_AXIS_DP = 22f

/** Height of the belt of events under the graph. */
private const val BELT_DP = 20f
