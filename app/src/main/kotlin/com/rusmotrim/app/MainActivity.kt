package com.rusmotrim.app

import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.rusmotrim.app.data.download.PlatformStorageBridge
import com.rusmotrim.app.data.model.FavoriteKind
import com.rusmotrim.app.data.model.LocalDownloadStatus
import com.rusmotrim.app.data.model.PlayableMediaItem
import com.rusmotrim.app.data.model.PlaybackSession
import com.rusmotrim.app.data.model.PlayerPreferenceMode
import com.rusmotrim.app.data.model.RemoteColorKey
import com.rusmotrim.app.data.model.SmotrimBrandCategory
import com.rusmotrim.app.data.model.SmotrimChannelGroup
import com.rusmotrim.app.data.model.CinemaFormatTab
import com.rusmotrim.app.data.model.PhonotekaFormatTab
import com.rusmotrim.app.data.model.TvUiMode
import com.rusmotrim.app.ui.PlaybackLaunchCommand
import com.rusmotrim.app.ui.SmotrimViewModel
import com.rusmotrim.app.ui.components.DownloadQualityPickerDialog
import com.rusmotrim.app.ui.components.DuneMiniRemoteBar
import com.rusmotrim.app.ui.components.PlaybackTargetBadgeButton
import com.rusmotrim.app.ui.components.PlaybackTargetPickerDialog
import com.rusmotrim.app.ui.player.ActiveExternalPlaybackMeta
import com.rusmotrim.app.ui.player.ExternalPlayerBridge
import com.rusmotrim.app.ui.player.VideoPlaybackBridge
import com.rusmotrim.app.ui.player.VideoPlayerActivity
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
import com.rusmotrim.app.ui.theme.LocalIsTvInterface
import com.rusmotrim.app.ui.theme.RuSmotrimTheme
import com.rusmotrim.app.ui.theme.SmotrimBgDark
import com.rusmotrim.app.ui.theme.SmotrimCyan
import com.rusmotrim.app.ui.theme.SmotrimSurfaceDark
import com.rusmotrim.app.ui.theme.tvFocusHighlight
import com.rusmotrim.app.ui.tv.RemoteKeyCaptureBus
import com.rusmotrim.app.ui.tv.TvLampaSection
import com.rusmotrim.app.ui.tv.TvLampaSidebar
import com.rusmotrim.app.ui.tv.TvLampaTopBar
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.launch

private enum class MobileTab(val titleRu: String, val icon: ImageVector) {
    HOME("Главная", Icons.Filled.Home),
    LIVE_TV("Эфир", Icons.Filled.LiveTv),
    CINEMA("Кинозал", Icons.Filled.Movie),
    PHONOTEKA("Фонотека", Icons.Filled.Headphones),
    CATALOG("Проекты", Icons.Filled.VideoLibrary),
}

class MainActivity : ComponentActivity() {
    private val longBackExitRequests = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    private val remoteColorKeys = MutableSharedFlow<RemoteColorKey>(extraBufferCapacity = 4)
    private var backLongPressTriggered = false

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (RemoteKeyCaptureBus.interceptIfListening(
                keyCode = event.keyCode,
                scanCode = event.scanCode,
                action = event.action,
                repeatCount = event.repeatCount,
                keyLabel = KeyEvent.keyCodeToString(event.keyCode),
            )
        ) {
            return true
        }

        val customBindings = (application as? RuSmotrimApp)
            ?.container
            ?.settingsRepository
            ?.getSnapshot()
            ?.remoteColorBindings
            ?: com.rusmotrim.app.data.model.CustomRemoteColorBindings()

        val colorKey = RemoteKeyCaptureBus.resolveColorKey(
            keyCode = event.keyCode,
            scanCode = event.scanCode,
            customBindings = customBindings,
        )
        if (colorKey != null) {
            if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
                remoteColorKeys.tryEmit(colorKey)
            }
            return true
        }
        if (event.keyCode == KeyEvent.KEYCODE_BACK) {
            when (event.action) {
                KeyEvent.ACTION_DOWN -> {
                    if (event.repeatCount == 0) {
                        backLongPressTriggered = false
                    } else if (event.repeatCount >= 4 && !backLongPressTriggered) {
                        backLongPressTriggered = true
                        longBackExitRequests.tryEmit(Unit)
                        return true
                    }
                    if (backLongPressTriggered) return true
                }
                KeyEvent.ACTION_UP -> {
                    if (backLongPressTriggered) {
                        backLongPressTriggered = false
                        return true
                    }
                }
            }
        }
        return super.dispatchKeyEvent(event)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            RuSmotrimTheme {
                RuSmotrimAdaptiveRoot(
                    longBackExitRequests = longBackExitRequests,
                    remoteColorKeys = remoteColorKeys,
                )
            }
        }
    }
}

