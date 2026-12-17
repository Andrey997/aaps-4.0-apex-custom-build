package app.aaps.ui.compose.skin.large

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.aaps.core.data.configuration.Constants
import app.aaps.core.data.model.ICfg
import app.aaps.core.keys.BooleanKey
import app.aaps.core.ui.CoreUiStrings
import app.aaps.core.ui.compose.InsulinSelector
import app.aaps.core.ui.compose.LocalDateUtil
import app.aaps.core.ui.compose.LocalPreferences
import app.aaps.core.ui.compose.clearFocusOnTap
import app.aaps.core.ui.compose.rowAction
import app.aaps.core.ui.compose.stringResource
import app.aaps.ui.UiStrings
import app.aaps.ui.compose.profileManagement.viewmodels.ProfileManagementViewModel
import kotlinx.coroutines.launch

/**
 * The profile switch of the large skin in one sheet: which profile, the percent with quick choices, the time shift,
 * the duration and a note. It does not switch by itself: "Activate" goes the standard way of the profile screen
 * ([ProfileManagementViewModel.activateProfile]), with its checks and its confirm dialog, and the sheet closes only
 * when the switch is done. Opened behind the same protection as the profile screen.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun LargeProfileSheet(vm: ProfileManagementViewModel, onEdit: () -> Unit, onDismiss: () -> Unit) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    val dateUtil = LocalDateUtil.current
    val showNotes = LocalPreferences.current.get(BooleanKey.OverviewShowNotesInDialogs)
    val focusManager = LocalFocusManager.current
    val scope = rememberCoroutineScope()
    val names = state.profileNames
    // The running profile is chosen first; the percent and shift of a changed one are offered again
    val reuse = remember { vm.getReuseValues() }
    var chosen by remember(names, state.activeProfileName) {
        mutableStateOf(names.indexOf(state.activeProfileName).takeIf { it >= 0 } ?: state.currentProfileIndex)
    }
    var percentage by remember { mutableDoubleStateOf((reuse?.first ?: 100).toDouble()) }
    var timeshift by remember { mutableDoubleStateOf((reuse?.second ?: 0).toDouble()) }
    var durationHours by remember { mutableIntStateOf(0) }
    var notes by remember { mutableStateOf("") }
    val insulinChoice by produceState(ProfileManagementViewModel.InsulinChoice(emptyList(), null)) { value = vm.insulinChoice() }
    var insulin by remember(insulinChoice) { mutableStateOf<ICfg?>(insulinChoice.preselected) }
    val pumpCompatible = vm.isPumpCompatible(chosen, percentage.toInt())
    val canActivate = !state.isLoading && state.commandsAllowed && chosen in names.indices && pumpCompatible &&
        (insulinChoice.choices.isEmpty() || insulin != null)

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        // The sheet is a window of its own and gets the system font scale back: the skin's sizes are set again
        LargeSkinTheme {
            val palette = LocalLargeSkinPalette.current
            Column(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clearFocusOnTap(focusManager)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(CoreUiStrings.profile), fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f))
                    state.activeProfileName?.let { Text(stringResource(UiStrings.skin_profile_now, it), color = palette.textMuted, fontSize = 13.sp) }
                    // The standard profile screen, to edit the profiles
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Filled.Edit, contentDescription = rowAction(CoreUiStrings.switch_to_edit, stringResource(CoreUiStrings.profile)), tint = palette.textMuted)
                    }
                }
                Section(stringResource(CoreUiStrings.profile)) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        names.forEachIndexed { i, name ->
                            Choice(name, selected = i == chosen, selectedColor = palette.text, onSelectedColor = palette.background) { chosen = i }
                        }
                    }
                }
                Section(stringResource(UiStrings.skin_profile_percent)) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        StepButton("−", 56.dp, palette.tile) { percentage = (percentage - 5).coerceIn(Constants.CPP_PERCENTAGE_RANGE) }
                        Text(
                            text = stringResource(CoreUiStrings.units_format_percent, percentage.toInt()),
                            fontSize = 44.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (percentage.toInt() == 100) palette.text else palette.insulin,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f)
                        )
                        StepButton("+", 56.dp, palette.tile) { percentage = (percentage + 5).coerceIn(Constants.CPP_PERCENTAGE_RANGE) }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        QUICK_PERCENTAGES.forEach { p ->
                            Box(modifier = Modifier.weight(1f)) {
                                Choice(stringResource(CoreUiStrings.units_format_percent, p), selected = percentage.toInt() == p, fill = true) { percentage = p.toDouble() }
                            }
                        }
                    }
                    Text(stringResource(UiStrings.skin_profile_percent_hint), color = palette.textMuted, fontSize = 12.sp)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Box(modifier = Modifier.weight(1f)) {
                        Section(stringResource(CoreUiStrings.timeshift_label)) {
                            Stepper(stringResource(CoreUiStrings.format_hours_only, timeshift.toInt()), { timeshift = (timeshift - 1).coerceIn(Constants.CPP_TIMESHIFT_RANGE) }) {
                                timeshift = (timeshift + 1).coerceIn(Constants.CPP_TIMESHIFT_RANGE)
                            }
                        }
                    }
                    Box(modifier = Modifier.weight(1f)) {
                        Section(stringResource(CoreUiStrings.duration)) {
                            val text = if (durationHours == 0) stringResource(UiStrings.skin_profile_no_end) else stringResource(CoreUiStrings.format_hours_only, durationHours)
                            Stepper(text, { durationHours = (durationHours - 1).coerceAtLeast(0) }) { durationHours = (durationHours + 1).coerceAtMost(MAX_DURATION_HOURS) }
                        }
                    }
                }
                if (!pumpCompatible) {
                    Text(stringResource(CoreUiStrings.profile_basal_not_compatible_with_pump), color = palette.low, fontSize = 13.sp)
                }
                // Nothing in force, as before the first switch: the switch must name an insulin
                if (insulinChoice.choices.isNotEmpty()) {
                    Text(stringResource(CoreUiStrings.profile_switch_select_insulin_hint), fontSize = 13.sp)
                    InsulinSelector(insulins = insulinChoice.choices, selected = insulin, onSelect = { insulin = it })
                }
                if (showNotes) {
                    Section(stringResource(CoreUiStrings.notes_label)) {
                        TextField(value = notes, onValueChange = { notes = it }, maxLines = 3, modifier = Modifier.fillMaxWidth())
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = palette.field, contentColor = palette.text),
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                    ) { Text(stringResource(CoreUiStrings.cancel), fontWeight = FontWeight.Bold) }
                    Button(
                        enabled = canActivate,
                        shape = RoundedCornerShape(16.dp),
                        onClick = {
                            scope.launch {
                                vm.activateProfile(
                                    profileIndex = chosen,
                                    durationMinutes = durationHours * 60,
                                    percentage = percentage.toInt(),
                                    timeshiftHours = timeshift.toInt(),
                                    withTT = false,
                                    notes = notes,
                                    timestamp = dateUtil.now(),
                                    iCfg = insulin,
                                    onSuccess = onDismiss
                                )
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                    ) {
                        Text(stringResource(UiStrings.skin_profile_apply, stringResource(CoreUiStrings.units_format_percent, percentage.toInt())), fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

/** A grey name over its part of the sheet. */
@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, color = LocalLargeSkinPalette.current.textMuted, fontSize = 13.sp, maxLines = 1)
        content()
    }
}

