package app.aaps.ui.compose.skin

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.AnnotatedString
import app.aaps.core.interfaces.notifications.AapsNotification
import app.aaps.core.interfaces.plugin.PluginBase
import app.aaps.core.interfaces.pump.BolusProgressState
import app.aaps.core.ui.compose.navigation.NavigationRequest
import app.aaps.core.ui.compose.preference.PreferenceSubScreenDef
import app.aaps.ui.compose.main.MainUiState
import app.aaps.ui.compose.main.MainViewModel
import app.aaps.ui.compose.manageSheet.ManageViewModel
import app.aaps.ui.compose.overview.chips.ChipsViewModel
import app.aaps.ui.compose.overview.graphs.GraphViewModel
import app.aaps.ui.compose.overview.statusLights.StatusViewModel
import app.aaps.ui.compose.quickLaunch.QuickLaunchAction
import app.aaps.ui.compose.quickLaunch.ResolvedQuickLaunchItem
import app.aaps.ui.search.SearchIndexEntry
import app.aaps.ui.search.SearchUiState
import app.aaps.ui.compose.profileManagement.viewmodels.ProfileManagementViewModel

/**
 * Everything a skin gets from the main screen: the data to show and the actions it can call.
 *
 * A skin draws the whole main screen (top bar, content, bottom bars), but it must offer every
 * function listed here. The menu, the bottom sheets and the dialogs stay in [app.aaps.ui.compose.main.MainScreen]:
 * a skin only opens them with the `open*` actions.
 */
class SkinContext(
    val mainViewModel: MainViewModel,
    val uiState: MainUiState,

    // Search in the top bar
    val searchUiState: SearchUiState,
    val onSearchQueryChange: (String) -> Unit,
    val onSearchClear: () -> Unit,
    val onSearchActiveChange: (Boolean) -> Unit,
    val onSearchResultClick: (SearchIndexEntry) -> Unit,
    val onSearchHistoryClick: (String) -> Unit,
    val onSearchHistoryRemove: (String) -> Unit,
    val onSearchPluginToggle: (PluginBase) -> Unit,

    // The menu, the sheets and navigation
    val isDrawerOpen: Boolean,
    val openDrawer: () -> Unit,
    val openManage: () -> Unit,
    val openTreatment: () -> Unit,
    val openScenes: () -> Unit,
    val openLoopAction: () -> Unit,
    val onNavigate: (NavigationRequest) -> Unit,

    // Notifications
    val notifications: List<AapsNotification>,
    val onDismissNotification: (AapsNotification) -> Unit,
    val onNotificationActionClick: (AapsNotification) -> Unit,
    val autoShowNotificationSheet: Boolean,
    val onAutoShowConsumed: () -> Unit,

    // Setup hints in the bottom bar
    val pumpSetupPlugin: PluginBase?,
    val bgSetupPlugin: PluginBase?,
    val bgQualityBadgeIcon: ImageVector?,
    val bgQualityBadgeTint: Color,
    val bgQualityBadgeDescription: String?,
    val objectivesSetupPlugin: PluginBase?,
    val objectivesProgressText: String?,
    val objectivesProgressDescription: String?,
    val permissionsMissing: Boolean,
    val onPermissionsClick: () -> Unit,
    val automationTotal: Int,
    val loopActionAvailable: Boolean,

    // Buttons the user set up
    val quickLaunchItems: List<ResolvedQuickLaunchItem>,
    val onQuickLaunchActionClick: (QuickLaunchAction) -> Unit,

    // Overview data
    val calcProgress: Int,
    val graphViewModel: GraphViewModel,
    val chipsViewModel: ChipsViewModel,
    /** The loop decision nearest to a time, for a skin that shows it from the graph. */
    val loopDecisionAt: suspend (Long) -> LoopDecision?,
    val manageViewModel: ManageViewModel,
    val statusViewModel: StatusViewModel,
    val statusLightsDef: PreferenceSubScreenDef,

    // Pump
    val bolusState: BolusProgressState?,
    val pumpStatusText: String,
    val queueStatusText: AnnotatedString?,
    val isPumpCommunicating: Boolean,
    val onStopBolus: () -> Unit,

    /**
     * The profile switch for a skin that offers it in place: the view model of the profile screen, and a guard that
     * runs an action behind the same protection as that screen. Null where the host does not give it; the skin then
     * opens the profile screen.
     */
    val profileSwitch: ProfileManagementViewModel? = null,
    val withProfileProtection: (() -> Unit) -> Unit = {}
)
