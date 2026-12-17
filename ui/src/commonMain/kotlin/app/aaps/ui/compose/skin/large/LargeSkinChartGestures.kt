package app.aaps.ui.compose.skin.large

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import app.aaps.core.interfaces.overview.graph.BgDataPoint
import kotlin.math.abs

/**
 * How much time the graph shows. By default it follows now: the window ends a quarter of its length after now, so the
 * predictions have room. A sideways swipe moves it back in time, up to [MAX_BACK_MS]; it comes back to now by itself
 * [RETURN_AFTER_MS] after the last swipe, so now is on the graph again without a button. A pinch makes it shorter or
 * longer. By default 3 hours back and 1 hour ahead.
 */
@Stable
internal class LargeChartView {

    var span by mutableLongStateOf(DEFAULT_SPAN_MS)

    /** How far the window is moved back from now, 0 when it follows now. */
    var back by mutableLongStateOf(0L)

    /** Counts the moves, so the wait to come back to now starts again with each one. */
    var moves by mutableIntStateOf(0)

    fun window(now: Long): ChartWindow {
        val end = now + span / 4 - back
        return ChartWindow(end - span, end)
    }

    fun zoom(zoom: Float) {
        span = (span / zoom).toLong().coerceIn(MIN_SPAN_MS, MAX_SPAN_MS)
    }

    /** Moves the window by a part of its width: a positive [share] goes back in time. */
    fun move(share: Float) {
        back = (back + (share * span).toLong()).coerceIn(0L, MAX_BACK_MS)
        moves++
    }

    fun backToNow() {
        back = 0L
    }

    companion object {

        const val HOUR_MS = 3_600_000L
        private const val DEFAULT_SPAN_MS = 4 * HOUR_MS
        private const val MIN_SPAN_MS = HOUR_MS
        private const val MAX_SPAN_MS = 12 * HOUR_MS
        private const val MAX_BACK_MS = 24 * HOUR_MS
        const val RETURN_AFTER_MS = 60_000L
    }
}

/**
 * The finger on a graph. Two fingers pinch the time. A sideways swipe moves the graph in time. Only a long press picks
 * the nearest reading, and while the finger stays down and moves, the short line under the graph follows it. A swipe
 * up or down and a tap are left to the screen, so it scrolls as on any other place.
 */
internal fun Modifier.chartGestures(
    view: LargeChartView,
    selection: LargeChartSelection,
    readings: State<List<BgDataPoint>>,
    now: State<Long>
): Modifier = pointerInput(view, selection) {
    awaitEachGesture {
        val down = awaitFirstDown()
        fun area() = plotArea(size.width.toFloat(), size.height.toFloat(), density)
        fun pick(x: Float) {
            val t = area().timeAt(x, view.window(now.value))
            readings.value.minByOrNull { abs(it.timestamp - t) }?.let { selection.reading = it }
        }
        val slop = viewConfiguration.touchSlop
        // What the finger does first decides the gesture; nothing within the long press time means "held"
        val start = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
            var kind = Gesture.OTHER
            while (true) {
                val event = awaitPointerEvent()
                val pressed = event.changes.filter { it.pressed }
                if (pressed.size >= 2) {
                    kind = Gesture.ZOOM
                    break
                }
                val change = event.changes.first()
                if (!change.pressed) {
                    kind = Gesture.TAP
                    break
                }
                val moved = change.position - down.position
                if (moved.getDistance() > slop) {
                    // Sideways: the graph moves in time; up or down: left to the screen, which scrolls
                    if (abs(moved.x) > abs(moved.y)) kind = Gesture.PAN
                    break
                }
            }
            kind
        }
        when (start) {
            Gesture.OTHER -> Unit

            // A tap on the belt shows its events, on the BG graph a measured value; anywhere else closes the card
            Gesture.TAP   -> {
                val area = area()
                val window = view.window(now.value)
                val y = down.position.y
                val radius = (TAP_RADIUS_DP.dp.toPx() / (area.right - area.left) * (window.end - window.start)).toLong()
                val time = area.timeAt(down.position.x, window)
                selection.eventTap = when {
                    y > area.bottom && y <= area.bottom + area.belt + TAP_RADIUS_DP.dp.toPx() -> EventTap(time, radius, onBelt = true)
                    y >= area.top && y <= area.bottom                                       -> EventTap(time, radius, onBelt = false)
                    else                                                                     -> null
                }
            }

            Gesture.PAN   -> {
                var last = down.position.x
                while (true) {
                    val event = awaitPointerEvent()
                    val change = event.changes.firstOrNull { it.pressed } ?: break
                    // A finger moving right shows what was before, so the window goes back
                    view.move((change.position.x - last) / size.width)
                    last = change.position.x
                    change.consume()
                }
            }

            Gesture.ZOOM  -> while (true) {
                val event = awaitPointerEvent()
                if (event.changes.none { it.pressed }) break
                view.zoom(event.calculateZoom())
                event.changes.forEach { it.consume() }
            }

            // Held for the long press time
            null          -> {
                selection.fingerDown = true
                pick(down.position.x)
                while (true) {
                    val event = awaitPointerEvent()
                    if (event.changes.count { it.pressed } >= 2) {
                        // A second finger: from here on a pinch
                        selection.fingerDown = false
                        view.zoom(event.calculateZoom())
                        event.changes.forEach { it.consume() }
                        continue
                    }
                    val change = event.changes.firstOrNull() ?: break
                    if (!change.pressed) break
                    pick(change.position.x)
                    change.consume()
                }
                selection.fingerDown = false
            }
        }
    }
}

private enum class Gesture { ZOOM, PAN, TAP, OTHER }

/** How far from an icon a tap still finds it. */
private const val TAP_RADIUS_DP = 12
