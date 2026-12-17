package app.aaps.ui.compose.skin.large

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import app.aaps.core.keys.IntNonKey
import app.aaps.core.ui.compose.rowAction
import kotlinx.coroutines.delay
import kotlin.math.roundToInt
import androidx.compose.runtime.rememberUpdatedState
import app.aaps.core.interfaces.utils.DateUtil
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.aaps.core.data.model.GlucoseUnit
import app.aaps.core.interfaces.overview.graph.BgDataPoint
import app.aaps.core.interfaces.overview.graph.BgRange
import app.aaps.core.interfaces.overview.graph.BgType
import app.aaps.core.interfaces.overview.graph.SeriesType
import app.aaps.core.keys.BooleanNonKey
import app.aaps.core.ui.CoreUiStrings
import app.aaps.core.ui.compose.AapsTheme
import app.aaps.core.ui.compose.LocalDateUtil
import app.aaps.core.ui.compose.LocalDecimalFormatter
import app.aaps.core.ui.compose.LocalPreferences
import app.aaps.core.ui.compose.LocalProfileUtil
import app.aaps.core.ui.compose.stringResource
import app.aaps.ui.UiStrings
import app.aaps.ui.compose.skin.SkinContext

/**
 * The reading the finger is on, for the loop decision sheet. Set while the finger moves over the graph, kept after
 * it is lifted until the sheet is closed.
 */
@Stable
internal class LargeChartSelection {

    var reading by mutableStateOf<BgDataPoint?>(null)
    var fingerDown by mutableStateOf(false)

    /** The last tap, for the event card; null when the card is closed. */
    var eventTap by mutableStateOf<EventTap?>(null)
}

/**
 * The skin's own BG graph, as in the design. Only the readings take the colours of their zone; the bounds are dashed
 * lines. The insulin is over the graph (the basal hanging from the top, boluses and SMBs in a row above it), as it
 * pushes the BG down; the carbs are in a row under it, as they push it up. The predictions are thin faded lines on a
 * lighter ground after now, and the last reading has a ring, so the two are not taken for each other. The BG scale
 * fits the values shown; its numbers and the hours are white. The "Series" button turns these on and off and adds
 * graphs under the BG graph (see [LargeChartStrips]). Now is always on the graph; a pinch changes how much time is
 * shown (see [chartGestures]); a tap or a finger on the graph opens the loop decision at a reading.
 */
