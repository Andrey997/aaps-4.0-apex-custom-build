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
import app.aaps.core.interfaces.overview.graph.SeriesType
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
 * The pencil of the BG graph and its sheet, as in the standard look: the height of the graph and what the graph shows.
 * The graphs under it have their own pencils and "Add graph". A tap on a chip changes it and keeps the sheet open.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun LargeBgEditSheet(
    height: Int,
    onHeightChange: (Int) -> Unit,
    onGraph: List<SeriesToggle>,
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

/** The graph settings with the predictions on the BG graph turned on or off. */
internal fun GraphConfig.withPredictions(on: Boolean): GraphConfig =
    copy(bgOverlays = if (on) (bgOverlays + SeriesType.PREDICTIONS).distinct() else bgOverlays - SeriesType.PREDICTIONS)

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
            val current = withToggled(graphs[index].series, type)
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
