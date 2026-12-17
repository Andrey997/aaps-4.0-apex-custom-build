package app.aaps.ui.compose.skin.large

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.aaps.core.data.model.RM
import app.aaps.core.data.model.endOf
import app.aaps.core.interfaces.overview.graph.EpsGraphPoint
import app.aaps.core.interfaces.overview.graph.ExtendedBolusGraphPoint
import app.aaps.core.interfaces.overview.graph.RunningModeSegment
import app.aaps.core.interfaces.overview.graph.TherapyEventGraphPoint
import app.aaps.core.interfaces.overview.graph.TreatmentGraphData
import app.aaps.core.ui.compose.AapsTheme
import app.aaps.core.ui.compose.LocalDateUtil
import app.aaps.core.ui.compose.icons.IcBgCheck
import app.aaps.core.ui.compose.icons.IcExtendedBolus
import app.aaps.core.ui.compose.icons.IcProfile
import app.aaps.core.ui.compose.stringResource
import app.aaps.ui.UiStrings
import app.aaps.ui.compose.overview.chips.toIcon
import app.aaps.ui.compose.overview.graphs.beltColor
import app.aaps.ui.compose.overview.graphs.beltIcon
import app.aaps.ui.compose.overview.graphs.isOnBelt
import app.aaps.ui.compose.overview.graphs.label
import kotlin.math.abs

/**
 * A tap on the graph: at [time], with [radiusMs] as wide as an icon. On the belt it asks for the belt's items, on the
 * BG graph for the measured values.
 */
internal data class EventTap(val time: Long, val radiusMs: Long, val onBelt: Boolean)

/** What the event card lists. */
internal sealed interface EventItem {

    val time: Long

    data class Event(val point: TherapyEventGraphPoint) : EventItem {

        override val time get() = point.timestamp
    }

    data class ProfileSwitch(val point: EpsGraphPoint) : EventItem {

        override val time get() = point.timestamp
    }

    data class Mode(val segment: RunningModeSegment) : EventItem {

        override val time get() = segment.startTime
    }

    data class Extended(val point: ExtendedBolusGraphPoint) : EventItem {

        override val time get() = point.timestamp
    }

    data class Measured(override val time: Long, val label: String) : EventItem
}

/**
 * The items at a tap. On the belt: an icon under the finger, an event or extended bolus that runs at that time, and
 * the running mode at that time when it is not closed loop. On the BG graph: a meter value or calibration under the
 * finger. Sorted by time.
 */
internal fun eventItemsAt(tap: EventTap, treatments: TreatmentGraphData, profileSwitches: List<EpsGraphPoint>, modes: List<RunningModeSegment>): List<EventItem> {
    fun near(timestamp: Long): Boolean = abs(timestamp - tap.time) <= tap.radiusMs
    fun runs(from: Long, duration: Long): Boolean = duration > 0 && tap.time in from..endOf(from, duration)
    val items = if (tap.onBelt) {
        treatments.therapyEvents.filter { it.isOnBelt() && (near(it.timestamp) || runs(it.timestamp, it.duration)) }.map { EventItem.Event(it) } +
            profileSwitches.filter { near(it.timestamp) }.map { EventItem.ProfileSwitch(it) } +
            treatments.extendedBoluses.filter { near(it.timestamp) || runs(it.timestamp, it.duration) }.map { EventItem.Extended(it) } +
            modes.filter { it.mode != RM.Mode.CLOSED_LOOP && it.mode != RM.Mode.RESUME && tap.time in it.startTime..it.endTime }.map { EventItem.Mode(it) }
    } else {
        treatments.calibrations.filter { it.isValid && near(it.timestamp) }.map { EventItem.Measured(it.timestamp, it.label) } +
            treatments.therapyEvents.filter { it.glucoseUserUnits != null && near(it.timestamp) }.map { EventItem.Measured(it.timestamp, it.label) }
    }
    return items.sortedBy { it.time }
}

/** The card over the graph with the items at a tap, each with its time, icon and text. A tap on it closes it. */
@Composable
internal fun LargeEventCard(items: List<EventItem>, onClose: () -> Unit, modifier: Modifier = Modifier) {
    val palette = LocalLargeSkinPalette.current
    val colors = AapsTheme.elementColors
    val dateUtil = LocalDateUtil.current
    val shape = RoundedCornerShape(12.dp)
    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier
            .background(palette.tile, shape)
            .border(1.dp, palette.divider, shape)
            .clickable(onClick = onClose)
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        items.forEach { item ->
            when (item) {
                is EventItem.Event         ->
                    EventRow(dateUtil.timeString(item.time), item.point.eventType.beltIcon(), item.point.eventType.beltColor(colors), item.point.label)

                is EventItem.ProfileSwitch -> EventRow(
                    dateUtil.timeString(item.time), IcProfile, palette.insulin,
                    if (item.point.label.isEmpty()) item.point.profileName else stringResource(UiStrings.skin_two_values, item.point.profileName, item.point.label)
                )

                is EventItem.Extended      -> EventRow(dateUtil.timeString(item.time), IcExtendedBolus, colors.extendedBolus, item.point.label)
                is EventItem.Mode          -> EventRow(
                    stringResource(UiStrings.skin_time_range, dateUtil.timeString(item.segment.startTime), dateUtil.timeString(item.segment.endTime)),
                    item.segment.mode.toIcon(), item.segment.mode.beltColor(colors), item.segment.mode.label()
                )

                is EventItem.Measured      -> EventRow(dateUtil.timeString(item.time), IcBgCheck, colors.bgCheck, item.label)
            }
        }
    }
}

@Composable
private fun EventRow(time: String, icon: ImageVector, color: Color, text: String) {
    val palette = LocalLargeSkinPalette.current
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(time, color = palette.textSecondary, fontSize = 13.sp)
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(18.dp))
        Text(text, color = palette.text, fontSize = 15.sp, fontWeight = FontWeight.Medium)
    }
}