/** A choice button: the chosen one filled, the others on the dark tile colour. */
@Composable
private fun Choice(
    text: String,
    selected: Boolean,
    fill: Boolean = false,
    selectedColor: Color = LocalLargeSkinPalette.current.accent,
    onSelectedColor: Color = LocalLargeSkinPalette.current.onAccent,
    onClick: () -> Unit
) {
    val palette = LocalLargeSkinPalette.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) selectedColor else palette.tile,
        contentColor = if (selected) onSelectedColor else palette.textSecondary,
        modifier = (if (fill) Modifier.fillMaxWidth() else Modifier).height(44.dp)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = if (fill) 0.dp else 16.dp)) {
            Text(text, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        }
    }
}

@Composable
private fun StepButton(text: String, size: Dp, color: Color, onClick: () -> Unit) {
    Surface(onClick = onClick, shape = RoundedCornerShape(14.dp), color = color, modifier = Modifier.size(size)) {
        Box(contentAlignment = Alignment.Center) { Text(text, fontSize = 24.sp, fontWeight = FontWeight.Bold) }
    }
}

/** A value between − and + on one dark field, for the time shift and the duration. */
@Composable
private fun Stepper(value: String, onMinus: () -> Unit, onPlus: () -> Unit) {
    val palette = LocalLargeSkinPalette.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .background(palette.tile, RoundedCornerShape(14.dp))
            .padding(4.dp)
    ) {
        StepButton("−", 44.dp, palette.field, onMinus)
        Text(value, fontSize = 16.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, maxLines = 1, modifier = Modifier.weight(1f))
        StepButton("+", 44.dp, palette.field, onPlus)
    }
}

/** The longest profile switch the duration steps to, in hours: a week, as in the standard dialog. */
private val MAX_DURATION_HOURS = (Constants.ACTION_DURATION.endInclusive / 60).toInt()

/** The percents most often used, one tap each; any other one is set with the row above them. */
private val QUICK_PERCENTAGES = listOf(80, 90, 100, 110, 120, 130)
