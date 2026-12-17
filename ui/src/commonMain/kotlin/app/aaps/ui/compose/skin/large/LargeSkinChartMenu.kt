package app.aaps.ui.compose.skin.large

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.aaps.core.interfaces.overview.graph.GraphConfig
import app.aaps.core.interfaces.overview.graph.SecondaryGraph
import app.aaps.core.interfaces.overview.graph.SeriesType
import app.aaps.core.keys.interfaces.TextRef
import app.aaps.core.ui.CoreUiStrings
import app.aaps.core.ui.compose.NumberInputRow
import app.aaps.core.ui.compose.stringResource
import app.aaps.ui.UiStrings
import app.aaps.ui.compose.overview.graphs.CONFIGURABLE_SERIES
import app.aaps.ui.compose.overview.graphs.GraphSeriesBottomSheet
import app.aaps.ui.compose.overview.graphs.GraphViewModel
import app.aaps.ui.compose.overview.graphs.withSecondaryGraphHeight

/** One line of the series menu: its name, the colour it is drawn in, whether it is on, and what a tap does. */
internal class SeriesToggle(val name: String, val color: Color, val on: Boolean, val onToggle: () -> Unit)

/**
 * The pencil of the BG graph and its sheet, as in the standard look: the height of the graph, what the graph shows
 * and which graphs are under it. A tap on a chip changes it and keeps the sheet open.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun LargeBgEditSheet(
    height: Int,
    onHeightChange: (Int) -> Unit,
    onGraph: List<SeriesToggle>,
    below: List<SeriesToggle>,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState()) {
        // The sheet is a window of its own and gets the system font scale back: the skin's sizes are set again
        LargeSkinTheme {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Text(stringResource(CoreUiStrings.graph_bg), style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(12.dp))
                NumberInputRow(
                    labelRef = CoreUiStrings.graph_height,
                    value = height.toDouble(),
                    onValueChange = { onHeightChange(it.toInt()) },
                    valueRange = MIN_BG_HEIGHT_DP.toDouble()..MAX_BG_HEIGHT_DP.toDouble(),
                    step = 10.0,
                    formatAsInt = true
                )
                SheetSection(stringResource(UiStrings.skin_series_on_bg))
                SeriesChips(onGraph)
                SheetSection(stringResource(UiStrings.skin_series_below))
                SeriesChips(below)
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun SheetSection(text: String) {
    Text(
        text = text,
        color = LocalLargeSkinPalette.current.textMuted,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(top = 12.dp, bottom = 4.dp)
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SeriesChips(toggles: List<SeriesToggle>) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        toggles.forEach { toggle ->
            FilterChip(
                selected = toggle.on,
                onClick = toggle.onToggle,
                label = { Text(toggle.name, fontSize = 13.sp) },
                leadingIcon = {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .background(toggle.color, CircleShape)
                    )
                }
            )
        }
    }
}

/** The range of the BG graph height in the sheet. */
internal const val MIN_BG_HEIGHT_DP = 150
private const val MAX_BG_HEIGHT_DP = 700

/** The graphs that can be put under the BG graph, in the order of the menu. */
internal val BELOW_SERIES = listOf(
    SeriesType.DEVIATIONS,
    SeriesType.IOB,
    SeriesType.COB,
    SeriesType.ACTIVITY,
    SeriesType.BGI,
    SeriesType.SENSITIVITY,
    SeriesType.ABS_IOB,
    SeriesType.VAR_SENSITIVITY,
    SeriesType.DEV_SLOPE,
    SeriesType.HEART_RATE,
    SeriesType.STEPS
)

/**
 * The graph settings with [type] turned on or off under the BG graph. On adds a graph of its own, while there is
 * room for one more; off takes it out of every graph and drops a graph left empty.
 */
internal fun GraphConfig.withBelow(type: SeriesType, on: Boolean): GraphConfig =
    if (on) {
        if (secondaryGraphs.size >= GraphConfig.MAX_SECONDARY_GRAPHS) this
        else copy(secondaryGraphs = secondaryGraphs + SecondaryGraph(listOf(type)))
    } else {
        copy(secondaryGraphs = secondaryGraphs.map { it.copy(series = it.series - type) }.filter { it.series.isNotEmpty() })
    }

