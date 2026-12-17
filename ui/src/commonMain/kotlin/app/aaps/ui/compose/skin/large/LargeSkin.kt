package app.aaps.ui.compose.skin.large

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.aaps.core.interfaces.navigation.ElementType
import app.aaps.core.keys.IntNonKey
import app.aaps.core.ui.CoreUiStrings
import app.aaps.core.ui.compose.AapsTheme
import app.aaps.core.ui.compose.LocalClientRole
import app.aaps.core.ui.compose.LocalConfig
import app.aaps.core.ui.compose.LocalDecimalFormatter
import app.aaps.core.ui.compose.LocalPreferences
import app.aaps.core.ui.compose.dialogs.OkCancelDialog
import app.aaps.core.ui.compose.navigation.NavigationRequest
import app.aaps.core.ui.compose.pump.PumpActivityDialog
import app.aaps.core.ui.compose.pump.PumpActivityFab
import app.aaps.core.ui.compose.stringResource
import app.aaps.core.ui.compose.ttReasonColor
import app.aaps.ui.UiStrings
import app.aaps.ui.compose.main.MainNavigationBar
import app.aaps.ui.compose.main.TempTargetChipState
import app.aaps.ui.compose.notificationsSheet.NotificationBottomSheet
import app.aaps.ui.compose.overview.EatReminderBanner
import app.aaps.ui.compose.overview.OverviewStatusSection
import app.aaps.ui.compose.overview.aapsClient.AapsClientStatusCard
import app.aaps.ui.compose.overview.chips.toColor
import app.aaps.ui.compose.overview.chips.toIcon
import app.aaps.ui.compose.scenes.ActiveSceneBanner
import app.aaps.ui.compose.skin.OverviewSkin
import app.aaps.ui.compose.skin.SkinContext
import app.aaps.ui.search.SearchResults

/**
 * The large skin: the BG number big in a ring coloured by the range from the settings, IOB, COB and basal at its
 * left, the loop, target and profile at its right, the supplies in one low row, the graph on all the room that is
 * left, and the user's quick launch buttons as coloured icons above the bottom tabs. Its colours are its own, see
 * [LargeSkinPalette].
 */
object LargeSkin : OverviewSkin {

    override val id: String = "large"

    @Composable
    override fun Content(context: SkinContext, modifier: Modifier) {
        LargeSkinTheme {
            LargeSkinContent(context, modifier)
        }
    }
}

