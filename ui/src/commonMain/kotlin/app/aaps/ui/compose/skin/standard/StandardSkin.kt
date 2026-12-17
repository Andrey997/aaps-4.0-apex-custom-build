package app.aaps.ui.compose.skin.standard

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalAccessibilityManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.aaps.core.interfaces.navigation.ElementType
import app.aaps.core.ui.compose.navigation.NavigationRequest
import app.aaps.core.ui.compose.stringResource
import app.aaps.ui.UiStrings
import app.aaps.ui.compose.main.MainNavigationBar
import app.aaps.ui.compose.main.MainTopBar
import app.aaps.ui.compose.main.VersionOverlay
import app.aaps.ui.compose.overview.EatReminderBanner
import app.aaps.ui.compose.overview.OverviewScreen
import app.aaps.ui.compose.quickLaunch.QuickLaunchToolbar
import app.aaps.ui.compose.skin.OverviewSkin
import app.aaps.ui.compose.skin.SkinContext
import app.aaps.ui.search.SearchResults
import kotlinx.coroutines.delay

/** The main screen as the app has it: the top bar with search, the overview and the bottom bars. */
object StandardSkin : OverviewSkin {

    override val id: String = "standard"

    @Composable
    override fun Content(context: SkinContext, modifier: Modifier) {
        StandardSkinContent(context, modifier)
    }
}

