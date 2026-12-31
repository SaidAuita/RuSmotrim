package com.rusmotrim.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.awt.ComposeWindow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Tray
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberTrayState
import androidx.compose.ui.window.rememberWindowState
import com.rusmotrim.app.data.download.PlatformStorageBridge
import com.rusmotrim.app.data.model.CinemaFormatTab
import com.rusmotrim.app.data.model.FavoriteKind
import com.rusmotrim.app.data.model.LocalDownloadStatus
import com.rusmotrim.app.data.model.PhonotekaFormatTab
import com.rusmotrim.app.data.model.PlayableMediaItem
import com.rusmotrim.app.data.model.PlaybackSession
import com.rusmotrim.app.data.model.SmotrimBrandCategory
import com.rusmotrim.app.data.model.SmotrimChannelGroup
import com.rusmotrim.app.data.model.TvUiMode
import com.rusmotrim.app.desktop.DesktopBackDispatcher
import com.rusmotrim.app.desktop.DesktopVideoPlayerLauncher
import com.rusmotrim.app.desktop.Windows11WindowIntegration
import com.rusmotrim.app.ui.PlaybackLaunchCommand
import com.rusmotrim.app.ui.SmotrimViewModel
import com.rusmotrim.app.ui.components.DownloadQualityPickerDialog
import com.rusmotrim.app.ui.components.DuneMiniRemoteBar
import com.rusmotrim.app.ui.components.PlaybackTargetBadgeButton
import com.rusmotrim.app.ui.components.PlaybackTargetPickerDialog
import com.rusmotrim.app.ui.screens.BrandDetailOverlayScreen
import com.rusmotrim.app.ui.screens.CatalogRubricsScreen
import com.rusmotrim.app.ui.screens.CinemaHallScreen
import com.rusmotrim.app.ui.screens.GlobalSearchScreen
import com.rusmotrim.app.ui.screens.HomeShowcaseScreen
import com.rusmotrim.app.ui.screens.LiveTvAndArchiveScreen
import com.rusmotrim.app.ui.screens.LocalDownloadsScreen
import com.rusmotrim.app.ui.screens.MyShelfFavoritesScreen
import com.rusmotrim.app.ui.screens.PersonDetailOverlayScreen
import com.rusmotrim.app.ui.screens.PhonotekaScreen
import com.rusmotrim.app.ui.screens.ShelfSubTab
import com.rusmotrim.app.ui.screens.SmotrimSettingsScreen
import com.rusmotrim.app.ui.screens.WatchHistoryScreen
import com.rusmotrim.app.ui.theme.LocalIsDesktopApp
import com.rusmotrim.app.ui.theme.LocalIsTvInterface
import com.rusmotrim.app.ui.theme.RuSmotrimTheme
import com.rusmotrim.app.ui.theme.SmotrimBgDark
import com.rusmotrim.app.ui.theme.SmotrimSurfaceDark
import com.rusmotrim.app.ui.tv.TvLampaSection
import com.rusmotrim.app.ui.tv.TvLampaSidebar
import com.rusmotrim.app.ui.tv.TvLampaTopBar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.awt.Dimension
import java.io.File

private enum class DesktopTab(val titleRu: String, val icon: ImageVector) {
    HOME("Главная", Icons.Filled.Home),
    SEARCH("Поиск", Icons.Filled.Search),
    LIVE_TV("Эфир и Архив", Icons.Filled.LiveTv),
    CINEMA("Кинозал", Icons.Filled.Movie),
    PHONOTEKA("Фонотека", Icons.Filled.Headphones),
    CATALOG("Телепроекты", Icons.Filled.VideoLibrary),
    HISTORY("История", Icons.Filled.History),
    FAVORITES("Избранное", Icons.Filled.Star),
    DOWNLOADS("Загрузки", Icons.Filled.Download),
    SETTINGS("Настройки", Icons.Filled.Settings),
}