@Composable
internal fun LargeChart(context: SkinContext, selection: LargeChartSelection, view: LargeChartView, editable: Boolean, modifier: Modifier = Modifier) {
    val palette = LocalLargeSkinPalette.current
    val dateUtil = LocalDateUtil.current
    val profileUtil = LocalProfileUtil.current
    val decimalFormatter = LocalDecimalFormatter.current
    val preferences = LocalPreferences.current
    val measurer = rememberTextMeasurer()
    val vm = context.graphViewModel
    val readings by vm.bucketedDataFlow.collectAsStateWithLifecycle()
    val predictions by vm.predictionsFlow.collectAsStateWithLifecycle()
    val treatments by vm.treatmentGraphFlow.collectAsStateWithLifecycle()
    val basal by vm.basalGraphFlow.collectAsStateWithLifecycle()
    val modes by vm.runningModeGraphFlow.collectAsStateWithLifecycle()
    val profileSwitches by vm.epsGraphFlow.collectAsStateWithLifecycle()
    val eventIcons = rememberEventIcons()
    val elementColors = AapsTheme.elementColors
    val chartConfig by vm.chartConfigFlow.collectAsStateWithLifecycle()
    val graphConfig by vm.graphConfigFlow.collectAsStateWithLifecycle()
    val nowState = vm.nowTimestamp.collectAsStateWithLifecycle()
    val now = nowState.value
    val showBasal by preferences.observe(BooleanNonKey.OverviewSkinShowBasal).collectAsStateWithLifecycle()
    val showTreatments by preferences.observe(BooleanNonKey.OverviewSkinShowTreatments).collectAsStateWithLifecycle()
    val showSmb by preferences.observe(BooleanNonKey.OverviewSkinShowSmb).collectAsStateWithLifecycle()
    val showPredictions = SeriesType.PREDICTIONS in graphConfig.bgOverlays
    val heightPref by preferences.observe(IntNonKey.OverviewSkinBgHeight).collectAsStateWithLifecycle()
    var editing by remember { mutableStateOf(false) }
    // The height the graph has now, shown in the sheet while the graph still fills the screen
    var drawnHeight by remember { mutableIntStateOf(0) }

    fun formatBg(value: Double): String =
        if (profileUtil.units == GlucoseUnit.MGDL) decimalFormatter.to0Decimal(value) else decimalFormatter.to1Decimal(value)

    // Back to now a while after the last swipe; each swipe starts the wait again
    LaunchedEffect(view.moves) {
        if (view.back > 0L) {
            delay(LargeChartView.RETURN_AFTER_MS)
            view.backToNow()
        }
    }
    val window = view.window(now)
    // The 5 minute values, coloured by their zone, as the standard graph draws them; the raw readings are left out
    val shown = readings.filter { it.timestamp in window.start..window.end }
    val shownState = rememberUpdatedState(shown)
    val shownPredictions = if (showPredictions) predictions.filter { it.timestamp in now..window.end } else emptyList()
    val predictionLines = shownPredictions.groupBy { it.type }.map { (type, points) -> predictionColor(type, palette) to points }
    val zoneLabels = ZoneLabels(high = formatBg(chartConfig.highMark), low = formatBg(chartConfig.lowMark))
    val hours = hourMarks(window, dateUtil)
    val eventItems = selection.eventTap?.let { eventItemsAt(it, treatments, profileSwitches, modes.segments) }.orEmpty()
    val basalTop = visibleBasalMax(basal, window, now)
    val basalTopLabel = stringResource(CoreUiStrings.pump_base_basal_rate_dynamic, decimalFormatter.to2Decimal(basalTop))
    val description = stringResource(
        UiStrings.a11y_bg_graph_summary_values_only,
        shown.sortedByDescending { it.timestamp }.take(SPOKEN_VALUES).joinToString(", ") { formatBg(it.value) }
    )
    val onGraph = listOf(
        SeriesToggle(stringResource(seriesName(SeriesType.PREDICTIONS)), palette.insulinStrong, showPredictions) {
            vm.updateGraphConfig(graphConfig.withPredictions(!showPredictions))
        },
        SeriesToggle(stringResource(CoreUiStrings.basal), palette.basalLabel, showBasal) {
            preferences.put(BooleanNonKey.OverviewSkinShowBasal, !showBasal)
        },
        SeriesToggle(stringResource(UiStrings.skin_series_treatments), palette.carbsStrong, showTreatments) {
            preferences.put(BooleanNonKey.OverviewSkinShowTreatments, !showTreatments)
        },
        SeriesToggle(stringResource(UiStrings.skin_loop_smb), palette.insulin, showSmb) {
            preferences.put(BooleanNonKey.OverviewSkinShowSmb, !showSmb)
        }
    )
    val below = graphConfig.secondaryGraphs.map { it.series }
    val belowToggles = BELOW_SERIES.map { type ->
        val on = below.any { type in it }
        SeriesToggle(stringResource(seriesName(type)), seriesColor(type, palette), on) {
            vm.updateGraphConfig(graphConfig.withBelow(type, !on))
        }
    }
    Box(modifier = modifier.onSizeChanged { drawnHeight = it.height }) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .semantics { contentDescription = description }
                .chartGestures(view, selection, shownState, nowState)
        ) {
            val area = plotArea(size.width, size.height, density)
            val scale = BgScale.of(chartConfig.lowMark, chartConfig.highMark, shown, shownPredictions, profileUtil.units == GlucoseUnit.MGDL)
            drawFuture(area, window, now, palette)
            drawHours(area, window, hours, palette, measurer)
            drawBgAxis(area, scale, chartConfig.lowMark, chartConfig.highMark, profileUtil.units == GlucoseUnit.MGDL, ::formatBg, palette, zoneLabels, measurer)
            if (showBasal) drawBasal(area, window, now, basal, basalTop, basalTopLabel, palette, measurer)
            drawBelt(area, window, now, modes, treatments, profileSwitches, eventIcons, elementColors, palette, measurer)
            drawPredictionLines(area, window, scale, predictionLines)
            val last = shown.maxByOrNull { it.timestamp }
            shown.forEach { r ->
                drawCircle(
                    zoneColor(r.range, palette),
                    radius = 3.dp.toPx(),
                    center = Offset(area.xAt(r.timestamp, window), area.yAt(r.value, scale)),
                    alpha = if (r.filledGap) FILLED_GAP_ALPHA else 1f
                )
            }
            // The last reading: larger, with a ring in the card colour and one in its zone colour
            last?.takeIf { now - it.timestamp < LAST_READING_MS }?.let { r ->
                val center = Offset(area.xAt(r.timestamp, window), area.yAt(r.value, scale))
                drawCircle(zoneColor(r.range, palette), radius = 6.dp.toPx(), center = center)
                drawCircle(palette.card, radius = 6.dp.toPx(), center = center, style = Stroke(width = 2.dp.toPx()))
                drawCircle(zoneColor(r.range, palette), radius = 9.dp.toPx(), center = center, style = Stroke(width = 1.5.dp.toPx()))
            }
            // The treatments stand at the curve: insulin right over it, pointing down, carbs right under it, pointing up
            val curve = CurveAt(readings, area, scale)
            drawInsulinMarks(area, window, curve, treatments, showSmb, showTreatments, palette, measurer)
            drawMeasured(area, window, scale, treatments, eventIcons, elementColors)
            if (showTreatments) drawCarbsMarks(area, window, curve, treatments, palette, measurer)
            selection.reading?.let { r ->
                val x = area.xAt(r.timestamp, window)
                drawLine(palette.text.copy(alpha = 0.5f), Offset(x, area.top), Offset(x, area.bottom))
                drawCircle(palette.text, radius = 7.dp.toPx(), center = Offset(x, area.yAt(r.value, scale)), style = Stroke(width = 2.dp.toPx()))
            }
        }
        // The pencil of the standard look: the height of the graph and what it shows. Not in simple mode.
        if (editable) {
            IconButton(
                onClick = { editing = true },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(36.dp)
            ) {
                Icon(Icons.Filled.Edit, contentDescription = rowAction(CoreUiStrings.switch_to_edit, stringResource(CoreUiStrings.graph_bg)), tint = palette.textMuted, modifier = Modifier.size(18.dp))
            }
        }
        // Over the pencil, which it covers while open
        if (eventItems.isNotEmpty()) {
            LargeEventCard(
                items = eventItems,
                onClose = { selection.eventTap = null },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 8.dp)
            )
        }
    }
    if (editing) {
        LargeBgEditSheet(
            height = heightPref.takeIf { it > 0 } ?: with(LocalDensity.current) { drawnHeight.toDp().value.roundToInt() },
            onHeightChange = { preferences.put(IntNonKey.OverviewSkinBgHeight, it) },
            onGraph = onGraph,
            below = belowToggles,
            onDismiss = { editing = false }
        )
    }
}

