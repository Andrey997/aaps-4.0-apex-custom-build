package app.aaps.ui.compose.main

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.AnnotatedString
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.aaps.core.interfaces.navigation.ElementType
import app.aaps.core.interfaces.notifications.AapsNotification
import app.aaps.core.interfaces.plugin.PluginBase
import app.aaps.core.interfaces.pump.BolusProgressState
import app.aaps.core.keys.StringKey
import app.aaps.core.ui.CoreUiStrings
import app.aaps.core.ui.compose.LocalDateUtil
import app.aaps.core.ui.compose.LocalSnackbarHostState
import app.aaps.core.ui.compose.dialogs.OkCancelDialog
import app.aaps.core.ui.compose.dialogs.ThreeButtonDialog
import app.aaps.core.ui.compose.navigation.NavigationRequest
import app.aaps.core.ui.compose.preference.PreferenceSubScreenDef
import app.aaps.core.ui.compose.stringResource
import app.aaps.ui.compose.aboutDialog.AboutAlertDialog
import app.aaps.ui.compose.aboutDialog.AboutDialogData
import app.aaps.ui.compose.maintenance.ImportSource
import app.aaps.ui.compose.maintenance.MaintenanceDialogs
import app.aaps.ui.compose.maintenance.MaintenanceViewModel
import app.aaps.ui.compose.manageSheet.ManageSheetState
import app.aaps.ui.compose.manageSheet.ManageViewModel
import app.aaps.ui.compose.overview.chips.ChipsViewModel
import app.aaps.ui.compose.overview.graphs.GraphViewModel
import app.aaps.ui.compose.overview.statusLights.StatusViewModel
import app.aaps.ui.compose.quickLaunch.QuickLaunchAction
import app.aaps.ui.compose.quickLaunch.ResolvedQuickLaunchItem
import app.aaps.ui.compose.scenesSheet.ScenesBottomSheet
import app.aaps.ui.compose.scenesSheet.ScenesViewModel
import app.aaps.ui.compose.skin.OverviewSkins
import app.aaps.ui.compose.skin.SkinContext
import app.aaps.ui.compose.treatmentsSheet.TreatmentBottomSheet
import app.aaps.ui.compose.treatmentsSheet.TreatmentViewModel
import app.aaps.ui.search.SearchIndexEntry
import app.aaps.ui.search.SearchUiState
import kotlinx.coroutines.launch
import app.aaps.ui.compose.profileManagement.viewmodels.ProfileManagementViewModel