@Composable
private fun StandardSkinContent(context: SkinContext, modifier: Modifier) {
    BoxWithConstraints(modifier = modifier) {
        val density = LocalDensity.current
        val previewMode = maxHeight < PREVIEW_MODE_MIN_HEIGHT
        var chromeVisible by remember { mutableStateOf(false) }
        val showChrome = !previewMode || chromeVisible
        val accessibilityManager = LocalAccessibilityManager.current

        // Measure actual bar heights for content padding in non-preview mode
        var topBarHeightPx by remember { mutableIntStateOf(0) }
        var bottomBarHeightPx by remember { mutableIntStateOf(0) }

        // Over the one-column overview the top bar (menu, search, settings) is a switch with two
        // states, shown or hidden, never half. A push up in the scrolling part hides it; a pull down
        // when that part is already at its top shows it again. The content moves down and up by its
        // height, nothing is drawn over anything. At the start of the app it shows, then hides (a
        // peek), so everyone sees where it is. It stays while a search is open. A tap on the menu
        // button left while it is hidden shows it again too, behind the opening menu.
        //
        // In preview mode (a short window, a phone in landscape) the same gestures show and hide all
        // the bars, which then lie over the content, and the menu button stays in the top left corner.
        // The content takes every touch: a layer over it that only woke the bars ate the first touch,
        // so a swipe on the graphs did not scroll them.
        var overviewStacked by remember { mutableStateOf(false) }
        var topBarHidden by remember { mutableStateOf(false) }
        var topBarPeekDone by rememberSaveable { mutableStateOf(false) }
        val searchActive by rememberUpdatedState(context.searchUiState.isSearchActive)
        val inPreviewMode by rememberUpdatedState(previewMode)
        LaunchedEffect(overviewStacked) {
            if (!overviewStacked || topBarPeekDone) return@LaunchedEffect
            delay(TOP_BAR_PEEK_MS)
            if (!searchActive) topBarHidden = true
            topBarPeekDone = true
        }
        val topBarScrollConnection = remember {
            object : NestedScrollConnection {
                override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                    if (searchActive) return Offset.Zero
                    val userInput = source == NestedScrollSource.UserInput
                    // A push up that the content took, or one it could not take: only the graphs scroll,
                    // and a short set of graphs fits without scrolling. The bar must hide then too
                    val pushUp = consumed.y < -TOP_BAR_SCROLL_THRESHOLD_PX || (userInput && available.y < -TOP_BAR_SCROLL_THRESHOLD_PX)
                    // A drag down that the content could not take: it is at its top already
                    val pullDown = userInput && available.y > TOP_BAR_SCROLL_THRESHOLD_PX
                    if (inPreviewMode) {
                        if (pushUp) chromeVisible = false else if (pullDown) chromeVisible = true
                    } else if (overviewStacked) {
                        if (pushUp) topBarHidden = true else if (pullDown) topBarHidden = false
                    }
                    return Offset.Zero
                }
            }
        }
        // In preview mode the top bar comes and goes with the other bars
        val topBarShown = if (previewMode) showChrome
        else showChrome && !(overviewStacked && topBarHidden && !context.searchUiState.isSearchActive)

        // Auto-hide chrome after timeout, reset when leaving preview mode. Not while the menu or a search
        // is open: the bars shown behind the menu are there when it closes, and the timeout starts then
        val drawerOpen = context.isDrawerOpen
        LaunchedEffect(chromeVisible, previewMode, drawerOpen, context.searchUiState.isSearchActive) {
            if (!previewMode) {
                chromeVisible = false
                return@LaunchedEffect
            }
            if (chromeVisible && !drawerOpen && !context.searchUiState.isSearchActive) {
                // Honours the system "Time to take action" setting: a screen reader user moving
                // through the bars needs longer than 3 s before they hide again.
                delay(accessibilityManager?.calculateRecommendedTimeoutMillis(AUTO_HIDE_DELAY_MS, containsIcons = true, containsControls = true) ?: AUTO_HIDE_DELAY_MS)
                chromeVisible = false
            }
        }

        // topBar/bottomBar are intentionally absent — chrome is rendered as
        // overlays inside the content (see AnimatedVisibility blocks below) so
        // it can hide in preview mode without reflowing layout. The status-bar
        // and navigation-bar protection scrims rely on this: they read raw
        // WindowInsets.statusBars / navigationBars, which would be consumed
        // (returning zero height) if those Scaffold slots were populated.
        Scaffold { scaffoldPadding ->
            val hasToolbar = context.quickLaunchItems.isNotEmpty()

            // Content padding: in preview mode use only system bars;
            // in normal mode add measured bar heights
            // The top bar's height moves with it when it is switched off over the overview
            val topBarSpace by animateDpAsState(
                targetValue = if (topBarShown) with(density) { topBarHeightPx.toDp() } else 0.dp,
                label = "topBarSpace"
            )
            val contentPadding = if (previewMode) scaffoldPadding
            else {
                val bottomBarHeight = with(density) { bottomBarHeightPx.toDp() }
                PaddingValues(
                    top = scaffoldPadding.calculateTopPadding() + topBarSpace,
                    bottom = scaffoldPadding.calculateBottomPadding() + bottomBarHeight
                )
            }

            val activeSceneState by context.mainViewModel.activeSceneState.collectAsStateWithLifecycle()
            val sceneExpired by context.mainViewModel.sceneExpired.collectAsStateWithLifecycle()
            val activeSceneChainTargetName by context.mainViewModel.activeSceneChainTargetName.collectAsStateWithLifecycle()
            val eatReminderState by context.mainViewModel.eatReminderState.collectAsStateWithLifecycle()
            val masterReachable by context.mainViewModel.masterReachable.collectAsStateWithLifecycle()
            // Stable pairing signal — hides the mutating nav buttons on an unpaired client.
            val masterOrPairedClient by context.mainViewModel.masterOrPairedClient.collectAsStateWithLifecycle()
            // (Probe-while-offline is now global — see ComposeMainActivity. This screen still reads
            // masterReachable for its own gating.)
            // In preview mode with the bars hidden, a screen reader user gets them back with an action of the
            // overview: a scroll gesture is hard to make with one, and the action keeps its name
            val showControls = stringResource(UiStrings.a11y_show_controls)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .nestedScroll(topBarScrollConnection)
                    .semantics {
                        if (previewMode && !chromeVisible) {
                            customActions = listOf(CustomAccessibilityAction(showControls) { chromeVisible = true; true })
                        }
                    }
            ) {
                // Main content
                OverviewScreen(
                    profileName = context.uiState.profileName,
                    profilePsId = context.uiState.profilePsId,
                    isProfileModified = context.uiState.isProfileModified,
                    profileProgress = context.uiState.profileProgress,
                    tempTargetText = context.uiState.tempTargetText,
                    tempTargetState = context.uiState.tempTargetState,
                    tempTargetProgress = context.uiState.tempTargetProgress,
                    tempTargetReason = context.uiState.tempTargetReason,
                    tempTargetRecordId = context.uiState.tempTargetRecordId,
                    runningMode = context.uiState.runningMode,
                    runningModeText = context.uiState.runningModeText,
                    runningModeRemaining = context.uiState.runningModeRemaining,
                    runningModeProgress = context.uiState.runningModeProgress,
                    runningModeRecordId = context.uiState.runningModeRecordId,
                    tbrState = context.uiState.tbrState,
                    tbrText = context.uiState.tbrText,
                    tbrProgress = context.uiState.tbrProgress,
                    smbEnabled = context.uiState.smbEnabled,
                    isSimpleMode = context.uiState.isSimpleMode,
                    calcProgress = context.calcProgress,
                    graphViewModel = context.graphViewModel,
                    chipsViewModel = context.chipsViewModel,
                    manageViewModel = context.manageViewModel,
                    statusViewModel = context.statusViewModel,
                    statusLightsDef = context.statusLightsDef,
                    onNavigate = context.onNavigate,
                    onTbrChipClick = context.mainViewModel::showTbrInfo,
                    onIobChipClick = context.chipsViewModel::showIobInfo,
                    notifications = context.notifications,
                    onDismissNotification = context.onDismissNotification,
                    onNotificationActionClick = context.onNotificationActionClick,
                    autoShowNotificationSheet = context.autoShowNotificationSheet,
                    onAutoShowConsumed = context.onAutoShowConsumed,
                    activeSceneState = activeSceneState,
                    sceneExpired = sceneExpired,
                    activeSceneChainTargetName = activeSceneChainTargetName,
                    onEndScene = { context.mainViewModel.requestSceneDeactivation() },
                    onDismissScene = { context.mainViewModel.dismissExpiredScene() },
                    endSceneEnabled = masterReachable,
                    commandsAllowed = masterOrPairedClient,
                    formatDuration = context.mainViewModel::formatDuration,
                    eatReminderBanner = {
                        EatReminderBanner(
                            state = eatReminderState,
                            onStop = context.mainViewModel::stopEatReminder,
                            onExtend = context.mainViewModel::extendEatReminder,
                            // Like End scene: a client's buttons ask the master, which needs the connection.
                            controlsEnabled = masterReachable
                        )
                    },
                    paddingValues = contentPadding,
                    fabBottomOffset = if (hasToolbar && showChrome) 56.dp else 0.dp,
                    // In preview mode the bottom bar lies over the content instead of above it, so the end of each
                    // column needs its height too. The height is kept once measured, so the columns do not move each
                    // time the bars show and hide.
                    overlaidBarsHeight = if (previewMode) with(density) { bottomBarHeightPx.toDp() } else 0.dp,
                    bolusState = context.bolusState,
                    pumpStatusText = context.pumpStatusText,
                    queueStatusText = context.queueStatusText,
                    isPumpCommunicating = context.isPumpCommunicating,
                    onStopBolus = context.onStopBolus,
                    onStackedLayout = { overviewStacked = it },
                    // While the full bar is hidden the menu button stays, in the corner of the BG circle.
                    // A tap opens the menu and shows the bar again behind it (in preview mode all the bars):
                    // when the menu closes, search and settings are there, which reminds where they live.
                    // The menu still takes one tap. The bar comes after the menu is open: shown at the tap,
                    // it stopped the menu opening.
                    onCompactMenuClick = if (!topBarShown) {
                        {
                            context.openDrawer()
                            if (inPreviewMode) chromeVisible = true else topBarHidden = false
                        }
                    } else null
                )

                // Search results overlay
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
                            .padding(contentPadding)
                    )
                }

                // Version overlay. Fixed to the screen, not to the scrolling content. With the top
                // bar shown it is lifted into the bar's empty band under the search bar, so it sits
                // above the profile chip instead of level with the chip's text. In preview mode the
                // content starts right under the status bar, so there it stays at the content's edge.
                // The one-column overview shows the version in its own strip, see OverviewScreenStacked
                if (!overviewStacked) {
                    VersionOverlay(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(contentPadding)
                            .offset(y = if (showChrome) -VERSION_LABEL_LIFT else 0.dp)
                    )
                }

                // Status bar protection scrim — keeps system icons legible
                // against the floating search bar / graph content
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .windowInsetsTopHeight(WindowInsets.statusBars)
                        .background(MaterialTheme.colorScheme.surface)
                )

                // Navigation bar protection scrim
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .windowInsetsBottomHeight(WindowInsets.navigationBars)
                        .background(MaterialTheme.colorScheme.surface)
                )

                // Top bar overlay
                AnimatedVisibility(
                    visible = topBarShown,
                    enter = slideInVertically { -it },
                    exit = slideOutVertically { -it },
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = scaffoldPadding.calculateTopPadding())
                        // Clipped under the status bar: it slid over the clock while it went away
                        .clipToBounds()
                ) {
                    MainTopBar(
                        searchUiState = context.searchUiState,
                        onMenuClick = context.openDrawer,
                        onPreferencesClick = { context.onNavigate(NavigationRequest.Element(ElementType.SETTINGS)) },
                        onSearchQueryChange = context.onSearchQueryChange,
                        onSearchClear = context.onSearchClear,
                        onSearchActiveChange = context.onSearchActiveChange,
                        isSimpleMode = context.uiState.isSimpleMode,
                        // Guard against transient 0 heights during AnimatedVisibility exit:
                        // the resulting contentPadding invalidation can schedule a remeasure
                        // on a node that's losing its owner — crashes in dispatchDraw.
                        modifier = Modifier.onSizeChanged {
                            if (it.height > 0 && it.height != topBarHeightPx) topBarHeightPx = it.height
                        }
                    )
                }

                // Bottom bar overlay
                AnimatedVisibility(
                    visible = showChrome,
                    enter = slideInVertically { it },
                    exit = slideOutVertically { it },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = scaffoldPadding.calculateBottomPadding())
                ) {
                    MainNavigationBar(
                        onManageClick = context.openManage,
                        onTreatmentClick = context.openTreatment,
                        masterOrPairedClient = masterOrPairedClient,
                        onAutomationClick = context.openScenes,
                        // Total drives nav-button visibility (button stays visible whenever
                        // scenes/automation exist, even if currently un-activatable).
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
                        onLoopActionClick = context.openLoopAction,
                        modifier = Modifier.onSizeChanged {
                            if (it.height > 0 && it.height != bottomBarHeightPx) bottomBarHeightPx = it.height
                        }
                    )
                }

                // Quick launch toolbar overlay
                AnimatedVisibility(
                    visible = hasToolbar && showChrome,
                    enter = slideInVertically { it },
                    exit = slideOutVertically { it },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(
                            bottom = scaffoldPadding.calculateBottomPadding() +
                                with(density) { bottomBarHeightPx.toDp() } + 8.dp
                        )
                ) {
                    QuickLaunchToolbar(
                        items = context.quickLaunchItems,
                        onActionClick = context.onQuickLaunchActionClick,
                    )
                }
            }
        }
    }
}

private val PREVIEW_MODE_MIN_HEIGHT: Dp = 500.dp
private const val AUTO_HIDE_DELAY_MS = 3000L

/** How long the top bar shows at the start of the app before it hides, see topBarHidden. */
private const val TOP_BAR_PEEK_MS = 1500L

/** A scroll step smaller than this does not switch the top bar, so a jitter does not flicker it. */
private const val TOP_BAR_SCROLL_THRESHOLD_PX = 4f

/**
 * How far the version label is lifted above the content's top edge while the top bar is shown. The
 * bar has 8 dp of nothing under its search bar and the first chip starts a few dp into the content;
 * this centers the 12 dp label between the two.
 */
private val VERSION_LABEL_LIFT: Dp = 6.dp
