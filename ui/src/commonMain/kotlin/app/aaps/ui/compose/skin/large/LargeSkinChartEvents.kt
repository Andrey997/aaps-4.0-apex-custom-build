package app.aaps.ui.compose.skin.large

import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.unit.dp
import app.aaps.core.data.model.endOf
import app.aaps.core.interfaces.overview.graph.EpsGraphPoint
import app.aaps.core.interfaces.overview.graph.RunningModeGraphData
import app.aaps.core.interfaces.overview.graph.TherapyEventType
import app.aaps.core.interfaces.overview.graph.TreatmentGraphData
import app.aaps.core.ui.compose.icons.IcBgCheck
import app.aaps.core.ui.compose.icons.IcProfile
import app.aaps.core.ui.compose.navigation.ElementColors
import app.aaps.ui.compose.overview.graphs.beltColor
import app.aaps.ui.compose.overview.graphs.beltIcon
import app.aaps.ui.compose.overview.graphs.isOnBelt
import app.aaps.ui.compose.overview.graphs.measuredGlucosePoints
import kotlin.math.max
import kotlin.math.min

/** The icons of the events, made once by the composable that draws the graph. */
internal class EventIcons(val byType: Map<TherapyEventType, Painter>, val profile: Painter, val bgCheck: Painter)

@Composable
internal fun rememberEventIcons(): EventIcons = EventIcons(
    byType = TherapyEventType.entries.associateWith { rememberVectorPainter(it.beltIcon()) },
    profile = rememberVectorPainter(IcProfile),
    bgCheck = rememberVectorPainter(IcBgCheck)
)

/**
 * The belt under the graph, as in the standard look: the running mode as a coloured band (closed loop has none),
 * an extended bolus and an event with a duration as a bar, and an icon at the start of each event: a profile switch
 * with its percent, a cannula or sensor change, a note, exercise. Events with a glucose value are not here, they
 * stand on the graph at their value.
 */
internal fun DrawScope.drawBelt(
    area: PlotArea,
    window: ChartWindow,
    now: Long,
    modes: RunningModeGraphData,
    treatments: TreatmentGraphData,
    profileSwitches: List<EpsGraphPoint>,
    icons: EventIcons,
    colors: ElementColors,
    palette: LargeSkinPalette,
    measurer: TextMeasurer
) {
    val top = area.bottom
    val bottom = area.bottom + area.belt
    val middle = (top + bottom) / 2f
    fun x(timestamp: Long): Float = area.xAt(timestamp.coerceIn(window.start, window.end), window)
    fun shown(from: Long, to: Long): Boolean = to >= window.start && from <= window.end

    modes.segments.filter { shown(it.startTime, it.endTime) }.forEach { segment ->
        val color = segment.mode.beltColor(colors)
        if (color == Color.Transparent) return@forEach
        val x1 = x(segment.startTime)
        drawRect(color.copy(alpha = MODE_ALPHA), Offset(x1, top), Size(x(min(segment.endTime, now)) - x1, bottom - top))
    }
    drawLine(palette.divider, Offset(area.left, top), Offset(area.right, top), strokeWidth = 1f)

    val barHeight = BAR_DP.dp.toPx()
    treatments.extendedBoluses.forEach { eb ->
        val end = endOf(eb.timestamp, eb.duration)
        if (!shown(eb.timestamp, end)) return@forEach
        val x1 = x(eb.timestamp)
        drawRect(colors.extendedBolus.copy(alpha = BAR_ALPHA), Offset(x1, bottom - barHeight), Size(x(end) - x1, barHeight))
    }
    val events = treatments.therapyEvents.filter { it.isOnBelt() }
    events.filter { it.duration > 0 }.forEach { event ->
        val end = endOf(event.timestamp, event.duration)
        if (!shown(event.timestamp, end)) return@forEach
        val x1 = x(event.timestamp)
        drawRect(event.eventType.beltColor(colors).copy(alpha = BAR_ALPHA), Offset(x1, middle - barHeight / 2f), Size(x(end) - x1, barHeight))
    }
    val iconSize = ICON_DP.dp.toPx()
    events.filter { it.timestamp in window.start..window.end }.forEach { event ->
        drawIcon(icons.byType.getValue(event.eventType), event.eventType.beltColor(colors), Offset(area.xAt(event.timestamp, window), middle), iconSize)
    }
    profileSwitches.filter { it.timestamp in window.start..window.end }.forEach { eps ->
        val center = Offset(area.xAt(eps.timestamp, window), middle)
        drawIcon(icons.profile, palette.insulin, center, iconSize)
        if (eps.label.isNotEmpty())
            drawLabel(measurer, eps.label, palette.insulin, Offset(center.x + iconSize / 2f + 2.dp.toPx(), middle), centerY = true, size = 10)
    }
}

/** A meter value, a BG check or a calibration: an icon at its own glucose value, to compare with the sensor curve. */
internal fun DrawScope.drawMeasured(area: PlotArea, window: ChartWindow, scale: BgScale, treatments: TreatmentGraphData, icons: EventIcons, colors: ElementColors) {
    val iconSize = ICON_DP.dp.toPx()
    measuredGlucosePoints(treatments.calibrations, treatments.therapyEvents)
        .filter { (timestamp, _) -> timestamp in window.start..window.end }
        .forEach { (timestamp, value) ->
            drawIcon(icons.bgCheck, colors.bgCheck, Offset(area.xAt(timestamp, window), area.yAt(value, scale)), iconSize)
        }
}

private fun DrawScope.drawIcon(icon: Painter, color: Color, center: Offset, size: Float) {
    val left = max(0f, center.x - size / 2f)
    translate(left, center.y - size / 2f) {
        with(icon) { draw(Size(size, size), colorFilter = ColorFilter.tint(color)) }
    }
}

/** Size of an event icon. */
private const val ICON_DP = 14f

/** Height of the bar of an event with a duration or an extended bolus. */
private const val BAR_DP = 4f
private const val BAR_ALPHA = 0.5f

/** How strong the colour of a running mode is in the belt. */
private const val MODE_ALPHA = 0.35f