@Composable
private fun LargeSkinContent(context: SkinContext, modifier: Modifier) {
    val palette = LocalLargeSkinPalette.current
    val mainViewModel = context.mainViewModel
    val masterReachable by mainViewModel.masterReachable.collectAsStateWithLifecycle()
    val masterOrPairedClient by mainViewModel.masterOrPairedClient.collectAsStateWithLifecycle()

    var showNotificationSheet by remember { mutableStateOf(false) }
    var showPumpActivityDialog by remember { mutableStateOf(false) }
    LaunchedEffect(context.autoShowNotificationSheet) {
        if (context.autoShowNotificationSheet) {
            showNotificationSheet = true
            context.onAutoShowConsumed()
        }
    }

    // The reading the finger picked on the graph, read by the loop decision sheet
    val selection = remember { LargeChartSelection() }
    Box(modifier = modifier.background(palette.background)) {
        Column(modifier = Modifier.fillMaxSize()) {
            LargeHeader(
                context = context,
                onNotificationsClick = { showNotificationSheet = true },
                modifier = Modifier.windowInsetsPadding(WindowInsets.statusBars)
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                LargeOverview(
                    context = context,
                    commandsAllowed = masterOrPairedClient,
                    endSceneEnabled = masterReachable,
                    selection = selection,
                    modifier = Modifier.fillMaxSize()
                )
                if (context.searchUiState.isSearchActive) {
                    SearchResults(
                        results = context.searchUiState.results,
                        wikiResults = context.searchUiState.wikiResults,
                        isSearching = context.searchUiState.isSearching,
                        isSearchingWiki = context.searchUiState.isSearchingWiki,
                        wikiOffline = context.searchUiState.wikiOffline,
                        revision = context.searchUiState.revision,
                        onResultClick = context.onSearchResultClick,
                        onPluginToggle = context.onSearchPluginToggle,
                        query = context.searchUiState.query,
                        history = context.searchUiState.history,
                        onHistoryClick = context.onSearchHistoryClick,
                        onHistoryRemove = context.onSearchHistoryRemove,
                        modifier = Modifier
                            .fillMaxSize()
                            .background(palette.background)
                    )
                }
                val bolusState = context.bolusState
                PumpActivityFab(
                    visible = context.isPumpCommunicating || (bolusState != null && bolusState.isSMB),
                    bolusState = bolusState,
                    onClick = { showPumpActivityDialog = true },
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 16.dp, bottom = 16.dp)
                )
            }
            LargeActionPanel(
                items = context.quickLaunchItems,
                onActionClick = context.onQuickLaunchActionClick,
                modifier = Modifier.padding(start = 14.dp, end = 14.dp, bottom = 6.dp)
            )
            // The tabs on the darkest colour, down to the screen edge under the system buttons
            Column(modifier = Modifier.background(palette.navigation)) {
                MaterialTheme(colorScheme = MaterialTheme.colorScheme.copy(surfaceContainer = palette.navigation)) {
                    MainNavigationBar(
                        onManageClick = context.openManage,
                        onTreatmentClick = context.openTreatment,
                        masterOrPairedClient = masterOrPairedClient,
                        onAutomationClick = context.openScenes,
                        automationTotal = context.automationTotal,
                        pumpSetupPlugin = context.pumpSetupPlugin,
                        bgSetupPlugin = context.bgSetupPlugin,
                        bgQualityBadgeIcon = context.bgQualityBadgeIcon,
                        bgQualityBadgeTint = context.bgQualityBadgeTint,
                        bgQualityBadgeDescription = context.bgQualityBadgeDescription,
                        objectivesSetupPlugin = context.objectivesSetupPlugin,
                        objectivesProgressText = context.objectivesProgressText,
                        objectivesProgressDescription = context.objectivesProgressDescription,
                        onNavigate = context.onNavigate,
                        permissionsMissing = context.permissionsMissing,
                        onPermissionsClick = context.onPermissionsClick,
                        loopActionAvailable = context.loopActionAvailable,
                        onLoopActionClick = context.openLoopAction
                    )
                }
                Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
            }
        }
        LoopDecisionSheet(
            context = context,
            selection = selection,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.navigationBars)
        )
    }

    if (showPumpActivityDialog) {
        PumpActivityDialog(
            bolusState = context.bolusState,
            pumpStatus = context.pumpStatusText,
            queueStatus = context.queueStatusText,
            isModal = false,
            onStop = context.onStopBolus,
            onDismiss = { showPumpActivityDialog = false }
        )
    }
    if (showNotificationSheet && context.notifications.isNotEmpty()) {
        NotificationBottomSheet(
            notifications = context.notifications,
            onDismissSheet = { showNotificationSheet = false },
            onDismissNotification = context.onDismissNotification,
            onNotificationActionClick = context.onNotificationActionClick
        )
    }
}