fun main() {
    Windows11WindowIntegration.configureSystemLookAndFeel()
    val app = RuSmotrimApp().apply { onCreate() }
    val vm = SmotrimViewModel(app)

    application {
        val windowState = rememberWindowState(
            size = DpSize(1360.dp, 860.dp),
            position = WindowPosition.Aligned(Alignment.Center),
        )
        var isWindowVisible by remember { mutableStateOf(true) }
        val downloads by vm.downloadsFlow.collectAsState()
        val hasActiveDownloads = remember(downloads) {
            downloads.any { it.status == LocalDownloadStatus.DOWNLOADING || it.status == LocalDownloadStatus.QUEUED }
        }
        val iconPainter = painterResource("rusmotrim_icon.png")
        val trayState = rememberTrayState()
        var searchTrigger by remember { mutableIntStateOf(0) }
        var cinemaSearchTrigger by remember { mutableIntStateOf(0) }
        var phonotekaSearchTrigger by remember { mutableIntStateOf(0) }
        var desktopTab by remember { mutableStateOf(DesktopTab.HOME) }
        var previousDesktopTab by remember { mutableStateOf<DesktopTab?>(null) }
        var tvSection by remember { mutableStateOf(TvLampaSection.HOME) }
        var previousTvSection by remember { mutableStateOf<TvLampaSection?>(null) }

        val navigateToDesktopTab: (DesktopTab) -> Unit = { nextTab ->
            if (nextTab == DesktopTab.SEARCH && desktopTab != DesktopTab.SEARCH) {
                previousDesktopTab = desktopTab
            } else if (nextTab != DesktopTab.SEARCH) {
                previousDesktopTab = null
            }
            desktopTab = nextTab
        }
        val navigateToTvSection: (TvLampaSection) -> Unit = { nextSec ->
            if (nextSec == TvLampaSection.SEARCH && tvSection != TvLampaSection.SEARCH) {
                previousTvSection = tvSection
            } else if (nextSec != TvLampaSection.SEARCH) {
                previousTvSection = null
            }
            tvSection = nextSec
        }
        val navigateBackFromSearch: () -> Boolean = {
            val isTv = vm.settingsFlow.value.tvUiMode == TvUiMode.TV
            if (isTv && tvSection == TvLampaSection.SEARCH && previousTvSection != null) {
                tvSection = previousTvSection!!
                previousTvSection = null
                true
            } else if (!isTv && desktopTab == DesktopTab.SEARCH && previousDesktopTab != null) {
                desktopTab = previousDesktopTab!!
                previousDesktopTab = null
                true
            } else {
                false
            }
        }

        if (!isWindowVisible || hasActiveDownloads) {
            Tray(
                state = trayState,
                icon = iconPainter,
                tooltip = "RuSmotrim v${BuildConfig.VERSION_NAME}",
                onAction = { isWindowVisible = true },
                menu = {
                    Item("Открыть RuSmotrim", onClick = { isWindowVisible = true })
                    Item("Переключить интерфейс Десктоп / Lampa ТВ", onClick = {
                        val cur = vm.settingsFlow.value.tvUiMode
                        vm.setTvUiMode(if (cur == TvUiMode.TV) TvUiMode.PHONE else TvUiMode.TV)
                        isWindowVisible = true
                    })
                    Separator()
                    Item("Выход", onClick = ::exitApplication)
                },
            )
        }

        if (isWindowVisible) {
            Window(
                onCloseRequest = {
                    if (hasActiveDownloads) {
                        isWindowVisible = false
                    } else {
                        exitApplication()
                    }
                },
                state = windowState,
                title = "RuSmotrim v${BuildConfig.VERSION_NAME} — Медиаплатформа «Смотрим»",
                icon = iconPainter,
                onPreviewKeyEvent = { ev ->
                    if (ev.type == KeyEventType.KeyDown) {
                        when {
                            ev.isAltPressed && ev.key == Key.Enter -> {
                                windowState.placement = if (windowState.placement == WindowPlacement.Fullscreen) {
                                    WindowPlacement.Floating
                                } else {
                                    WindowPlacement.Fullscreen
                                }
                                true
                            }
                            ev.key == Key.Escape -> {
                                if (DesktopBackDispatcher.dispatchBack()) {
                                    true
                                } else if (vm.closePersonDetail()) {
                                    true
                                } else if (vm.popBrandDetail()) {
                                    true
                                } else if (vm.closeOpenedCinemaShelf()) {
                                    true
                                } else if (vm.closeOpenedPhonotekaShelf()) {
                                    true
                                } else if (navigateBackFromSearch()) {
                                    true
                                } else {
                                    false
                                }
                            }
                            ev.key == Key.F9 -> {
                                val isTv = vm.settingsFlow.value.tvUiMode == TvUiMode.TV
                                val noOverlays = vm.personDetailFlow.value == null && vm.activeBrandDetailFlow.value == null
                                val inCinema = noOverlays && ((isTv && tvSection == TvLampaSection.CINEMA) || (!isTv && desktopTab == DesktopTab.CINEMA))
                                val inPhono = noOverlays && ((isTv && tvSection == TvLampaSection.PHONOTEKA) || (!isTv && desktopTab == DesktopTab.PHONOTEKA))
                                when {
                                    inCinema -> {
                                        vm.cycleCinemaViewMode()
                                        true
                                    }
                                    inPhono -> {
                                        vm.cyclePhonotekaViewMode()
                                        true
                                    }
                                    else -> false
                                }
                            }
                            ev.key == Key.F10 -> {
                                val isTv = vm.settingsFlow.value.tvUiMode == TvUiMode.TV
                                val noOverlays = vm.personDetailFlow.value == null && vm.activeBrandDetailFlow.value == null
                                val inCinema = noOverlays && ((isTv && tvSection == TvLampaSection.CINEMA) || (!isTv && desktopTab == DesktopTab.CINEMA))
                                val inPhono = noOverlays && ((isTv && tvSection == TvLampaSection.PHONOTEKA) || (!isTv && desktopTab == DesktopTab.PHONOTEKA))
                                when {
                                    inCinema -> vm.toggleCinemaFiltersPanel()
                                    inPhono -> vm.togglePhonotekaFiltersPanel()
                                    else -> {
                                        vm.closeAllOverlays()
                                        desktopTab = DesktopTab.CINEMA
                                        tvSection = TvLampaSection.CINEMA
                                    }
                                }
                                true
                            }
                            ev.key == Key.F11 -> {
                                val isTv = vm.settingsFlow.value.tvUiMode == TvUiMode.TV
                                val noOverlays = vm.personDetailFlow.value == null && vm.activeBrandDetailFlow.value == null
                                val inCinema = noOverlays && ((isTv && tvSection == TvLampaSection.CINEMA) || (!isTv && desktopTab == DesktopTab.CINEMA))
                                val inPhono = noOverlays && ((isTv && tvSection == TvLampaSection.PHONOTEKA) || (!isTv && desktopTab == DesktopTab.PHONOTEKA))
                                when {
                                    inCinema -> vm.cycleCinemaSortMode()
                                    inPhono -> vm.cyclePhonotekaSortMode()
                                    else -> {
                                        vm.closeAllOverlays()
                                        desktopTab = DesktopTab.DOWNLOADS
                                        tvSection = TvLampaSection.DOWNLOADS
                                    }
                                }
                                true
                            }
                            ev.key == Key.F12 -> {
                                val isTv = vm.settingsFlow.value.tvUiMode == TvUiMode.TV
                                val noOverlays = vm.personDetailFlow.value == null && vm.activeBrandDetailFlow.value == null
                                val inCinema = noOverlays && ((isTv && tvSection == TvLampaSection.CINEMA) || (!isTv && desktopTab == DesktopTab.CINEMA))
                                val inPhono = noOverlays && ((isTv && tvSection == TvLampaSection.PHONOTEKA) || (!isTv && desktopTab == DesktopTab.PHONOTEKA))
                                when {
                                    inCinema -> cinemaSearchTrigger++
                                    inPhono -> phonotekaSearchTrigger++
                                    else -> {
                                        vm.closeAllOverlays()
                                        navigateToDesktopTab(DesktopTab.SEARCH)
                                        navigateToTvSection(TvLampaSection.SEARCH)
                                        searchTrigger++
                                    }
                                }
                                true
                            }
                            else -> false
                        }
                    } else {
                        false
                    }
                },
            ) {
                LaunchedEffect(window) {
                    window.minimumSize = Dimension(920, 620)
                    Windows11WindowIntegration.applyWindows11DarkTitleBar(window)
                }

                RuSmotrimTheme {
                    DesktopSmotrimRoot(
                        composeWindow = window,
                        vm = vm,
                        desktopTab = desktopTab,
                        previousDesktopTab = previousDesktopTab,
                        onSelectDesktopTab = navigateToDesktopTab,
                        tvSection = tvSection,
                        previousTvSection = previousTvSection,
                        onSelectTvSection = navigateToTvSection,
                        onNavigateBackFromSearch = { navigateBackFromSearch() },
                        searchFocusTrigger = searchTrigger,
                        cinemaSearchFocusTrigger = cinemaSearchTrigger,
                        phonotekaSearchFocusTrigger = phonotekaSearchTrigger,
                        onBumpSearchFocus = { searchTrigger++ },
                    )
                }
            }
        }
    }
}