/** The graph settings with the predictions on the BG graph turned on or off. */
internal fun GraphConfig.withPredictions(on: Boolean): GraphConfig =
    copy(bgOverlays = if (on) (bgOverlays + SeriesType.PREDICTIONS).distinct() else bgOverlays - SeriesType.PREDICTIONS)

/** The full name of a series for the menu, as the standard graph settings name it. */
internal fun seriesName(type: SeriesType): TextRef = when (type) {
    SeriesType.IOB             -> CoreUiStrings.graph_series_iob
    SeriesType.ABS_IOB         -> CoreUiStrings.graph_series_abs_insulin
    SeriesType.COB             -> CoreUiStrings.graph_series_cob
    SeriesType.BGI             -> CoreUiStrings.graph_series_bgi
    SeriesType.DEVIATIONS      -> CoreUiStrings.graph_series_deviations
    SeriesType.SENSITIVITY     -> CoreUiStrings.graph_series_sensitivity
    SeriesType.VAR_SENSITIVITY -> CoreUiStrings.graph_series_variable_sens
    SeriesType.DEV_SLOPE       -> CoreUiStrings.graph_series_deviation_slope
    SeriesType.HEART_RATE      -> CoreUiStrings.graph_series_heart_rate
    SeriesType.STEPS           -> CoreUiStrings.graph_series_steps
    SeriesType.ACTIVITY        -> CoreUiStrings.graph_series_activity
    SeriesType.PREDICTIONS     -> CoreUiStrings.graph_series_predictions
}

/** The colour a series is drawn in, on its strip and in the menu. */
internal fun seriesColor(type: SeriesType, palette: LargeSkinPalette): Color = when (type) {
    SeriesType.IOB             -> palette.insulinStrong
    SeriesType.ABS_IOB         -> palette.insulin
    SeriesType.COB             -> palette.carbsStrong
    SeriesType.ACTIVITY        -> palette.activity
    SeriesType.BGI             -> palette.bgi
    SeriesType.DEVIATIONS,
    SeriesType.STEPS           -> palette.inRange
    SeriesType.SENSITIVITY,
    SeriesType.VAR_SENSITIVITY -> palette.textSecondary
    SeriesType.DEV_SLOPE       -> palette.high
    SeriesType.HEART_RATE      -> palette.low
    SeriesType.PREDICTIONS     -> palette.insulinStrong
}

/**
 * The settings of graph [index] under the BG graph: the sheet of the standard look, with its series, its height and
 * "Remove graph". The same rules as there: at most two series, the oldest goes; a graph with none is removed.
 */
@Composable
internal fun LargeGraphEditSheet(vm: GraphViewModel, index: Int, onDismiss: () -> Unit) {
    val graphConfig by vm.graphConfigFlow.collectAsStateWithLifecycle()
    val editing = graphConfig.secondaryGraphs.getOrNull(index) ?: return
    GraphSeriesBottomSheet(
        title = stringResource(CoreUiStrings.graph_number, index + 1),
        selectedSeries = editing.series,
        availableSeries = CONFIGURABLE_SERIES,
        height = editing.height,
        onHeightChange = { h ->
            // The current settings: after "Remove graph" the ones read here would bring the graph back
            withSecondaryGraphHeight(vm.graphConfigFlow.value, index, editing.series, h)?.let { vm.updateGraphConfig(it) }
        },
        onToggle = { type ->
            val graphs = graphConfig.secondaryGraphs.toMutableList()
            val current = graphs[index].series.toMutableList()
            if (type in current) {
                current.remove(type)
            } else {
                current.add(type)
                if (current.size > 2) current.removeAt(0)
            }
            if (current.isEmpty()) {
                graphs.removeAt(index)
                onDismiss()
            } else {
                graphs[index] = graphs[index].copy(series = current)
            }
            vm.updateGraphConfig(graphConfig.copy(secondaryGraphs = graphs))
        },
        onRemoveGraph = {
            val graphs = graphConfig.secondaryGraphs.toMutableList()
            graphs.removeAt(index)
            onDismiss()
            vm.updateGraphConfig(graphConfig.copy(secondaryGraphs = graphs))
        },
        onDismiss = onDismiss
    )
}