/** The main part: banners, the dial card, the supplies and the BG graph on the first screen, the other graphs under it. */
@Composable
private fun LargeOverview(
    context: SkinContext,
    commandsAllowed: Boolean,
    endSceneEnabled: Boolean,
    selection: LargeChartSelection,
    modifier: Modifier
) {
    val palette = LocalLargeSkinPalette.current
    val mainViewModel = context.mainViewModel
    val uiState = context.uiState
    val config = LocalConfig.current
    val role = LocalClientRole.current
    val decimalFormatter = LocalDecimalFormatter.current
    val bgInfoState by context.graphViewModel.bgInfoState.collectAsStateWithLifecycle()
    val chartConfig by context.graphViewModel.chartConfigFlow.collectAsStateWithLifecycle()
    val iobUiState by context.chipsViewModel.iobUiState.collectAsStateWithLifecycle()
    val cobUiState by context.chipsViewModel.cobUiState.collectAsStateWithLifecycle()
    val statusState by context.statusViewModel.uiState.collectAsStateWithLifecycle()
    val activeSceneState by mainViewModel.activeSceneState.collectAsStateWithLifecycle()
    val sceneExpired by mainViewModel.sceneExpired.collectAsStateWithLifecycle()
    val activeSceneChainTargetName by mainViewModel.activeSceneChainTargetName.collectAsStateWithLifecycle()
    val eatReminderState by mainViewModel.eatReminderState.collectAsStateWithLifecycle()
    var statusExpanded by rememberSaveable { mutableStateOf(false) }

    val scoped = activeSceneState?.scopedRecords
    val runningModeSceneManaged = scoped?.rmId?.let { it == uiState.runningModeRecordId && it > 0 } == true
    val profileSceneManaged = scoped?.psId?.let { it == uiState.profilePsId && it > 0 } == true

    val graphConfig by context.graphViewModel.graphConfigFlow.collectAsStateWithLifecycle()
    val chartView = remember { LargeChartView() }
    var profileSheet by remember { mutableStateOf(false) }
    val bgHeight by LocalPreferences.current.observe(IntNonKey.OverviewSkinBgHeight).collectAsStateWithLifecycle()
    val density = LocalDensity.current
    var topHeight by remember { mutableStateOf(0.dp) }
    // The top and the BG graph fill the first screen: the graph takes what the top leaves. The graphs below it come
    // after, as in the standard look, and the screen scrolls to them.
    BoxWithConstraints(modifier = modifier) {
        // The height set by the pencil, or by default what the top leaves on the first screen
        val graphHeight = if (bgHeight > 0) bgHeight.dp
        else (maxHeight - topHeight - SPACING - PADDING_TOP - PADDING_BOTTOM).coerceAtLeast(MIN_BG_HEIGHT_DP.dp)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 14.dp, end = 14.dp, top = PADDING_TOP, bottom = PADDING_BOTTOM),
            verticalArrangement = Arrangement.spacedBy(SPACING)
        ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(SPACING),
            modifier = Modifier.onSizeChanged { topHeight = with(density) { it.height.toDp() } }
        ) {
        ActiveSceneBanner(
            activeState = activeSceneState,
            expired = sceneExpired,
            chainTargetName = activeSceneChainTargetName,
            onEndClick = { mainViewModel.requestSceneDeactivation() },
            onDismiss = { mainViewModel.dismissExpiredScene() },
            endEnabled = endSceneEnabled,
            formatDuration = mainViewModel::formatDuration
        )
        EatReminderBanner(
            state = eatReminderState,
            onStop = mainViewModel::stopEatReminder,
            onExtend = mainViewModel::extendEatReminder,
            controlsEnabled = endSceneEnabled
        )

        val sensitivity by context.chipsViewModel.sensitivityUiState.collectAsStateWithLifecycle()
        var sensitivityDialog by remember { mutableStateOf(false) }
        LargeCard(contentPadding = 8.dp, spacing = TILE_GAP) {
            // The profile and the target over the whole width, so a long name fits. A changed profile and a temp
            // target are highlighted, as on the standard screen.
            Row(horizontalArrangement = Arrangement.spacedBy(TILE_GAP), modifier = Modifier.fillMaxWidth()) {
                val profileName = uiState.profileOriginalName.ifEmpty { uiState.profileName }.ifEmpty { stringResource(CoreUiStrings.no_profile_set) }
                LargeValueTile(
                    label = stringResource(CoreUiStrings.profile),
                    value = if (uiState.profileRemaining.isEmpty()) profileName
                    else stringResource(UiStrings.skin_two_values, profileName, uiState.profileRemaining),
                    note = if (uiState.profilePercentage != 100) stringResource(CoreUiStrings.units_format_percent, uiState.profilePercentage) else null,
                    noteColor = palette.insulin,
                    highlight = if (uiState.isProfileModified) palette.insulin else null,
                    marked = profileSceneManaged,
                    // The profile switch in a sheet, behind the protection of the profile screen
                    onClick = {
                        if (context.profileSwitch != null) context.withProfileProtection { profileSheet = true }
                        else context.onNavigate(NavigationRequest.Element(ElementType.PROFILE_MANAGEMENT))
                    },
                    modifier = Modifier.weight(1f)
                )
                val ttAllowed = commandsAllowed && role.allows(ElementType.TEMP_TARGET_MANAGEMENT.role)
                val ttColor = uiState.tempTargetReason.ttReasonColor(AapsTheme.generalColors)
                LargeValueTile(
                    label = stringResource(UiStrings.skin_tile_target),
                    value = uiState.tempTargetValue.ifEmpty { uiState.tempTargetText },
                    note = uiState.tempTargetRemaining.ifEmpty { null },
                    noteColor = ttColor,
                    highlight = if (uiState.tempTargetState == TempTargetChipState.Active) ttColor else null,
                    onClick = if (ttAllowed) {
                        { context.onNavigate(NavigationRequest.Element(ElementType.TEMP_TARGET_MANAGEMENT)) }
                    } else null,
                    modifier = Modifier.weight(1f)
                )
            }
            // The dial with three tiles on each side: IOB, COB, basal at the left, the loop, sensitivity, deltas at the right
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(TILE_GAP),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Both columns share the room left by the dial equally, so the tiles have the same width on any screen
                Column(verticalArrangement = Arrangement.spacedBy(TILE_GAP), modifier = Modifier.weight(1f)) {
                    LargeValueTile(
                        label = stringResource(CoreUiStrings.iob),
                        value = decimalFormatter.to2Decimal(iobUiState.iobTotal),
                        onClick = context.chipsViewModel::showIobInfo
                    )
                    // With carbs still needed the tile says how many, in the colour of a low
                    LargeValueTile(
                        label = stringResource(CoreUiStrings.cob),
                        value = decimalFormatter.to0Decimal(cobUiState.cobValue),
                        onClick = null,
                        note = if (cobUiState.carbsReq > 0) stringResource(UiStrings.skin_carbs_needed, cobUiState.carbsReq) else null
                    )
                    LargeValueTile(
                        label = stringResource(CoreUiStrings.basal),
                        // The rate the pump gives now in U/h; the share of the profile basal beside the name while a temp basal runs
                        value = uiState.basalRate?.let { stringResource(CoreUiStrings.pump_base_basal_rate_dynamic, decimalFormatter.to2Decimal(it)) } ?: "",
                        note = uiState.tbrText.ifEmpty { null },
                        noteColor = palette.basalLabel,
                        onClick = mainViewModel::showTbrInfo
                    )
                }
                LargeBgDial(
                    bgInfo = bgInfoState.bgInfo,
                    lowMark = chartConfig.lowMark,
                    highMark = chartConfig.highMark,
                    calcProgress = context.calcProgress,
                    timeAgoText = bgInfoState.timeAgoText
                )
                Column(verticalArrangement = Arrangement.spacedBy(TILE_GAP), modifier = Modifier.weight(1f)) {
                    // The running mode by its usual icon in its colour; the value says SMB when it is on
                    val runningModeAllowed = commandsAllowed && role.allows(ElementType.RUNNING_MODE.role)
                    LargeValueTile(
                        label = stringResource(CoreUiStrings.loop),
                        value = uiState.runningModeRemaining.ifEmpty { if (uiState.smbEnabled) stringResource(UiStrings.skin_loop_smb) else "" },
                        icon = uiState.runningMode?.toIcon(),
                        iconColor = uiState.runningMode?.toColor() ?: palette.textMuted,
                        marked = runningModeSceneManaged,
                        onClick = if (runningModeAllowed) {
                            { context.onNavigate(NavigationRequest.Element(ElementType.RUNNING_MODE)) }
                        } else null
                    )
                    // The sensitivity found by autosens; its details in a dialog, as on the standard screen
                    // The app leaves the percent empty at exactly 100%; the tile says it
                    val sensPercent = sensitivity.asText.ifEmpty { if (sensitivity.hasData) stringResource(CoreUiStrings.autosens_short, 100.0) else "" }
                    // With a variable ISF the ISF the algorithm uses is the value and the percent goes beside the name
                    val variableIsf = sensitivity.isfFrom.isNotEmpty() && sensitivity.isfTo.isNotEmpty()
                    LargeValueTile(
                        label = stringResource(UiStrings.skin_tile_sensitivity),
                        value = if (variableIsf) stringResource(UiStrings.skin_isf_change, sensitivity.isfFrom, sensitivity.isfTo) else sensPercent,
                        note = if (variableIsf) sensPercent.ifEmpty { null } else null,
                        noteColor = palette.textSecondary,
                        onClick = if (sensitivity.dialogText.isNotEmpty()) {
                            { sensitivityDialog = true }
                        } else null
                    )
                    val bg = bgInfoState.bgInfo
                    LargeValueTile(
                        label = stringResource(UiStrings.skin_tile_deltas),
                        value = if (bg == null) "" else stringResource(UiStrings.skin_two_values, bg.shortAvgDeltaText ?: NO_VALUE, bg.longAvgDeltaText ?: NO_VALUE),
                        onClick = null
                    )
                }
            }
        }
        if (sensitivityDialog) {
            OkCancelDialog(
                title = stringResource(CoreUiStrings.sensitivity),
                message = sensitivity.dialogText,
                onConfirm = { sensitivityDialog = false },
                onDismiss = { sensitivityDialog = false }
            )
        }

        if (config.AAPSCLIENT) {
            val nsClientStatus by context.graphViewModel.nsClientStatusFlow.collectAsStateWithLifecycle()
            val flavorTint = when {
                config.AAPSCLIENT3 -> AapsTheme.generalColors.flavorClient3Tint
                config.AAPSCLIENT2 -> AapsTheme.generalColors.flavorClient2Tint
                else               -> AapsTheme.generalColors.flavorClient1Tint
            }
            AapsClientStatusCard(statusData = nsClientStatus, flavorTint = flavorTint)
        }

        if (statusExpanded) {
            OverviewStatusSection(
                sensorStatus = statusState.sensorStatus,
                insulinStatus = statusState.insulinStatus,
                cannulaStatus = statusState.cannulaStatus,
                batteryStatus = statusState.batteryStatus,
                showFill = statusState.showFill,
                showPumpBatteryChange = statusState.showPumpBatteryChange,
                commandsAllowed = commandsAllowed,
                onNavigate = context.onNavigate,
                statusLightsDef = context.statusLightsDef,
                expanded = true,
                onExpandedChange = { statusExpanded = it }
            )
        } else {
            LargeSuppliesRow(
                items = listOfNotNull(statusState.cannulaStatus, statusState.insulinStatus, statusState.sensorStatus, statusState.batteryStatus),
                onClick = { statusExpanded = true }
            )
        }

        }

        Surface(
            shape = RoundedCornerShape(22.dp),
            color = palette.card,
            modifier = Modifier
                .height(graphHeight)
                .fillMaxWidth()
        ) {
            LargeChart(
                context = context,
                selection = selection,
                view = chartView,
                editable = !uiState.isSimpleMode,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 4.dp, end = 8.dp, top = 4.dp, bottom = 8.dp)
            )
        }
        LargeChartStrips(
            vm = context.graphViewModel,
            graphs = graphConfig.secondaryGraphs,
            view = chartView,
            selection = selection,
            editable = !uiState.isSimpleMode
        )
        if (profileSheet) context.profileSwitch?.let {
            LargeProfileSheet(
                vm = it,
                onEdit = {
                    profileSheet = false
                    context.onNavigate(NavigationRequest.Element(ElementType.PROFILE_MANAGEMENT))
                },
                onDismiss = { profileSheet = false }
            )
        }
        }
    }
}

/** A rounded card on the skin's card colour, the way the dial and the graph are grouped. */
@Composable
internal fun LargeCard(
    modifier: Modifier = Modifier,
    contentPadding: Dp = 10.dp,
    spacing: Dp = 12.dp,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = LocalLargeSkinPalette.current.card,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            verticalArrangement = Arrangement.spacedBy(spacing)
        ) {
            content()
        }
    }
}

private const val NO_VALUE = "–"
private val SPACING = 8.dp
private val PADDING_TOP = 2.dp
private val PADDING_BOTTOM = 6.dp