@Composable
private fun DesktopSmotrimRoot(
    composeWindow: ComposeWindow,
    vm: SmotrimViewModel,
    desktopTab: DesktopTab,
    previousDesktopTab: DesktopTab?,
    onSelectDesktopTab: (DesktopTab) -> Unit,
    tvSection: TvLampaSection,
    previousTvSection: TvLampaSection?,
    onSelectTvSection: (TvLampaSection) -> Unit,
    onNavigateBackFromSearch: () -> Unit,
    searchFocusTrigger: Int,
    cinemaSearchFocusTrigger: Int,
    phonotekaSearchFocusTrigger: Int,
    onBumpSearchFocus: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val settings by vm.settingsFlow.collectAsState()
    val homeState by vm.homeState.collectAsState()
    val searchState by vm.searchState.collectAsState()
    val catalogState by vm.catalogState.collectAsState()
    val cinemaState by vm.cinemaState.collectAsState()
    val phonotekaState by vm.phonotekaState.collectAsState()
    val tvState by vm.tvState.collectAsState()
    val activeBrandDetail by vm.activeBrandDetailFlow.collectAsState()
    val activePersonDetail by vm.personDetailFlow.collectAsState()
    val downloadPicker by vm.downloadPickerFlow.collectAsState()
    val downloads by vm.downloadsFlow.collectAsState()
    val favorites by vm.favoritesFlow.collectAsState()
    val watchlist by vm.watchlistFlow.collectAsState()
    val watchHistory by vm.watchHistoryFlow.collectAsState()
    val activeDuneSession by vm.activeDuneSessionFlow.collectAsState()
    val isDiscoveringDune by vm.isDiscoveringDuneFlow.collectAsState()
    val appUpdateState by vm.appUpdateStateFlow.collectAsState()
    val actorsDbCount by vm.actorsCountFlow.collectAsState()

    val useTvInterface = settings.tvUiMode == TvUiMode.TV
    var showTargetPicker by remember { mutableStateOf(false) }

    val favoriteKeys = remember(favorites) { favorites.map { it.key }.toSet() }
    val watchlistIds = remember(watchlist) { watchlist.map { it.workId }.toSet() }
    val watchHistoryById = remember(watchHistory) { watchHistory.associateBy { it.workId } }
    val downloadsByWorkId = remember(downloads) { downloads.associateBy { it.watchWorkId } }
    val activeDownloadsCount = remember(downloads) {
        downloads.count { it.status == LocalDownloadStatus.DOWNLOADING || it.status == LocalDownloadStatus.QUEUED }
    }

    val playbackTargets = remember(settings.dunePlayers) { settings.buildPlaybackTargets("Этот компьютер") }
    val activePlaybackTarget = remember(settings.activePlaybackTargetId, settings.dunePlayers) {
        settings.resolvedActivePlaybackTarget("Этот компьютер")
    }
    val downloadFolderLabel = remember(settings.customDownloadDirectoryPath) {
        PlatformStorageBridge.resolvedDownloadDirectoryLabel(vm.getApplication(), settings)
    }

    fun launchOnWindowsPlayer(session: PlaybackSession, preferredPlayerId: String) {
        val item = session.items.getOrNull(session.initialIndex) ?: return
        scope.launch(Dispatchers.IO) {
            DesktopVideoPlayerLauncher.launchSessionManaged(
                session = session,
                preferredPlayerId = preferredPlayerId,
            ).onSuccess { handle ->
                vm.postMessage("Запущен ${handle.player.displayName}")
                if (!item.isLive) {
                    val initialPosMs = item.startPositionMs.coerceAtLeast(5_000L)
                    val fallbackDurMs = (item.durationSec.coerceAtLeast(0)) * 1000L
                    vm.savePlaybackProgress(item, initialPosMs, fallbackDurMs)

                    while (handle.isAlive()) {
                        delay(4_000L)
                        val prog = handle.queryProgress() ?: continue
                        if (prog.positionMs > 3_000L) {
                            vm.savePlaybackProgress(item, prog.positionMs, prog.durationMs)
                        }
                    }
                }
            }.onFailure { err ->
                vm.postMessage("Не удалось запустить плеер Windows: ${err.message}")
            }
        }
    }

    LaunchedEffect(Unit) {
        vm.playbackCommands.collect { cmd ->
            when (cmd) {
                is PlaybackLaunchCommand.BuiltInPlayer -> {
                    launchOnWindowsPlayer(cmd.session, settings.preferredExternalPlayerId)
                }
                is PlaybackLaunchCommand.ExternalPlayer -> {
                    launchOnWindowsPlayer(cmd.session, cmd.preferredDesktopPlayerId)
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        vm.snackbarMessages.collect { msg -> snackbarHostState.showSnackbar(msg) }
    }

    val pickFolderAction: () -> Unit = {
        val currentDir = File(downloadFolderLabel).takeIf { it.exists() }
        val picked = Windows11WindowIntegration.pickDirectory(
            parent = composeWindow,
            title = "Выберите папку для сохранения передач «Смотрим»",
            initialDir = currentDir,
        )
        if (picked != null) {
            vm.setCustomDownloadDirectoryPath(picked.absolutePath)
            vm.postMessage("Папка сохранения: ${picked.absolutePath}")
        }
    }

    CompositionLocalProvider(
        LocalIsDesktopApp provides true,
        LocalIsTvInterface provides useTvInterface,
    ) {
        Scaffold(
            containerColor = SmotrimBgDark,
            snackbarHost = { SnackbarHost(snackbarHostState) },
        ) { innerPadding ->
            Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                val tabSaveableHolder = rememberSaveableStateHolder()

                @Composable
                fun RenderDesktopContent(currentKey: String) {
                    val openSearch = {
                        if (useTvInterface) onSelectTvSection(TvLampaSection.SEARCH) else onSelectDesktopTab(DesktopTab.SEARCH)
                        onBumpSearchFocus()
                    }
                    val openChannel: (Int) -> Unit = { cid ->
                        vm.selectLiveChannel(cid)
                        if (useTvInterface) onSelectTvSection(TvLampaSection.LIVE_TV) else onSelectDesktopTab(DesktopTab.LIVE_TV)
                    }
                    val searchBackLabel = if (useTvInterface) previousTvSection?.titleRu else previousDesktopTab?.titleRu
                    Column(modifier = Modifier.fillMaxSize()) {
                        activeDuneSession?.let { duneSess ->
                            DuneMiniRemoteBar(
                                session = duneSess,
                                onSendKey = vm::sendDuneKey,
                                onSeekToSec = vm::seekDuneToSec,
                                onChangeVolume = vm::setDuneVolume,
                                onToggleMute = vm::toggleDuneMute,
                                onSendToStandby = vm::sendDuneToStandby,
                                onStop = vm::stopDuneSession,
                            )
                        }
                        Box(modifier = Modifier.weight(1f)) {
                            tabSaveableHolder.SaveableStateProvider("desktop_tab_$currentKey") {
                            when (currentKey) {
                                "HOME" -> HomeShowcaseScreen(
                                    state = homeState,
                                    watchHistory = watchHistory,
                                    favoriteKeys = favoriteKeys,
                                    imageLoader = vm.imageLoader,
                                    onRefresh = { vm.refreshHomeShelves(silentIfCached = false) },
                                    onOpenGlobalSearch = openSearch,
                                    onOpenChannel = { openChannel(it.channelId) },
                                    onOpenBrand = { vm.openBrandDetail(it.brandId, it) },
                                    onToggleFavoriteBrand = vm::toggleFavoriteBrand,
                                    onOpenCategoryInCatalog = { cat ->
                                        val goToCinema: (CinemaFormatTab) -> Unit = { cTab ->
                                            vm.selectCinemaTab(cTab)
                                            if (useTvInterface) onSelectTvSection(TvLampaSection.CINEMA) else onSelectDesktopTab(DesktopTab.CINEMA)
                                        }
                                        val goToPhonoteka: (PhonotekaFormatTab) -> Unit = { pTab ->
                                            vm.selectPhonotekaTab(pTab)
                                            if (useTvInterface) onSelectTvSection(TvLampaSection.PHONOTEKA) else onSelectDesktopTab(DesktopTab.PHONOTEKA)
                                        }
                                        when (cat) {
                                            SmotrimBrandCategory.FILMS -> goToCinema(CinemaFormatTab.MOVIES)
                                            SmotrimBrandCategory.SERIES -> goToCinema(CinemaFormatTab.SERIES)
                                            SmotrimBrandCategory.SPECTACLES -> goToCinema(CinemaFormatTab.SPECTACLES)
                                            SmotrimBrandCategory.CARTOONS -> goToCinema(CinemaFormatTab.CARTOONS)
                                            SmotrimBrandCategory.AUDIOBOOKS -> goToPhonoteka(PhonotekaFormatTab.COLLECTIONS)
                                            SmotrimBrandCategory.AUDIO_SPECTACLES -> goToPhonoteka(PhonotekaFormatTab.RADIO_PLAYS)
                                            SmotrimBrandCategory.PODCASTS -> goToPhonoteka(PhonotekaFormatTab.PODCASTS)
                                            SmotrimBrandCategory.RADIO_PROGRAMS -> goToPhonoteka(PhonotekaFormatTab.RADIO_CYCLES)
                                            else -> {
                                                vm.loadCatalogCategory(cat)
                                                if (useTvInterface) onSelectTvSection(TvLampaSection.CATALOG) else onSelectDesktopTab(DesktopTab.CATALOG)
                                            }
                                        }
                                    },
                                    onResumeHistory = vm::resumeFromWatchHistory,
                                )
                                "SEARCH" -> GlobalSearchScreen(
                                    state = searchState,
                                    hideRegionalContent = settings.hideRegionalContent,
                                    recentQueries = settings.recentSearchQueries,
                                    favoriteKeys = favoriteKeys,
                                    watchlistIds = watchlistIds,
                                    watchHistoryById = watchHistoryById,
                                    downloadsByWorkId = downloadsByWorkId,
                                    imageLoader = vm.imageLoader,
                                    focusSearchTrigger = searchFocusTrigger,
                                    returnBackLabel = searchBackLabel,
                                    onNavigateBack = if (searchBackLabel != null) onNavigateBackFromSearch else null,
                                    onQueryChange = { vm.updateSearchQuery(it) },
                                    onSubmitSearch = { vm.submitGlobalSearch(it) },
                                    onClearRecentQueries = vm::clearRecentSearches,
                                    onSelectSection = vm::selectSearchSection,
                                    onSelectChannelFilter = vm::selectSearchChannelFilter,
                                    onOpenBrand = { vm.openBrandDetail(it.brandId, it) },
                                    onToggleFavoriteBrand = vm::toggleFavoriteBrand,
                                    onPlayEpisode = { vm.playEpisodeCard(it) },
                                    onDownloadEpisode = { vm.requestDownloadEpisode(it) },
                                    onToggleWatchlistEpisode = vm::toggleWatchlistEpisode,
                                    onPlayPlot = { vm.playPlotCard(it) },
                                    onDownloadPlot = { plot ->
                                        plot.vodPublicId?.let { vm.requestDownloadVideo(it, plot.displayFullTitle, plot.imageUrl) }
                                    },
                                    onOpenPerson = { vm.openPersonDetail(it.personId, it) },
                                    onOpenChannel = { openChannel(it.channelId) },
                                )
                                "LIVE_TV", "RADIO" -> LiveTvAndArchiveScreen(
                                    state = tvState,
                                    hideRegionalContent = settings.hideRegionalContent,
                                    favoriteKeys = favoriteKeys,
                                    watchlistIds = watchlistIds,
                                    watchHistoryById = watchHistoryById,
                                    downloadsByWorkId = downloadsByWorkId,
                                    imageLoader = vm.imageLoader,
                                    onSelectGroup = vm::selectChannelGroup,
                                    onSelectChannel = { vm.selectLiveChannel(it) },
                                    onSelectSubMode = vm::selectChannelSubMode,
                                    onRefreshChannel = { vm.selectLiveChannel(tvState.selectedChannelId, forceReload = true) },
                                    onSelectDate = vm::selectEpgDate,
                                    onEpgFilterChange = vm::updateEpgFilterQuery,
                                    onPlayLive = { vm.playLiveChannel(forceExternal = it) },
                                    onPlayArchiveVod = { pid, title, sub, img, bid, restart ->
                                        vm.playVideoVod(pid, title, sub, img, bid, forceRestart = restart)
                                    },
                                    onPlayArchiveAudio = { pid, directUrl, title, sub, img, bid ->
                                        vm.playAudioVod(pid, directUrl, title, sub, img, bid)
                                    },
                                    onDownloadArchiveVod = { pid, title, img ->
                                        vm.requestDownloadVideo(pid, title, img)
                                    },
                                    onDownloadArchiveAudio = { pid, directUrl, bid, btitle, title, img ->
                                        vm.requestDownloadAudio(pid, directUrl, bid, btitle, title, img)
                                    },
                                    onPlayEpisodeCard = { vm.playEpisodeCard(it) },
                                    onDownloadEpisodeCard = { vm.requestDownloadEpisode(it) },
                                    onToggleWatchlistEpisode = vm::toggleWatchlistEpisode,
                                    onOpenBrand = { vm.openBrandDetail(it.brandId, it) },
                                    onSearchProgramOnPlatform = { queryTitle ->
                                        openSearch()
                                        vm.submitGlobalSearch(queryTitle)
                                    },
                                    onToggleFavoriteChannel = vm::toggleFavoriteChannel,
                                )
                                "CINEMA" -> CinemaHallScreen(
                                    state = cinemaState,
                                    favoriteKeys = favoriteKeys,
                                    imageLoader = vm.imageLoader,
                                    inlineSearchFocusTrigger = cinemaSearchFocusTrigger,
                                    onSelectTab = { vm.selectCinemaTab(it) },
                                    onOpenCuratedShelf = vm::openCinemaShelf,
                                    onCloseOpenedShelf = { vm.closeOpenedCinemaShelf() },
                                    onSelectFacetOption = vm::selectCinemaFacetOption,
                                    onSelectEraPreset = vm::selectCinemaEraPreset,
                                    onSelectRatingFilter = vm::selectCinemaRatingFilter,
                                    onSelectEpisodesFormatFilter = vm::selectCinemaEpisodesFormatFilter,
                                    onSelectStudioFilter = vm::selectCinemaStudioFilter,
                                    onSetFreeOnly = vm::setCinemaFreeOnly,
                                    onInlineQueryChange = vm::updateCinemaInlineQuery,
                                    onSearchAcrossPlatform = { q ->
                                        openSearch()
                                        vm.submitGlobalSearch(q)
                                    },
                                    onSelectSortMode = vm::selectCinemaSortMode,
                                    onCycleSortMode = vm::cycleCinemaSortMode,
                                    onSelectViewMode = vm::selectCinemaViewMode,
                                    onCycleViewMode = vm::cycleCinemaViewMode,
                                    onToggleFiltersPanel = vm::toggleCinemaFiltersPanel,
                                    onResetFilters = vm::resetCinemaFilters,
                                    onRefreshCollections = { vm.loadCinemaCuratedShelves(forceReload = true) },
                                    onLoadMore = vm::loadMoreCinemaBrands,
                                    onOpenBrand = { vm.openBrandDetail(it.brandId, it) },
                                    onToggleFavoriteBrand = vm::toggleFavoriteBrand,
                                )
                                "PHONOTEKA" -> PhonotekaScreen(
                                    state = phonotekaState,
                                    favoriteKeys = favoriteKeys,
                                    imageLoader = vm.imageLoader,
                                    inlineSearchFocusTrigger = phonotekaSearchFocusTrigger,
                                    onSelectTab = { vm.selectPhonotekaTab(it) },
                                    onOpenCuratedShelf = vm::openPhonotekaShelf,
                                    onCloseOpenedShelf = { vm.closeOpenedPhonotekaShelf() },
                                    onSelectFacetOption = vm::selectPhonotekaFacetOption,
                                    onSelectEraPreset = vm::selectPhonotekaEraPreset,
                                    onSelectStationFilter = vm::selectPhonotekaStationFilter,
                                    onSelectChaptersFilter = vm::selectPhonotekaChaptersFilter,
                                    onSelectNarratorFilter = vm::selectPhonotekaNarratorFilter,
                                    onSetFreeOnly = vm::setPhonotekaFreeOnly,
                                    onInlineQueryChange = vm::updatePhonotekaInlineQuery,
                                    onSearchAcrossPlatform = { q ->
                                        openSearch()
                                        vm.submitGlobalSearch(q)
                                    },
                                    onSelectSortMode = vm::selectPhonotekaSortMode,
                                    onCycleSortMode = vm::cyclePhonotekaSortMode,
                                    onCycleViewMode = vm::cyclePhonotekaViewMode,
                                    onToggleFiltersPanel = vm::togglePhonotekaFiltersPanel,
                                    onResetFilters = vm::resetPhonotekaFilters,
                                    onRefreshCollections = { vm.loadPhonotekaCuratedShelves(forceReload = true) },
                                    onLoadMore = vm::loadMorePhonotekaBrands,
                                    onOpenBrand = { vm.openBrandDetail(it.brandId, it) },
                                    onToggleFavoriteBrand = vm::toggleFavoriteBrand,
                                )
                                "CATALOG" -> CatalogRubricsScreen(
                                    state = catalogState,
                                    favoriteKeys = favoriteKeys,
                                    imageLoader = vm.imageLoader,
                                    onSelectCategory = vm::loadCatalogCategory,
                                    onLoadMore = vm::loadMoreCatalogBrands,
                                    onOpenBrand = { vm.openBrandDetail(it.brandId, it) },
                                    onToggleFavoriteBrand = vm::toggleFavoriteBrand,
                                )
                                "DOWNLOADS" -> LocalDownloadsScreen(
                                    downloads = downloads,
                                    downloadFolderLabel = downloadFolderLabel,
                                    imageLoader = vm.imageLoader,
                                    onPickDownloadFolder = pickFolderAction,
                                    onPlayDownload = { vm.playLocalDownload(it) },
                                    onPauseDownload = vm.downloadManager::pauseDownload,
                                    onResumeDownload = vm.downloadManager::resumeDownload,
                                    onDeleteDownload = { vm.downloadManager.deleteDownload(it, true) },
                                )
                                "FAVORITES", "WATCHLIST" -> MyShelfFavoritesScreen(
                                    initialTab = if (currentKey == "WATCHLIST") ShelfSubTab.WATCHLIST else ShelfSubTab.FAVORITES,
                                    favorites = favorites,
                                    watchlist = watchlist,
                                    imageLoader = vm.imageLoader,
                                    onOpenFavorite = { fav ->
                                        when (fav.kind) {
                                            FavoriteKind.BRAND -> vm.openBrandDetail(fav.entityId)
                                            FavoriteKind.CHANNEL -> openChannel(fav.entityId)
                                            FavoriteKind.PERSON -> vm.openPersonDetail(fav.entityId)
                                        }
                                    },
                                    onRemoveFavorite = { scope.launch { vm.userDb.toggleFavorite(it) } },
                                    onPlayWatchlist = { wl ->
                                        if (wl.publicId != null && wl.publicId > 0L) {
                                            if (wl.isAudio) vm.playAudioVod(wl.publicId, fallbackTitle = wl.title, posterUrl = wl.imageUrl)
                                            else vm.playVideoVod(wl.publicId, fallbackTitle = wl.title, posterUrl = wl.imageUrl, brandId = wl.brandId)
                                        } else if (wl.brandId != null) {
                                            vm.openBrandDetail(wl.brandId)
                                        }
                                    },
                                    onRemoveWatchlist = { scope.launch { vm.userDb.toggleWatchlist(it) } },
                                )
                                "HISTORY" -> WatchHistoryScreen(
                                    watchHistory = watchHistory,
                                    downloadsByWorkId = downloadsByWorkId,
                                    imageLoader = vm.imageLoader,
                                    onResume = { vm.resumeFromWatchHistory(it, forceRestart = false) },
                                    onPlayFromStart = { vm.resumeFromWatchHistory(it, forceRestart = true) },
                                    onOpenBrand = { bid, title, img ->
                                        vm.openBrandDetail(
                                            bid,
                                            com.rusmotrim.app.data.model.SmotrimBrandCard(brandId = bid, title = title, imageUrl = img),
                                        )
                                    },
                                    onDownloadItem = vm::requestDownloadFromHistory,
                                    onMarkCompleted = vm::markHistoryItemCompleted,
                                    onDeleteItem = { scope.launch { vm.userDb.deleteWatchHistoryItem(it) } },
                                    onDeletePeriodRange = vm::deleteHistoryRange,
                                    onDeleteOlderThanThreeMonths = vm::deleteHistoryOlderThan,
                                    onClearAllHistory = { scope.launch { vm.userDb.clearWatchHistory() } },
                                )
                                "SETTINGS" -> SmotrimSettingsScreen(
                                    settings = settings,
                                    downloadFolderLabel = downloadFolderLabel,
                                    isDiscoveringDune = isDiscoveringDune,
                                    appUpdateState = appUpdateState,
                                    actorsDbCount = actorsDbCount,
                                    onToggleHideRegional = vm::setHideRegionalContent,
                                    onSelectTvUiMode = vm::setTvUiMode,
                                    onSelectPlayerMode = vm::setPlayerMode,
                                    onSelectStreamQuality = vm::setPreferredStreamQuality,
                                    onSelectDownloadQuality = vm::setPreferredDownloadQuality,
                                    onToggleOrganizeDownloadsByBrand = vm::setOrganizeDownloadsByBrand,
                                    onPickDownloadFolder = pickFolderAction,
                                    onSetCustomDownloadPath = vm::setCustomDownloadDirectoryPath,
                                    onResetDownloadFolder = { vm.setCustomDownloadDirectoryPath("") },
                                    onDiscoverDune = vm::discoverDunePlayers,
                                    onAddManualDune = vm::addManualDunePlayer,
                                    onRemoveDune = vm::removeDunePlayer,
                                    onSelectUpdateSourceMode = vm::setAppUpdateSourceMode,
                                    onToggleAutoCheckUpdates = vm::setAutoCheckAppUpdates,
                                    onCheckAppUpdate = { vm.checkAppUpdate(silent = false) },
                                    onDownloadAndInstallAppUpdate = { vm.downloadAndInstallAppUpdate { kotlin.system.exitProcess(0) } },
                                    onInstallDownloadedAppUpdate = { vm.installDownloadedAppUpdate { kotlin.system.exitProcess(0) } },
                                    onSetRemoteColorBinding = vm::setCustomRemoteColorBinding,
                                    onResetAllRemoteColorBindings = vm::resetCustomRemoteColorBindings,
                                    onExportBackup = {
                                        val file = Windows11WindowIntegration.pickSaveFile(
                                            parent = composeWindow,
                                            title = "Сохранить резервную копию профиля RuSmotrim",
                                            defaultFileName = "rusmotrim-backup.json",
                                        )
                                        if (file != null) {
                                            runCatching {
                                                file.writeText(vm.userDb.exportFullBackupJson(settings), Charsets.UTF_8)
                                                vm.postMessage("Профиль сохранён: ${file.name}")
                                            }.onFailure { vm.postMessage("Ошибка сохранения файла") }
                                        }
                                    },
                                    onImportBackup = {
                                        val file = Windows11WindowIntegration.pickOpenFile(
                                            parent = composeWindow,
                                            title = "Выберите JSON-файл резервной копии RuSmotrim",
                                            extensions = setOf("json"),
                                        )
                                        if (file != null) {
                                            scope.launch {
                                                vm.userDb.importFullBackupJson(file.readText(Charsets.UTF_8)) { newSettings ->
                                                    vm.settingsRepo.update { newSettings }
                                                }.onSuccess {
                                                    vm.refreshChannelsList()
                                                    vm.refreshHomeShelves()
                                                    vm.postMessage("Профиль успешно импортирован")
                                                }.onFailure { vm.postMessage("Ошибка чтения JSON") }
                                            }
                                        }
                                    },
                                )
                            }
                            }
                        }
                    }
                }

                val saveableStateHolder = rememberSaveableStateHolder()
                when {
                    activePersonDetail != null -> {
                        val pd = activePersonDetail!!
                        PersonDetailOverlayScreen(
                            state = pd,
                            favoriteKeys = favoriteKeys,
                            imageLoader = vm.imageLoader,
                            onBack = { vm.closePersonDetail() },
                            onToggleFavorite = vm::toggleFavoritePerson,
                            onOpenBrand = { card ->
                                vm.closePersonDetail()
                                vm.openBrandDetail(card.brandId, card)
                            },
                        )
                    }
                    activeBrandDetail != null -> {
                        val bd = activeBrandDetail!!
                        saveableStateHolder.SaveableStateProvider("brand_detail_${bd.brandId}") {
                            BrandDetailOverlayScreen(
                                state = bd,
                                favoriteKeys = favoriteKeys,
                                watchlistIds = watchlistIds,
                                watchHistoryById = watchHistoryById,
                                downloadsByWorkId = downloadsByWorkId,
                                imageLoader = vm.imageLoader,
                                onBack = { vm.popBrandDetail() },
                                onToggleFavorite = vm::toggleFavoriteBrand,
                                onSelectSeason = vm::selectBrandSeason,
                                onEpisodeSearchChange = vm::updateBrandEpisodeSearch,
                                onToggleEpisodeSortOrder = vm::toggleBrandEpisodeSortOrder,
                                onDownloadAllAudioChapters = vm::downloadAllBrandAudioChapters,
                                onLoadMoreEpisodes = vm::loadMoreBrandEpisodes,
                                onPlayEpisode = { vm.playBrandEpisodeInContext(it) },
                                onDownloadEpisode = { vm.requestDownloadEpisode(it) },
                                onToggleWatchlistEpisode = vm::toggleWatchlistEpisode,
                                onOpenPerson = { vm.openPersonDetail(it.personId, it) },
                                onOpenSimilarBrand = { vm.openBrandDetail(it.brandId, it) },
                                onSearchOnPlatform = { q ->
                                    vm.closeAllOverlays()
                                    if (useTvInterface) onSelectTvSection(TvLampaSection.SEARCH) else onSelectDesktopTab(DesktopTab.SEARCH)
                                    vm.submitGlobalSearch(q)
                                },
                            )
                        }
                    }
                    else -> {
                        saveableStateHolder.SaveableStateProvider("desktop_main_root") {
                            if (useTvInterface) {
                                Column(modifier = Modifier.fillMaxSize()) {
                                    TvLampaTopBar(
                                        currentSection = tvSection,
                                        activePlaybackTarget = activePlaybackTarget,
                                        activeDownloadsCount = activeDownloadsCount,
                                        alwaysOpenSidebar = true,
                                        hasAppUpdate = appUpdateState.hasUpdate,
                                        latestUpdateTag = appUpdateState.latestTag,
                                        onToggleSidebar = {},
                                        onOpenSearch = {
                                            onSelectTvSection(TvLampaSection.SEARCH)
                                            onBumpSearchFocus()
                                        },
                                        onOpenPlaybackTargets = { showTargetPicker = true },
                                        onOpenSettings = { onSelectTvSection(TvLampaSection.SETTINGS) },
                                        onExitLampaOnDesktop = { vm.setTvUiMode(TvUiMode.PHONE) },
                                    )
                                    Row(modifier = Modifier.fillMaxSize()) {
                                        TvLampaSidebar(
                                            currentSection = tvSection,
                                            isOpen = true,
                                            alwaysOpen = true,
                                            hasAppUpdate = appUpdateState.hasUpdate,
                                            onSelectSection = { sec ->
                                                onSelectTvSection(sec)
                                                if (sec == TvLampaSection.RADIO) {
                                                    vm.selectChannelGroup(SmotrimChannelGroup.RADIO)
                                                    vm.selectLiveChannel(200)
                                                } else if (sec == TvLampaSection.LIVE_TV && tvState.channelGroup == SmotrimChannelGroup.RADIO) {
                                                    vm.selectChannelGroup(SmotrimChannelGroup.ALL)
                                                }
                                            },
                                        )
                                        Box(modifier = Modifier.weight(1f)) {
                                            RenderDesktopContent(tvSection.name)
                                        }
                                    }
                                }
                            } else {
                                Row(modifier = Modifier.fillMaxSize()) {
                                    NavigationRail(
                                        containerColor = SmotrimSurfaceDark,
                                        modifier = Modifier.fillMaxHeight(),
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .verticalScroll(rememberScrollState()),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                        ) {
                                            DesktopTab.entries.forEach { tab ->
                                                NavigationRailItem(
                                                    selected = desktopTab == tab,
                                                    onClick = { onSelectDesktopTab(tab) },
                                                    icon = {
                                                        if (tab == DesktopTab.DOWNLOADS && activeDownloadsCount > 0) {
                                                            BadgedBox(badge = { Badge { Text("$activeDownloadsCount") } }) {
                                                                Icon(tab.icon, contentDescription = tab.titleRu)
                                                            }
                                                        } else {
                                                            Icon(tab.icon, contentDescription = tab.titleRu)
                                                        }
                                                    },
                                                    label = { Text(tab.titleRu, fontSize = 10.5.sp) },
                                                )
                                            }
                                        }
                                        Box(modifier = Modifier.padding(bottom = 6.dp, top = 4.dp)) {
                                            PlaybackTargetBadgeButton(
                                                target = activePlaybackTarget,
                                                onClick = { showTargetPicker = true },
                                            )
                                        }
                                        NavigationRailItem(
                                            selected = false,
                                            onClick = { vm.setTvUiMode(TvUiMode.TV) },
                                            icon = { Icon(Icons.Filled.Tv, contentDescription = "Lampa ТВ") },
                                            label = { Text("Lampa ТВ", fontSize = 10.5.sp) },
                                        )
                                    }

                                    Box(modifier = Modifier.weight(1f)) {
                                        RenderDesktopContent(desktopTab.name)
                                    }
                                }
                            }
                        }
                    }
                }

                downloadPicker?.let { dlg ->
                    DownloadQualityPickerDialog(
                        state = dlg,
                        downloadFolderLabel = downloadFolderLabel,
                        onSelectLink = vm::confirmDownloadQuality,
                        onDismiss = vm::dismissDownloadPicker,
                    )
                }

                if (showTargetPicker) {
                    PlaybackTargetPickerDialog(
                        targets = playbackTargets,
                        activeTargetId = activePlaybackTarget.id,
                        onSelect = vm::setActivePlaybackTarget,
                        onDiscoverDune = vm::discoverDunePlayers,
                        isDiscovering = isDiscoveringDune,
                        onDismiss = { showTargetPicker = false },
                    )
                }
            }
        }
    }
}