@Composable
private fun RuSmotrimAdaptiveRoot(
    longBackExitRequests: SharedFlow<Unit>? = null,
    remoteColorKeys: SharedFlow<RemoteColorKey>? = null,
    vm: SmotrimViewModel = viewModel(),
) {
    val context = LocalContext.current
    val config = LocalConfiguration.current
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

    val isSystemTv = remember(config) {
        val uiType = config.uiMode and Configuration.UI_MODE_TYPE_MASK
        uiType == Configuration.UI_MODE_TYPE_TELEVISION ||
            context.packageManager.hasSystemFeature(PackageManager.FEATURE_LEANBACK)
    }
    val useTvInterface = when (settings.tvUiMode) {
        TvUiMode.TV -> true
        TvUiMode.PHONE -> false
        TvUiMode.AUTO -> isSystemTv
    }

    var mobileTab by rememberSaveable { mutableStateOf(MobileTab.HOME) }
    var mobileOverlaySection by rememberSaveable { mutableStateOf<String?>(null) } // "SEARCH", "HISTORY", "FAVORITES", "SETTINGS"
    var tvSection by rememberSaveable { mutableStateOf(TvLampaSection.HOME) }
    var previousTvSectionForSearch by rememberSaveable { mutableStateOf<TvLampaSection?>(null) }
    var tvSidebarOpen by rememberSaveable { mutableStateOf(false) }
    var showTargetPicker by remember { mutableStateOf(false) }
    var showTvExitDialog by remember { mutableStateOf(false) }
    var searchFocusTrigger by remember { mutableIntStateOf(0) }
    var cinemaSearchFocusTrigger by remember { mutableIntStateOf(0) }
    var phonotekaSearchFocusTrigger by remember { mutableIntStateOf(0) }

    LaunchedEffect(longBackExitRequests) {
        longBackExitRequests?.collect {
            showTvExitDialog = true
        }
    }

    val favoriteKeys = remember(favorites) { favorites.map { it.key }.toSet() }
    val watchlistIds = remember(watchlist) { watchlist.map { it.workId }.toSet() }
    val watchHistoryById = remember(watchHistory) { watchHistory.associateBy { it.workId } }
    val downloadsByWorkId = remember(downloads) { downloads.associateBy { it.watchWorkId } }
    val activeDownloadsCount = remember(downloads) {
        downloads.count { it.status == LocalDownloadStatus.DOWNLOADING || it.status == LocalDownloadStatus.QUEUED }
    }

    val playbackTargets = remember(settings.dunePlayers) { settings.buildPlaybackTargets("Это устройство") }
    val activePlaybackTarget = remember(settings.activePlaybackTargetId, settings.dunePlayers) {
        settings.resolvedActivePlaybackTarget("Это устройство")
    }
    val downloadFolderLabel = remember(settings.customDownloadDirectoryPath, settings.customDownloadTreeUri) {
        PlatformStorageBridge.resolvedDownloadDirectoryLabel(context, settings)
    }

    // External video player launcher (ViMu / MX / VLC) with automatic progress return on Back
    var pendingExternalMeta by remember { mutableStateOf<ActiveExternalPlaybackMeta?>(null) }
    val externalPlayerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { res ->
        val meta = pendingExternalMeta
        pendingExternalMeta = null
        if (meta != null) {
            ExternalPlayerBridge.extractReturnedPositionAndDurationMs(res.data)?.let { (posMs, durMs) ->
                vm.savePlaybackProgress(meta.item, posMs, durMs)
            }
        }
    }

    fun launchExternalItem(item: PlayableMediaItem, forceVimu: Boolean) {
        runCatching {
            val intent = ExternalPlayerBridge.buildExternalPlayerIntent(context, item, forceVimu = forceVimu)
            pendingExternalMeta = ActiveExternalPlaybackMeta(item)
            externalPlayerLauncher.launch(intent)
        }.onFailure {
            vm.postMessage("Внешний видеоплеер не найден, открываю встроенный плеер")
            val session = PlaybackSession(listOf(item), 0)
            VideoPlaybackBridge.session = session
            VideoPlaybackBridge.onSaveProgress = { itItem, pos, dur -> vm.savePlaybackProgress(itItem, pos, dur) }
            VideoPlaybackBridge.onOpenInExternalPlayer = null
            context.startActivity(Intent(context, VideoPlayerActivity::class.java))
        }
    }

    fun launchBuiltInSession(session: PlaybackSession) {
        // In AUTO mode on Android TV, if ViMu Media Player is installed, use ViMu seamlessly for VOD/Live video
        val first = session.items.getOrNull(session.initialIndex)
        if (settings.playerMode == PlayerPreferenceMode.AUTO &&
            useTvInterface &&
            first != null &&
            !first.isAudio &&
            ExternalPlayerBridge.findInstalledVimuPackage(context) != null
        ) {
            launchExternalItem(first, forceVimu = true)
            return
        }
        VideoPlaybackBridge.session = session
        VideoPlaybackBridge.onSaveProgress = { item, pos, dur -> vm.savePlaybackProgress(item, pos, dur) }
        VideoPlaybackBridge.onOpenInExternalPlayer = { item -> launchExternalItem(item, forceVimu = false) }
        context.startActivity(Intent(context, VideoPlayerActivity::class.java))
    }

    LaunchedEffect(Unit) {
        vm.playbackCommands.collect { cmd ->
            when (cmd) {
                is PlaybackLaunchCommand.BuiltInPlayer -> launchBuiltInSession(cmd.session)
                is PlaybackLaunchCommand.ExternalPlayer -> {
                    val item = cmd.session.items.getOrNull(cmd.session.initialIndex) ?: return@collect
                    launchExternalItem(item, forceVimu = cmd.forceVimu)
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        vm.snackbarMessages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    // SAF Folder Picker for saving TV programs to phone / SD card / USB flash drive on Android TV
    val safFolderLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree(),
    ) { uri ->
        if (uri != null) {
            runCatching {
                val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                context.contentResolver.takePersistableUriPermission(uri, flags)
            }
            vm.setCustomDownloadTreeUri(uri.toString())
            vm.postMessage("Папка сохранения на носителе обновлена")
        }
    }

    // JSON Backup Export & Import launchers
    val exportBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) {
            runCatching {
                val jsonBytes = vm.userDb.exportFullBackupJson(settings).toByteArray(Charsets.UTF_8)
                context.contentResolver.openOutputStream(uri)?.use { it.write(jsonBytes) }
                vm.postMessage("Резервная копия профиля сохранена")
            }.onFailure { vm.postMessage("Ошибка сохранения резервной копии") }
        }
    }
    val importBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val text = runCatching {
                    context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.readText()
                }.getOrNull()
                if (!text.isNullOrBlank()) {
                    vm.userDb.importFullBackupJson(text) { newSettings ->
                        vm.settingsRepo.update { newSettings }
                    }.onSuccess {
                        vm.refreshChannelsList()
                        vm.refreshHomeShelves()
                        vm.postMessage("Профиль успешно импортирован")
                    }.onFailure {
                        vm.postMessage("Некорректный JSON-файл профиля")
                    }
                }
            }
        }
    }

    // Color remote keys on Android TV / Dune Remote R3 (context-aware in «Кинозал» & «Фонотека» like RuCinema!)
    LaunchedEffect(remoteColorKeys) {
        remoteColorKeys?.collect { key ->
            val inCinemaScreen = activePersonDetail == null &&
                activeBrandDetail == null &&
                ((useTvInterface && tvSection == TvLampaSection.CINEMA) ||
                    (!useTvInterface && mobileOverlaySection == null && mobileTab == MobileTab.CINEMA))
            val inPhonotekaScreen = activePersonDetail == null &&
                activeBrandDetail == null &&
                ((useTvInterface && tvSection == TvLampaSection.PHONOTEKA) ||
                    (!useTvInterface && mobileOverlaySection == null && mobileTab == MobileTab.PHONOTEKA))

            if (inCinemaScreen && !tvSidebarOpen) {
                when (key) {
                    RemoteColorKey.RED -> vm.cycleCinemaViewMode()
                    RemoteColorKey.GREEN -> vm.toggleCinemaFiltersPanel()
                    RemoteColorKey.YELLOW -> vm.cycleCinemaSortMode()
                    RemoteColorKey.BLUE -> cinemaSearchFocusTrigger++
                }
            } else if (inPhonotekaScreen && !tvSidebarOpen) {
                when (key) {
                    RemoteColorKey.RED -> vm.cyclePhonotekaViewMode()
                    RemoteColorKey.GREEN -> vm.togglePhonotekaFiltersPanel()
                    RemoteColorKey.YELLOW -> vm.cyclePhonotekaSortMode()
                    RemoteColorKey.BLUE -> phonotekaSearchFocusTrigger++
                }
            } else {
                when (key) {
                    RemoteColorKey.BLUE -> {
                        vm.closeAllOverlays()
                        if (useTvInterface) {
                            tvSidebarOpen = false
                            if (tvSection != TvLampaSection.SEARCH) previousTvSectionForSearch = tvSection
                            tvSection = TvLampaSection.SEARCH
                        } else {
                            mobileOverlaySection = "SEARCH"
                        }
                        searchFocusTrigger++
                    }
                    RemoteColorKey.GREEN -> {
                        vm.closeAllOverlays()
                        if (useTvInterface) {
                            tvSidebarOpen = false
                            tvSection = TvLampaSection.CINEMA
                        } else {
                            mobileOverlaySection = null
                            mobileTab = MobileTab.CINEMA
                        }
                    }
                    RemoteColorKey.YELLOW -> {
                        vm.closeAllOverlays()
                        if (useTvInterface) {
                            tvSidebarOpen = false
                            tvSection = TvLampaSection.DOWNLOADS
                        } else {
                            mobileOverlaySection = "DOWNLOADS"
                        }
                    }
                    RemoteColorKey.RED -> {
                        if (useTvInterface) tvSidebarOpen = !tvSidebarOpen
                    }
                }
            }
        }
    }

    CompositionLocalProvider(LocalIsTvInterface provides useTvInterface) {
        Scaffold(
            containerColor = SmotrimBgDark,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useTvInterface) {
                    BoxWithConstraints {
                        if (maxWidth < 600.dp && activeBrandDetail == null && activePersonDetail == null) {
                            val density = LocalDensity.current
                            val fixedLabelSp = with(density) { 10.5.dp.toSp() }
                            NavigationBar(
                                containerColor = SmotrimSurfaceDark,
                                modifier = Modifier.navigationBarsPadding(),
                            ) {
                                MobileTab.entries.forEach { tab ->
                                    NavigationBarItem(
                                        selected = mobileOverlaySection == null && mobileTab == tab,
                                        onClick = {
                                            mobileOverlaySection = null
                                            mobileTab = tab
                                        },
                                        icon = {
                                            Icon(tab.icon, contentDescription = tab.titleRu)
                                        },
                                        label = {
                                            Text(
                                                text = tab.titleRu,
                                                fontSize = fixedLabelSp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            },
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                val tabSaveableHolder = rememberSaveableStateHolder()

                @Composable
                fun RenderMainBody(
                    openGlobalSearch: () -> Unit,
                    openLiveChannelId: (Int) -> Unit,
                    openCatalog: () -> Unit,
                    openCinemaTab: (CinemaFormatTab) -> Unit,
                    openPhonotekaTab: (PhonotekaFormatTab) -> Unit,
                    searchBackLabel: String?,
                    onNavigateBackFromSearch: (() -> Unit)?,
                    currentKey: String,
                ) {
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
                            tabSaveableHolder.SaveableStateProvider("android_tab_$currentKey") {
                            when (currentKey) {
                                "HOME" -> HomeShowcaseScreen(
                                    state = homeState,
                                    watchHistory = watchHistory,
                                    favoriteKeys = favoriteKeys,
                                    imageLoader = vm.imageLoader,
                                    onRefresh = { vm.refreshHomeShelves(silentIfCached = false) },
                                    onOpenGlobalSearch = openGlobalSearch,
                                    onOpenChannel = { openLiveChannelId(it.channelId) },
                                    onOpenBrand = { vm.openBrandDetail(it.brandId, it) },
                                    onToggleFavoriteBrand = vm::toggleFavoriteBrand,
                                    onOpenCategoryInCatalog = { cat ->
                                        when (cat) {
                                            SmotrimBrandCategory.FILMS -> openCinemaTab(CinemaFormatTab.MOVIES)
                                            SmotrimBrandCategory.SERIES -> openCinemaTab(CinemaFormatTab.SERIES)
                                            SmotrimBrandCategory.SPECTACLES -> openCinemaTab(CinemaFormatTab.SPECTACLES)
                                            SmotrimBrandCategory.CARTOONS -> openCinemaTab(CinemaFormatTab.CARTOONS)
                                            SmotrimBrandCategory.AUDIOBOOKS -> openPhonotekaTab(PhonotekaFormatTab.COLLECTIONS)
                                            SmotrimBrandCategory.AUDIO_SPECTACLES -> openPhonotekaTab(PhonotekaFormatTab.RADIO_PLAYS)
                                            SmotrimBrandCategory.PODCASTS -> openPhonotekaTab(PhonotekaFormatTab.PODCASTS)
                                            SmotrimBrandCategory.RADIO_PROGRAMS -> openPhonotekaTab(PhonotekaFormatTab.RADIO_CYCLES)
                                            else -> {
                                                vm.loadCatalogCategory(cat)
                                                openCatalog()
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
                                    onNavigateBack = onNavigateBackFromSearch,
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
                                    onOpenChannel = { openLiveChannelId(it.channelId) },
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
                                        openGlobalSearch()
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
                                        openGlobalSearch()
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
                                        openGlobalSearch()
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
                                    onPickDownloadFolder = { runCatching { safFolderLauncher.launch(null) } },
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
                                            FavoriteKind.CHANNEL -> openLiveChannelId(fav.entityId)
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
                                    onPickDownloadFolder = { runCatching { safFolderLauncher.launch(null) } },
                                    onSetCustomDownloadPath = vm::setCustomDownloadDirectoryPath,
                                    onResetDownloadFolder = { vm.setCustomDownloadDirectoryPath("") },
                                    onDiscoverDune = vm::discoverDunePlayers,
                                    onAddManualDune = vm::addManualDunePlayer,
                                    onRemoveDune = vm::removeDunePlayer,
                                    onSelectUpdateSourceMode = vm::setAppUpdateSourceMode,
                                    onToggleAutoCheckUpdates = vm::setAutoCheckAppUpdates,
                                    onCheckAppUpdate = { vm.checkAppUpdate(silent = false) },
                                    onDownloadAndInstallAppUpdate = { vm.downloadAndInstallAppUpdate() },
                                    onInstallDownloadedAppUpdate = { vm.installDownloadedAppUpdate() },
                                    onSetRemoteColorBinding = vm::setCustomRemoteColorBinding,
                                    onResetAllRemoteColorBindings = vm::resetCustomRemoteColorBindings,
                                    onExportBackup = { runCatching { exportBackupLauncher.launch("rusmotrim-backup.json") } },
                                    onImportBackup = { runCatching { importBackupLauncher.launch(arrayOf("application/json", "*/*")) } },
                                )
                            }
                            }
                        }
                    }
                }

                // Exclusive full-screen focus tree isolation via SaveableStateHolder:
                // Only ONE screen layer is composed at a time (while preserving all LazyList/LazyGrid scroll offsets!),
                // so D-Pad focus on Android TV / Dune HD NEVER stays trapped behind BrandDetail or PersonDetail!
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
                                    if (useTvInterface) {
                                        if (tvSection != TvLampaSection.SEARCH) previousTvSectionForSearch = tvSection
                                        tvSection = TvLampaSection.SEARCH
                                    } else {
                                        mobileOverlaySection = "SEARCH"
                                    }
                                    vm.submitGlobalSearch(q)
                                },
                            )
                        }
                    }
                    else -> {
                        saveableStateHolder.SaveableStateProvider("main_root_screen") {
                            if (useTvInterface) {
                                // Exact RuCinema Lampa UX:
                                // - Normal short BACK never exits immediately: it closes overlays/dialogs, closes the sidebar (or opens exit dialog from HOME+sidebar), or opens the left sidebar!
                                // - Long-press BACK (repeatCount >= 4) opens the "Выйти из RuSmotrim? [Выйти] / [Нет]" dialog from anywhere!
                                BackHandler(
                                    enabled = downloadPicker == null &&
                                        !showTargetPicker &&
                                        !showTvExitDialog,
                                ) {
                                    when {
                                        tvSidebarOpen -> {
                                            if (tvSection == TvLampaSection.HOME) {
                                                tvSidebarOpen = false
                                                showTvExitDialog = true
                                            } else {
                                                tvSidebarOpen = false
                                            }
                                        }
                                        tvSection == TvLampaSection.SEARCH -> {
                                            tvSection = previousTvSectionForSearch ?: TvLampaSection.HOME
                                            previousTvSectionForSearch = null
                                        }
                                        else -> {
                                            tvSidebarOpen = true
                                        }
                                    }
                                }
                    Column(modifier = Modifier.fillMaxSize()) {
                        TvLampaTopBar(
                            currentSection = tvSection,
                            activePlaybackTarget = activePlaybackTarget,
                            activeDownloadsCount = activeDownloadsCount,
                            alwaysOpenSidebar = false,
                            hasAppUpdate = appUpdateState.hasUpdate,
                            latestUpdateTag = appUpdateState.latestTag,
                            onToggleSidebar = { tvSidebarOpen = !tvSidebarOpen },
                            onOpenSearch = {
                                if (tvSection != TvLampaSection.SEARCH) previousTvSectionForSearch = tvSection
                                tvSection = TvLampaSection.SEARCH
                                searchFocusTrigger++
                            },
                            onOpenPlaybackTargets = { showTargetPicker = true },
                            onOpenSettings = { tvSection = TvLampaSection.SETTINGS },
                        )
                        Row(modifier = Modifier.fillMaxSize()) {
                            TvLampaSidebar(
                                currentSection = tvSection,
                                isOpen = tvSidebarOpen,
                                alwaysOpen = false,
                                hasAppUpdate = appUpdateState.hasUpdate,
                                onCloseSidebar = { tvSidebarOpen = false },
                                onSelectSection = { sec ->
                                    if (sec == TvLampaSection.SEARCH && tvSection != TvLampaSection.SEARCH) {
                                        previousTvSectionForSearch = tvSection
                                    } else if (sec != TvLampaSection.SEARCH) {
                                        previousTvSectionForSearch = null
                                    }
                                    tvSection = sec
                                    tvSidebarOpen = false
                                    if (sec == TvLampaSection.RADIO) {
                                        vm.selectChannelGroup(SmotrimChannelGroup.RADIO)
                                        vm.selectLiveChannel(200)
                                    } else if (sec == TvLampaSection.LIVE_TV && tvState.channelGroup == SmotrimChannelGroup.RADIO) {
                                        vm.selectChannelGroup(SmotrimChannelGroup.ALL)
                                    }
                                },
                            )
                            Box(modifier = Modifier.weight(1f)) {
                                RenderMainBody(
                                    openGlobalSearch = {
                                        if (tvSection != TvLampaSection.SEARCH) previousTvSectionForSearch = tvSection
                                        tvSection = TvLampaSection.SEARCH
                                        searchFocusTrigger++
                                    },
                                    openLiveChannelId = { cid ->
                                        previousTvSectionForSearch = null
                                        vm.selectLiveChannel(cid)
                                        tvSection = TvLampaSection.LIVE_TV
                                    },
                                    openCatalog = {
                                        previousTvSectionForSearch = null
                                        tvSection = TvLampaSection.CATALOG
                                    },
                                    openCinemaTab = { cTab ->
                                        previousTvSectionForSearch = null
                                        vm.selectCinemaTab(cTab)
                                        tvSection = TvLampaSection.CINEMA
                                    },
                                    openPhonotekaTab = { pTab ->
                                        previousTvSectionForSearch = null
                                        vm.selectPhonotekaTab(pTab)
                                        tvSection = TvLampaSection.PHONOTEKA
                                    },
                                    searchBackLabel = previousTvSectionForSearch?.titleRu,
                                    onNavigateBackFromSearch = if (previousTvSectionForSearch != null) {
                                        {
                                            tvSection = previousTvSectionForSearch ?: TvLampaSection.HOME
                                            previousTvSectionForSearch = null
                                        }
                                    } else {
                                        null
                                    },
                                    currentKey = tvSection.name,
                                )
                            }
                        }
                    }
                } else {
                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                        val isTabletWide = maxWidth >= 600.dp
                        BackHandler(enabled = mobileOverlaySection != null) { mobileOverlaySection = null }

                        Row(modifier = Modifier.fillMaxSize()) {
                            if (isTabletWide) {
                                NavigationRail(containerColor = SmotrimSurfaceDark) {
                                    MobileTab.entries.forEach { tab ->
                                        NavigationRailItem(
                                            selected = mobileOverlaySection == null && mobileTab == tab,
                                            onClick = {
                                                mobileOverlaySection = null
                                                mobileTab = tab
                                            },
                                            icon = { Icon(tab.icon, contentDescription = tab.titleRu) },
                                            label = { Text(tab.titleRu, fontSize = 11.sp) },
                                        )
                                    }
                                    NavigationRailItem(
                                        selected = mobileOverlaySection == "SEARCH",
                                        onClick = {
                                            mobileOverlaySection = "SEARCH"
                                            searchFocusTrigger++
                                        },
                                        icon = { Icon(Icons.Filled.Search, contentDescription = "Поиск") },
                                        label = { Text("Поиск", fontSize = 11.sp) },
                                    )
                                    NavigationRailItem(
                                        selected = mobileOverlaySection == "HISTORY",
                                        onClick = { mobileOverlaySection = "HISTORY" },
                                        icon = { Icon(Icons.Filled.History, contentDescription = "История") },
                                        label = { Text("История", fontSize = 11.sp) },
                                    )
                                    NavigationRailItem(
                                        selected = mobileOverlaySection == "FAVORITES",
                                        onClick = { mobileOverlaySection = "FAVORITES" },
                                        icon = { Icon(Icons.Filled.Star, contentDescription = "Избранное") },
                                        label = { Text("Избранное", fontSize = 11.sp) },
                                    )
                                    NavigationRailItem(
                                        selected = mobileOverlaySection == "DOWNLOADS",
                                        onClick = { mobileOverlaySection = "DOWNLOADS" },
                                        icon = {
                                            if (activeDownloadsCount > 0) {
                                                BadgedBox(badge = { Badge { Text("$activeDownloadsCount") } }) {
                                                    Icon(Icons.Filled.Download, contentDescription = "Загрузки")
                                                }
                                            } else {
                                                Icon(Icons.Filled.Download, contentDescription = "Загрузки")
                                            }
                                        },
                                        label = { Text("Загрузки", fontSize = 11.sp) },
                                    )
                                    NavigationRailItem(
                                        selected = mobileOverlaySection == "SETTINGS",
                                        onClick = { mobileOverlaySection = "SETTINGS" },
                                        icon = { Icon(Icons.Filled.Settings, contentDescription = "Настройки") },
                                        label = { Text("Настройки", fontSize = 11.sp) },
                                    )
                                }
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                // Compact 1-line Mobile/Tablet Top Bar with 1-tap Search, History, Favorites, Downloads & Settings buttons
                                val topBarTitle = if (isTabletWide) {
                                    when (mobileOverlaySection) {
                                        "SEARCH" -> "RuSmotrim • Поиск"
                                        "HISTORY" -> "RuSmotrim • История"
                                        "FAVORITES" -> "RuSmotrim • Избранное"
                                        "DOWNLOADS" -> "RuSmotrim • Загрузки"
                                        "SETTINGS" -> "RuSmotrim • Настройки"
                                        else -> "RuSmotrim • ${mobileTab.titleRu}"
                                    }
                                } else {
                                    when (mobileOverlaySection) {
                                        "SEARCH" -> "Поиск"
                                        "HISTORY" -> "История"
                                        "FAVORITES" -> "Избранное"
                                        "DOWNLOADS" -> "Загрузки"
                                        "SETTINGS" -> "Настройки"
                                        else -> mobileTab.titleRu
                                    }
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(SmotrimSurfaceDark)
                                        .padding(horizontal = 12.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = topBarTitle,
                                        fontWeight = FontWeight.Bold,
                                        color = SmotrimCyan,
                                        fontSize = 15.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        PlaybackTargetBadgeButton(
                                            target = activePlaybackTarget,
                                            onClick = { showTargetPicker = true },
                                            compactMobile = !isTabletWide,
                                        )
                                        if (!isTabletWide) {
                                            IconButton(
                                                onClick = {
                                                    if (mobileOverlaySection == "SEARCH") {
                                                        mobileOverlaySection = null
                                                    } else {
                                                        mobileOverlaySection = "SEARCH"
                                                        searchFocusTrigger++
                                                    }
                                                },
                                                modifier = Modifier.size(36.dp),
                                            ) {
                                                Icon(
                                                    Icons.Filled.Search,
                                                    contentDescription = "Глобальный поиск",
                                                    tint = if (mobileOverlaySection == "SEARCH") SmotrimCyan else Color(0xFFB3C0D6),
                                                    modifier = Modifier.size(21.dp),
                                                )
                                            }
                                            IconButton(
                                                onClick = {
                                                    mobileOverlaySection = if (mobileOverlaySection == "HISTORY") null else "HISTORY"
                                                },
                                                modifier = Modifier.size(36.dp),
                                            ) {
                                                Icon(
                                                    Icons.Filled.History,
                                                    contentDescription = "История просмотра",
                                                    tint = if (mobileOverlaySection == "HISTORY") SmotrimCyan else Color(0xFFB3C0D6),
                                                    modifier = Modifier.size(21.dp),
                                                )
                                            }
                                            IconButton(
                                                onClick = {
                                                    mobileOverlaySection = if (mobileOverlaySection == "FAVORITES") null else "FAVORITES"
                                                },
                                                modifier = Modifier.size(36.dp),
                                            ) {
                                                Icon(
                                                    Icons.Filled.Star,
                                                    contentDescription = "Избранное и Позже",
                                                    tint = if (mobileOverlaySection == "FAVORITES") SmotrimCyan else Color(0xFFB3C0D6),
                                                    modifier = Modifier.size(21.dp),
                                                )
                                            }
                                            IconButton(
                                                onClick = {
                                                    mobileOverlaySection = if (mobileOverlaySection == "DOWNLOADS") null else "DOWNLOADS"
                                                },
                                                modifier = Modifier.size(36.dp),
                                            ) {
                                                if (activeDownloadsCount > 0) {
                                                    BadgedBox(badge = { Badge { Text("$activeDownloadsCount") } }) {
                                                        Icon(
                                                            Icons.Filled.Download,
                                                            contentDescription = "Загрузки на носителе",
                                                            tint = if (mobileOverlaySection == "DOWNLOADS") SmotrimCyan else Color(0xFFB3C0D6),
                                                            modifier = Modifier.size(21.dp),
                                                        )
                                                    }
                                                } else {
                                                    Icon(
                                                        Icons.Filled.Download,
                                                        contentDescription = "Загрузки на носителе",
                                                        tint = if (mobileOverlaySection == "DOWNLOADS") SmotrimCyan else Color(0xFFB3C0D6),
                                                        modifier = Modifier.size(21.dp),
                                                    )
                                                }
                                            }
                                            IconButton(
                                                onClick = {
                                                    mobileOverlaySection = if (mobileOverlaySection == "SETTINGS") null else "SETTINGS"
                                                },
                                                modifier = Modifier.size(36.dp),
                                            ) {
                                                Icon(
                                                    Icons.Filled.Settings,
                                                    contentDescription = "Настройки",
                                                    tint = if (mobileOverlaySection == "SETTINGS") SmotrimCyan else Color(0xFFB3C0D6),
                                                    modifier = Modifier.size(21.dp),
                                                )
                                            }
                                        }
                                    }
                                }

                                Box(modifier = Modifier.weight(1f)) {
                                    val key = mobileOverlaySection ?: mobileTab.name
                                    RenderMainBody(
                                        openGlobalSearch = {
                                            mobileOverlaySection = "SEARCH"
                                            searchFocusTrigger++
                                        },
                                        openLiveChannelId = { cid ->
                                            mobileOverlaySection = null
                                            vm.selectLiveChannel(cid)
                                            mobileTab = MobileTab.LIVE_TV
                                        },
                                        openCatalog = {
                                            mobileOverlaySection = null
                                            mobileTab = MobileTab.CATALOG
                                        },
                                        openCinemaTab = { cTab ->
                                            mobileOverlaySection = null
                                            vm.selectCinemaTab(cTab)
                                            mobileTab = MobileTab.CINEMA
                                        },
                                        openPhonotekaTab = { pTab ->
                                            mobileOverlaySection = null
                                            vm.selectPhonotekaTab(pTab)
                                            mobileTab = MobileTab.PHONOTEKA
                                        },
                                        searchBackLabel = mobileTab.titleRu,
                                        onNavigateBackFromSearch = { mobileOverlaySection = null },
                                        currentKey = key,
                                    )
                                }
                            }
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

                if (showTvExitDialog) {
                    val exitConfirmFocus = remember { FocusRequester() }
                    LaunchedEffect(Unit) {
                        delay(45L)
                        runCatching { exitConfirmFocus.requestFocus() }
                    }
                    AlertDialog(
                        onDismissRequest = { showTvExitDialog = false },
                        title = { Text("Выйти из RuSmotrim?", fontWeight = FontWeight.Bold) },
                        text = { Text("Приложение будет закрыто.") },
                        confirmButton = {
                            Button(
                                onClick = {
                                    showTvExitDialog = false
                                    (context as? Activity)?.finish()
                                },
                                modifier = Modifier
                                    .focusRequester(exitConfirmFocus)
                                    .tvFocusHighlight(shape = RoundedCornerShape(16.dp)),
                            ) {
                                Text("Выйти")
                            }
                        },
                        dismissButton = {
                            OutlinedButton(
                                onClick = { showTvExitDialog = false },
                                modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(16.dp)),
                            ) {
                                Text("Нет")
                            }
                        },
                    )
                }
            }
        }
    }
}
