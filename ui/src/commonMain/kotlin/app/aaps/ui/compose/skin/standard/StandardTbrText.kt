package app.aaps.ui.compose.skin.standard

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.aaps.core.interfaces.overview.graph.TbrState
import app.aaps.core.keys.BooleanKey
import app.aaps.core.ui.CoreUiStrings
import app.aaps.core.ui.compose.LocalDecimalFormatter
import app.aaps.core.ui.compose.stringResource
import app.aaps.ui.compose.skin.SkinContext

/** The text of the temp basal chip: in % of the profile basal, or in U/h when the user picked it in the settings. */
@Composable
internal fun tbrChipText(context: SkinContext): String {
    val inUnits by context.mainViewModel.preferences.observe(BooleanKey.OverviewTbrInUnits).collectAsStateWithLifecycle()
    val decimalFormatter = LocalDecimalFormatter.current
    val rateText = context.uiState.basalRate?.let { stringResource(CoreUiStrings.pump_base_basal_rate_dynamic, decimalFormatter.to2Decimal(it)) }
    return tbrChipText(inUnits, context.uiState.tbrState, context.uiState.tbrText, rateText)
}

/** The rate only while a temp basal runs and its rate is known; else the percent, which is empty with no temp basal. */
internal fun tbrChipText(inUnits: Boolean, state: TbrState, percentText: String, rateText: String?): String =
    if (inUnits && state != TbrState.NONE && rateText != null) rateText else percentText