@Composable
fun MainScreen(
    mainViewModel: MainViewModel,
    uiState: MainUiState,
    aboutDialogData: AboutDialogData?,
    manageSheetState: ManageSheetState,
    manageViewModel: ManageViewModel,
    maintenanceViewModel: MaintenanceViewModel,
    statusViewModel: StatusViewModel,
    treatmentViewModel: TreatmentViewModel,
    scenesViewModel: ScenesViewModel,
    loopActionViewModel: app.aaps.ui.compose.loopSheet.LoopActionViewModel,
    // Search
    searchUiState: SearchUiState,
    onSearchQueryChange: (String) -> Unit,
    onSearchClear: () -> Unit,
    onSearchActiveChange: (Boolean) -> Unit,
    onSearchResultClick: (SearchIndexEntry) -> Unit,
    onSearchHistoryClick: (String) -> Unit,
    onSearchHistoryRemove: (String) -> Unit,
    onSearchPluginToggle: (PluginBase) -> Unit,
    onConfirmSearchPluginSwitch: () -> Unit,
    onDismissSearchPluginSwitch: () -> Unit,
    onConfirmSearchHardwarePump: () -> Unit,
    onDismissSearchHardwarePump: () -> Unit,
    // Menu/navigation
    onMenuClick: () -> Unit,
    onNavigate: (NavigationRequest) -> Unit,
    profileSwitch: ProfileManagementViewModel? = null,
    withProfileProtection: (() -> Unit) -> Unit = {},
    onDrawerClosed: () -> Unit,
    onAboutDialogDismiss: () -> Unit,
    /** Null hides the button - only Android has the problem it links to. */
    onOpenBatteryHelp: (() -> Unit)?,
    onMaintenanceSheetDismiss: () -> Unit,
    onDirectoryClick: () -> Unit,
    onLaunchBrowser: (String) -> Unit,
    onBringToForeground: () -> Unit,
    onImportSettingsNavigate: (ImportSource) -> Unit,
    onRecreateActivity: () -> Unit,
    // Notifications
    notifications: List<AapsNotification>,
    onDismissNotification: (AapsNotification) -> Unit,
    onNotificationActionClick: (AapsNotification) -> Unit,
    autoShowNotificationSheet: Boolean,
    onAutoShowConsumed: () -> Unit,
    // Pump setup
    pumpSetupPlugin: PluginBase? = null,
    // BG source shortcut
    bgSetupPlugin: PluginBase? = null,
    bgQualityBadgeIcon: ImageVector? = null,
    bgQualityBadgeTint: Color = Color.Unspecified,
    bgQualityBadgeDescription: String? = null,
    // Objectives progress
    objectivesSetupPlugin: PluginBase? = null,
    objectivesProgressText: String? = null,
    objectivesProgressDescription: String? = null,
    // Permissions
    permissionsMissing: Boolean = false,
    onPermissionsClick: () -> Unit = {},
    // Toolbar
    quickLaunchItems: List<ResolvedQuickLaunchItem> = emptyList(),
    onQuickLaunchActionClick: (QuickLaunchAction) -> Unit = {},
    calcProgress: Int,
    graphViewModel: GraphViewModel,
    chipsViewModel: ChipsViewModel,
    statusLightsDef: PreferenceSubScreenDef,
    treatmentButtonsDef: PreferenceSubScreenDef,
    // Pump activity
    bolusState: BolusProgressState? = null,
    pumpStatusText: String = "",
    queueStatusText: AnnotatedString? = null,
    isPumpCommunicating: Boolean = false,
    onStopBolus: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    LocalDateUtil.current
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    var showTreatmentSheet by remember { mutableStateOf(false) }
    var showAutomationSheet by remember { mutableStateOf(false) }
    var showLoopActionSheet by remember { mutableStateOf(false) }
    val automationState by scenesViewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = LocalSnackbarHostState.current

    // Sync drawer state with ui state
    LaunchedEffect(uiState.isDrawerOpen) {
        if (uiState.isDrawerOpen) {
            drawerState.open()
        } else {
            drawerState.close()
        }
    }

    LaunchedEffect(drawerState.isClosed) {
        if (drawerState.isClosed && uiState.isDrawerOpen) {
            onDrawerClosed()
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            MainDrawer(
                drawerState = drawerState,
                versionName = mainViewModel.versionName,
                onNavigate = { request ->
                    // Close the drawer first, then open the screen. Opened while the drawer was still
                    // sliding in (a fast tap, as the e2e test makes), one Back from that screen left
                    // the app instead of coming back to the overview.
                    scope.launch {
                        drawerState.close()
                        onDrawerClosed()
                        onNavigate(request)
                    }
                },
                isTreatmentsEnabled = uiState.isProfileLoaded,
                showExit = mainViewModel.showExit
            )
        },
        // Opened only from the menu button. A swipe from the left edge opened it while the user was
        // dragging a graph to scroll it back in time. A swipe still closes it once it is open.
        gesturesEnabled = drawerState.isOpen,
        modifier = modifier
    ) {
        // The look of the screen is the skin's. The menu, the sheets and the dialogs below stay here
        val skinId by mainViewModel.preferences.observe(StringKey.OverviewSkin).collectAsStateWithLifecycle()
        val loopActionState by loopActionViewModel.uiState.collectAsStateWithLifecycle()
        val skinContext = SkinContext(
            mainViewModel = mainViewModel,
            uiState = uiState,
            searchUiState = searchUiState,
            onSearchQueryChange = onSearchQueryChange,
            onSearchClear = onSearchClear,
            onSearchActiveChange = onSearchActiveChange,
            onSearchResultClick = onSearchResultClick,
            onSearchHistoryClick = onSearchHistoryClick,
            onSearchHistoryRemove = onSearchHistoryRemove,
            onSearchPluginToggle = onSearchPluginToggle,
            isDrawerOpen = drawerState.isOpen,
            openDrawer = {
                scope.launch {
                    drawerState.open()
                    onMenuClick()
                }
            },
            openManage = { manageSheetState.show() },
            openTreatment = {
                treatmentViewModel.refreshState()
                showTreatmentSheet = true
            },
            openScenes = {
                scenesViewModel.refreshState()
                showAutomationSheet = true
            },
            openLoopAction = { showLoopActionSheet = true },
            onNavigate = onNavigate,
            notifications = notifications,
            onDismissNotification = onDismissNotification,
            onNotificationActionClick = onNotificationActionClick,
            autoShowNotificationSheet = autoShowNotificationSheet,
            onAutoShowConsumed = onAutoShowConsumed,
            pumpSetupPlugin = pumpSetupPlugin,
            bgSetupPlugin = bgSetupPlugin,
            bgQualityBadgeIcon = bgQualityBadgeIcon,
            bgQualityBadgeTint = bgQualityBadgeTint,
            bgQualityBadgeDescription = bgQualityBadgeDescription,
            objectivesSetupPlugin = objectivesSetupPlugin,
            objectivesProgressText = objectivesProgressText,
            objectivesProgressDescription = objectivesProgressDescription,
            permissionsMissing = permissionsMissing,
            onPermissionsClick = onPermissionsClick,
            // Total drives nav-button visibility (button stays visible whenever
            // scenes/automation exist, even if currently un-activatable).
            automationTotal = automationState.items.size + automationState.sceneItems.size,
            loopActionAvailable = loopActionState.actionAvailable,
            quickLaunchItems = quickLaunchItems,
            onQuickLaunchActionClick = onQuickLaunchActionClick,
            calcProgress = calcProgress,
            graphViewModel = graphViewModel,
            chipsViewModel = chipsViewModel,
            loopDecisionAt = mainViewModel::loopDecisionAt,
            manageViewModel = manageViewModel,
            statusViewModel = statusViewModel,
            statusLightsDef = statusLightsDef,
            bolusState = bolusState,
            pumpStatusText = pumpStatusText,
            queueStatusText = queueStatusText,
            isPumpCommunicating = isPumpCommunicating,
            profileSwitch = profileSwitch,
            withProfileProtection = withProfileProtection,
            onStopBolus = onStopBolus
        )
        OverviewSkins.byId(skinId).Content(skinContext, Modifier.fillMaxSize())
    }

    // Plugin enable/disable confirmations raised from search results (same dialogs as Config Builder)
    searchUiState.pluginSwitchConfirmation?.let { confirmation ->
        OkCancelDialog(
            title = stringResource(CoreUiStrings.configbuilder_switch_confirmation_title),
            message = stringResource(
                CoreUiStrings.configbuilder_switch_confirmation,
                confirmation.fromName,
                confirmation.toName
            ),
            onConfirm = onConfirmSearchPluginSwitch,
            onDismiss = onDismissSearchPluginSwitch
        )
    }
    searchUiState.hardwarePumpConfirmation?.let { confirmation ->
        OkCancelDialog(
            title = stringResource(CoreUiStrings.confirmation),
            message = confirmation.message,
            onConfirm = onConfirmSearchHardwarePump,
            onDismiss = onDismissSearchHardwarePump
        )
    }


    // Treatment bottom sheet
    if (showTreatmentSheet) {
        val treatmentState by treatmentViewModel.uiState.collectAsStateWithLifecycle()
        TreatmentBottomSheet(
            onDismiss = { showTreatmentSheet = false },
            showCgm = treatmentState.showCgm,
            showCalibration = treatmentState.showCalibration,
            showTreatment = treatmentState.showTreatment,
            showInsulin = treatmentState.showInsulin,
            showCarbs = treatmentState.showCarbs,
            showCalculator = treatmentState.showCalculator,
            isDexcomSource = treatmentState.isDexcomSource,
            showSettingsIcon = treatmentState.showSettingsIcon,
            quickWizardItems = treatmentState.quickWizardItems,
            onNavigate = onNavigate,
            treatmentButtonsDef = treatmentButtonsDef,
        )
    }

    // Automation bottom sheet
    if (showAutomationSheet) {
        ScenesBottomSheet(
            onDismiss = { showAutomationSheet = false },
            automationItems = automationState.items,
            onItemClick = { item -> mainViewModel.requestAutomationConfirmation(item.eventId) },
            sceneItems = automationState.sceneItems,
            onSceneClick = { sceneId -> mainViewModel.requestSceneConfirmation(sceneId) },
            onEditScenesClick = { onNavigate(NavigationRequest.Element(ElementType.SCENE_MANAGEMENT)) }
        )
    }

    // Loop accept action bottom sheet
    if (showLoopActionSheet) {
        val loopState by loopActionViewModel.uiState.collectAsStateWithLifecycle()
        app.aaps.ui.compose.loopSheet.LoopActionBottomSheet(
            state = loopState,
            onPerform = { mainViewModel.performLoopAccept() },
            onDismiss = { showLoopActionSheet = false }
        )
    }

    // Shared confirmation dialog (automation actions, TT presets, scene end — from toolbar or
    // bottom sheets). When the confirmation carries a secondary action (e.g., scene chain skip),
    // render a 3-button dialog; otherwise the standard 2-button OK/Cancel.
    val actionConfirmation by mainViewModel.actionConfirmation.collectAsStateWithLifecycle()
    actionConfirmation?.let { confirmation ->
        val secondaryAction = confirmation.secondaryAction
        val secondaryLabel = confirmation.secondaryLabel
        if (secondaryAction != null && secondaryLabel != null) {
            ThreeButtonDialog(
                title = confirmation.title,
                message = confirmation.message,
                icon = confirmation.icon,
                primaryLabel = confirmation.confirmLabel ?: stringResource(CoreUiStrings.ok),
                onPrimary = { mainViewModel.executeConfirmableAction(confirmation.onConfirmAction) },
                secondaryLabel = secondaryLabel,
                onSecondary = { mainViewModel.executeConfirmableAction(secondaryAction) },
                onDismiss = { mainViewModel.dismissActionConfirmation() }
            )
        } else {
            OkCancelDialog(
                title = confirmation.title,
                message = confirmation.message,
                icon = confirmation.icon,
                onConfirm = { mainViewModel.executeConfirmableAction(confirmation.onConfirmAction) },
                onDismiss = { mainViewModel.dismissActionConfirmation() }
            )
        }
    }

    // Maintenance dialogs (sheets, confirmations, export chain)
    MaintenanceDialogs(
        maintenanceViewModel = maintenanceViewModel,
        showMaintenanceSheet = uiState.showMaintenanceSheet,
        onMaintenanceSheetDismiss = onMaintenanceSheetDismiss,
        onDirectoryClick = onDirectoryClick,
        onImportSettingsNavigate = onImportSettingsNavigate,
        onRecreateActivity = onRecreateActivity,
        onLaunchBrowser = onLaunchBrowser,
        onBringToForeground = onBringToForeground,
        onSnackbar = { snackbarHostState.showSnackbar(it) }
    )

    // About dialog
    if (uiState.showAboutDialog && aboutDialogData != null) {
        AboutAlertDialog(
            data = aboutDialogData,
            onDismiss = onAboutDialogDismiss,
            onOpenBatteryHelp = onOpenBatteryHelp
        )
    }
}