/** The hour marks of the window: every hour, every 2 or 3 hours when the window is long. */
private fun hourMarks(window: ChartWindow, dateUtil: DateUtil): List<Pair<Long, String>> {
    val step = when {
        window.end - window.start <= 6 * HOUR_MS  -> 1
        window.end - window.start <= 12 * HOUR_MS -> 2
        else                                     -> 3
    }
    // The first full hour after the start, found from the minutes the clock shows then
    val minutes = dateUtil.minuteString(window.start).toIntOrNull() ?: 0
    val first = window.start - window.start % MINUTE_MS - minutes * MINUTE_MS + HOUR_MS
    return generateSequence(first) { it + HOUR_MS }
        .takeWhile { it < window.end }
        .filter { (dateUtil.hourString(it).toIntOrNull() ?: 0) % step == 0 }
        .map { it to dateUtil.hourString(it) }
        .toList()
}

internal fun zoneColor(range: BgRange, palette: LargeSkinPalette): Color = when (range) {
    BgRange.LOW      -> palette.low
    BgRange.HIGH     -> palette.high
    BgRange.IN_RANGE -> palette.inRange
}

private fun predictionColor(type: BgType, palette: LargeSkinPalette): Color = when (type) {
    BgType.IOB_PREDICTION   -> palette.insulinStrong
    BgType.COB_PREDICTION,
    BgType.A_COB_PREDICTION -> palette.carbsStrong
    BgType.UAM_PREDICTION   -> palette.high
    BgType.ZT_PREDICTION    -> palette.basalLabel
    else                    -> palette.inRange
}

internal val Y_LABELS_WIDTH = 28.dp
private const val MINUTE_MS = 60_000L
private const val HOUR_MS = 60 * MINUTE_MS
private const val LAST_READING_MS = 15 * MINUTE_MS
private const val SPOKEN_VALUES = 5
private const val FILLED_GAP_ALPHA = 0.45f
