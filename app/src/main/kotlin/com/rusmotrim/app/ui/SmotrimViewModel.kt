package com.rusmotrim.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.rusmotrim.app.RuSmotrimApp
import com.rusmotrim.app.data.api.SmotrimPlatformRepository
import com.rusmotrim.app.data.dune.DuneIrKey
import com.rusmotrim.app.data.dune.DunePlayerProfile
import com.rusmotrim.app.data.dune.DuneStatus
import com.rusmotrim.app.data.model.AppInstallLaunchResult
import com.rusmotrim.app.data.model.AppUpdateSourceMode
import com.rusmotrim.app.data.model.CinemaCuratedShelf
import com.rusmotrim.app.data.model.CinemaEpisodesFormatFilter
import com.rusmotrim.app.data.model.CinemaEraPreset
import com.rusmotrim.app.data.model.CinemaFacetGroup
import com.rusmotrim.app.data.model.CinemaFacetOption
import com.rusmotrim.app.data.model.CinemaFormatTab
import com.rusmotrim.app.data.model.CinemaRatingFilter
import com.rusmotrim.app.data.model.CinemaSortMode
import com.rusmotrim.app.data.model.CinemaViewMode
import com.rusmotrim.app.data.model.CustomRemoteColorBindings
import com.rusmotrim.app.data.model.EpisodeSortOrder
import com.rusmotrim.app.data.model.FavoriteKind
import com.rusmotrim.app.data.model.FavoriteRecord
import com.rusmotrim.app.data.model.LocalDownloadRecord
import com.rusmotrim.app.data.model.LocalDownloadStatus
import com.rusmotrim.app.data.model.PhonotekaChaptersFilter
import com.rusmotrim.app.data.model.PhonotekaCuratedShelf
import com.rusmotrim.app.data.model.PhonotekaEraPreset
import com.rusmotrim.app.data.model.PhonotekaFormatTab
import com.rusmotrim.app.data.model.PhonotekaSortMode
import com.rusmotrim.app.data.model.PhonotekaStationFilter
import com.rusmotrim.app.data.model.PlayableMediaItem
import com.rusmotrim.app.data.model.PlaybackSession
import com.rusmotrim.app.data.model.PlayerPreferenceMode
import com.rusmotrim.app.data.model.PreferredQuality
import com.rusmotrim.app.data.model.RemoteColorKey
import com.rusmotrim.app.data.model.RemoteKeyBinding
import com.rusmotrim.app.data.model.SmotrimAppUpdateState
import com.rusmotrim.app.data.model.SmotrimBrandCard
import com.rusmotrim.app.data.model.SmotrimBrandCategory
import com.rusmotrim.app.data.model.SmotrimBrandDetail
import com.rusmotrim.app.data.model.SmotrimChannelCard
import com.rusmotrim.app.data.model.SmotrimChannelGroup
import com.rusmotrim.app.data.model.SmotrimDirectMediaLink
import com.rusmotrim.app.data.model.SmotrimEpgDay
import com.rusmotrim.app.data.model.SmotrimEpisodeCard
import com.rusmotrim.app.data.model.SmotrimGlobalSearchResult
import com.rusmotrim.app.data.model.SmotrimHomeShelf
import com.rusmotrim.app.data.model.SmotrimLiveStream
import com.rusmotrim.app.data.model.SmotrimPersonCard
import com.rusmotrim.app.data.model.SmotrimPlotCard
import com.rusmotrim.app.data.model.SmotrimSearchSectionFilter
import com.rusmotrim.app.data.model.SmotrimVodStreams
import com.rusmotrim.app.data.model.TvUiMode
import com.rusmotrim.app.data.model.WatchProgressRecord
import com.rusmotrim.app.data.model.WatchlistRecord
import com.rusmotrim.app.data.model.buildSmotrimAudioWorkId
import com.rusmotrim.app.data.model.buildSmotrimVideoWorkId
import com.rusmotrim.app.data.model.parseSmotrimAudioPublicId
import com.rusmotrim.app.data.model.parseSmotrimVideoPublicId
import com.rusmotrim.app.data.settings.SmotrimSettings
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File

@Serializable
private data class StartupHomeSnapshot(
    val savedAtMs: Long = 0L,
    val shelves: List<SmotrimHomeShelf> = emptyList(),
)

data class HomeUiState(
    val isLoading: Boolean = false,
    val isRefreshingBackground: Boolean = false,
    val shelves: List<SmotrimHomeShelf> = emptyList(),
    val errorMessage: String = "",
)

data class GlobalSearchUiState(
    val query: String = "",
    val isLoading: Boolean = false,
    val sectionFilter: SmotrimSearchSectionFilter = SmotrimSearchSectionFilter.ALL,
    val channelIdFilter: Int? = null,
    val rawResult: SmotrimGlobalSearchResult? = null,
    val errorMessage: String = "",
)

data class CatalogUiState(
    val selectedCategory: SmotrimBrandCategory = SmotrimBrandCategory.ALL,
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val brands: List<SmotrimBrandCard> = emptyList(),
    val currentPage: Int = 1,
    val hasMorePages: Boolean = false,
    val totalCount: Int = 0,
    val errorMessage: String = "",
)

data class CinemaUiState(
    val selectedTab: CinemaFormatTab = CinemaFormatTab.COLLECTIONS,
    val openedCuratedShelf: CinemaCuratedShelf? = null,
    val viewMode: CinemaViewMode = CinemaViewMode.POSTER_GRID,
    val sortMode: CinemaSortMode = CinemaSortMode.POPULAR,
    val eraPreset: CinemaEraPreset = CinemaEraPreset.ALL,
    val ratingFilter: CinemaRatingFilter = CinemaRatingFilter.ANY,
    val episodesFormatFilter: CinemaEpisodesFormatFilter = CinemaEpisodesFormatFilter.ALL,
    val studioQueryFilter: String = "",
    val freeOnly: Boolean = true,
    val inlineQuery: String = "",
    val isFiltersExpanded: Boolean = false,
    val activeFilterUrl: String = "/movie",
    val nextPageUrl: String? = null,
    val hasMorePages: Boolean = false,
    val totalServerCount: Int = 0,
    val facets: List<CinemaFacetGroup> = emptyList(),
    val spectacleGenreFilter: String = "",
    val spectacleCountryFilter: String = "",
    val curatedShelves: List<CinemaCuratedShelf> = emptyList(),
    val rawBrands: List<SmotrimBrandCard> = emptyList(),
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val errorMessage: String = "",
) {
    fun isBaseTabDefaultOption(groupKey: String, option: CinemaFacetOption): Boolean {
        if (selectedTab == CinemaFormatTab.DOCUMENTARIES &&
            groupKey == "genres" &&
            (option.url == "/movie/documentaries" || option.name.equals("Документальные", ignoreCase = true))
        ) {
            return true
        }
        val shelfUrl = openedCuratedShelf?.targetFilterUrl
        if (!shelfUrl.isNullOrBlank() && option.url == shelfUrl) {
            return true
        }
        return false
    }

    val activeFiltersCount: Int
        get() {
            var count = 0
            val defaultEra = openedCuratedShelf?.targetEra ?: CinemaEraPreset.ALL
            if (eraPreset != defaultEra) count++
            if (ratingFilter != CinemaRatingFilter.ANY) count++
            if (episodesFormatFilter != CinemaEpisodesFormatFilter.ALL) count++
            if (studioQueryFilter.isNotBlank()) count++
            if (!freeOnly) count++
            if (inlineQuery.isNotBlank()) count++
            if (selectedTab == CinemaFormatTab.SPECTACLES) {
                if (spectacleGenreFilter.isNotBlank()) count++
                if (spectacleCountryFilter.isNotBlank()) count++
            } else {
                count += facets.count { grp ->
                    if (grp.key == "subscription") return@count false
                    val selIdx = grp.options.indexOfFirst { it.isSelected }
                    val selOpt = grp.options.getOrNull(selIdx) ?: return@count false
                    if (selIdx <= 0 || isBaseTabDefaultOption(grp.key, selOpt)) return@count false
                    // Avoid double-counting USSR country when Soviet era preset already implies it
                    if (grp.key == "country" && selOpt.name.equals("СССР", ignoreCase = true) && eraPreset.preferUssrSlug) {
                        return@count false
                    }
                    true
                }
            }
            return count
        }

    fun displayedBrands(): List<SmotrimBrandCard> {
        val q = inlineQuery.trim().lowercase()
        val studioQ = studioQueryFilter.trim().lowercase()
        val excludeDocsInFictionMovies = selectedTab == CinemaFormatTab.MOVIES &&
            !activeFilterUrl.contains("documentaries", ignoreCase = true)
        val filtered = rawBrands.filter { b ->
            if (freeOnly && !b.isFreeContent) return@filter false
            if (excludeDocsInFictionMovies && b.isDocumentary) return@filter false
            if (!eraPreset.matchesYear(b.yearFrom, b.yearTo)) return@filter false
            if (ratingFilter.minKp > 0.0) {
                val kp = b.ratingKp ?: b.ratingImdb ?: 0.0
                if (kp < ratingFilter.minKp) return@filter false
            }
            if (!episodesFormatFilter.matches(b.episodesCount)) return@filter false
            if (studioQ.isNotEmpty()) {
                val matchesStudio = b.studios.any { it.lowercase().contains(studioQ) } ||
                    b.description.lowercase().contains(studioQ)
                if (!matchesStudio) return@filter false
            }
            if (selectedTab == CinemaFormatTab.SPECTACLES) {
                if (spectacleGenreFilter.isNotBlank() && b.genres.none { it.equals(spectacleGenreFilter, ignoreCase = true) }) {
                    return@filter false
                }
                if (spectacleCountryFilter.isNotBlank() &&
                    !b.compactCountriesLabel.contains(spectacleCountryFilter, ignoreCase = true)
                ) {
                    return@filter false
                }
            }
            if (q.isNotEmpty()) {
                val hay = buildString {
                    append(b.title).append(' ')
                    append(b.originalTitle).append(' ')
                    append(b.description).append(' ')
                    append(b.genres.joinToString(" ")).append(' ')
                    append(b.studios.joinToString(" ")).append(' ')
                    append(b.compactCountriesLabel)
                }.lowercase()
                if (!q.split(Regex("\\s+")).all { hay.contains(it) }) return@filter false
            }
            true
        }

        return when (sortMode) {
            CinemaSortMode.POPULAR -> filtered
            CinemaSortMode.RATING_KP_DESC -> filtered.sortedWith(
                compareByDescending<SmotrimBrandCard> { it.ratingKp ?: it.ratingImdb ?: -1.0 }
                    .thenByDescending { it.yearFrom },
            )
            CinemaSortMode.YEAR_DESC -> filtered.sortedWith(
                compareByDescending<SmotrimBrandCard> { if (it.yearFrom > 0) it.yearFrom else -1 }
                    .thenByDescending { it.ratingKp ?: 0.0 },
            )
            CinemaSortMode.YEAR_ASC -> filtered.sortedWith(
                compareBy<SmotrimBrandCard> { if (it.yearFrom > 0) it.yearFrom else Int.MAX_VALUE }
                    .thenByDescending { it.ratingKp ?: 0.0 },
            )
            CinemaSortMode.TITLE_ASC -> filtered.sortedBy { it.title.lowercase() }
        }
    }
}

data class PhonotekaUiState(
    val selectedTab: PhonotekaFormatTab = PhonotekaFormatTab.COLLECTIONS,
    val openedCuratedShelf: PhonotekaCuratedShelf? = null,
    val viewMode: CinemaViewMode = CinemaViewMode.POSTER_GRID,
    val sortMode: PhonotekaSortMode = PhonotekaSortMode.POPULAR,
    val eraPreset: PhonotekaEraPreset = PhonotekaEraPreset.ALL,
    val stationFilter: PhonotekaStationFilter = PhonotekaStationFilter.ALL,
    val chaptersFilter: PhonotekaChaptersFilter = PhonotekaChaptersFilter.ALL,
    val narratorQueryFilter: String = "",
    val freeOnly: Boolean = true,
    val inlineQuery: String = "",
    val isFiltersExpanded: Boolean = false,
    val activeFilterUrl: String = "/audiobooks",
    val nextPageUrl: String? = null,
    val hasMorePages: Boolean = false,
    val totalServerCount: Int = 0,
    val facets: List<CinemaFacetGroup> = emptyList(),
    val localGenreFilter: String = "",
    val localCountryFilter: String = "",
    val curatedShelves: List<PhonotekaCuratedShelf> = emptyList(),
    val rawBrands: List<SmotrimBrandCard> = emptyList(),
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val errorMessage: String = "",
) {
    val isLocalFacetTab: Boolean
        get() = selectedTab == PhonotekaFormatTab.RADIO_PLAYS ||
            selectedTab == PhonotekaFormatTab.RADIO_CYCLES ||
            openedCuratedShelf?.id == "phono_great_actors"

    fun isBaseTabDefaultOption(groupKey: String, option: CinemaFacetOption): Boolean {
        if (selectedTab == PhonotekaFormatTab.LITERATURE &&
            groupKey == "genres" &&
            (option.url.contains("genre=literature", ignoreCase = true) || option.name.equals("Литература", ignoreCase = true))
        ) {
            return true
        }
        val shelfUrl = openedCuratedShelf?.targetFilterUrl
        if (!shelfUrl.isNullOrBlank() && option.url == shelfUrl) {
            return true
        }
        return false
    }

    val activeFiltersCount: Int
        get() {
            var count = 0
            val defaultEra = openedCuratedShelf?.targetEra ?: PhonotekaEraPreset.ALL
            if (eraPreset != defaultEra) count++
            if (stationFilter != PhonotekaStationFilter.ALL) count++
            if (chaptersFilter != PhonotekaChaptersFilter.ALL) count++
            if (narratorQueryFilter.isNotBlank()) count++
            if (!freeOnly) count++
            if (inlineQuery.isNotBlank()) count++
            if (isLocalFacetTab) {
                if (localGenreFilter.isNotBlank()) count++
                if (localCountryFilter.isNotBlank()) count++
            } else {
                count += facets.count { grp ->
                    if (grp.key == "subscription") return@count false
                    val selIdx = grp.options.indexOfFirst { it.isSelected }
                    val selOpt = grp.options.getOrNull(selIdx) ?: return@count false
                    if (selIdx <= 0 || isBaseTabDefaultOption(grp.key, selOpt)) return@count false
                    if (grp.key == "country" && selOpt.name.equals("СССР", ignoreCase = true) && eraPreset.preferUssrSlug) {
                        return@count false
                    }
                    true
                }
            }
            return count
        }

    fun displayedBrands(): List<SmotrimBrandCard> {
        val q = inlineQuery.trim().lowercase()
        val narratorQ = narratorQueryFilter.trim().lowercase()
        val filtered = rawBrands.filter { b ->
            if (freeOnly && !b.isFreeContent) return@filter false
            if (!eraPreset.matchesYear(b.yearFrom, b.yearTo)) return@filter false
            if (!stationFilter.matches(b)) return@filter false
            if (!chaptersFilter.matches(b.episodesCount)) return@filter false
            if (narratorQ.isNotEmpty()) {
                val matchesNarrator = b.title.lowercase().contains(narratorQ) ||
                    b.narratorLabel.lowercase().contains(narratorQ) ||
                    b.description.lowercase().contains(narratorQ)
                if (!matchesNarrator) return@filter false
            }
            if (isLocalFacetTab) {
                if (localGenreFilter.isNotBlank() && b.genres.none { it.equals(localGenreFilter, ignoreCase = true) }) {
                    return@filter false
                }
                if (localCountryFilter.isNotBlank() &&
                    !b.compactCountriesLabel.contains(localCountryFilter, ignoreCase = true)
                ) {
                    return@filter false
                }
            }
            if (q.isNotEmpty()) {
                val hay = buildString {
                    append(b.title).append(' ')
                    append(b.narratorLabel).append(' ')
                    append(b.description).append(' ')
                    append(b.genres.joinToString(" ")).append(' ')
                    append(b.channels.joinToString(" ") { it.title }).append(' ')
                    append(b.compactCountriesLabel)
                }.lowercase()
                if (!q.split(Regex("\\s+")).all { hay.contains(it) }) return@filter false
            }
            true
        }

        return when (sortMode) {
            PhonotekaSortMode.POPULAR -> filtered
            PhonotekaSortMode.YEAR_ASC -> filtered.sortedWith(
                compareBy<SmotrimBrandCard> { if (it.yearFrom > 0) it.yearFrom else Int.MAX_VALUE }
                    .thenByDescending { it.episodesCount },
            )
            PhonotekaSortMode.YEAR_DESC -> filtered.sortedWith(
                compareByDescending<SmotrimBrandCard> { if (it.yearFrom > 0) it.yearFrom else -1 }
                    .thenByDescending { it.episodesCount },
            )
            PhonotekaSortMode.CHAPTERS_DESC -> filtered.sortedByDescending { it.episodesCount }
            PhonotekaSortMode.TITLE_ASC -> filtered.sortedBy { it.title.lowercase() }
        }
    }
}

enum class ChannelContentSubMode(val titleRu: String) {
    SCHEDULE("Программа (12 дн.)"),
    LATEST_RECORDINGS("Свежие записи"),
}

data class LiveTvAndEpgUiState(
    val channelGroup: SmotrimChannelGroup = SmotrimChannelGroup.ALL,
    val channels: List<SmotrimChannelCard> = SmotrimPlatformRepository.BUILTIN_CHANNELS,
    val selectedChannelId: Int = SmotrimPlatformRepository.KULTURA_CHANNEL_ID,
    val liveStream: SmotrimLiveStream? = null,
    val subMode: ChannelContentSubMode = ChannelContentSubMode.SCHEDULE,
    val epgDays: List<SmotrimEpgDay> = emptyList(),
    val latestEpisodes: List<SmotrimEpisodeCard> = emptyList(),
    val selectedDateIso: String = "",
    val epgFilterQuery: String = "",
    val isLoadingLive: Boolean = false,
    val isLoadingEpg: Boolean = false,
    val errorMessage: String = "",
)

data class BrandDetailUiState(
    val brandId: Int = 0,
    val fallbackCard: SmotrimBrandCard? = null,
    val detail: SmotrimBrandDetail? = null,
    val selectedSeasonId: Int? = null,
    val episodeSearchQuery: String = "",
    val episodeSortOrder: EpisodeSortOrder = EpisodeSortOrder.NEWEST_FIRST,
    val episodes: List<SmotrimEpisodeCard> = emptyList(),
    val currentPage: Int = 1,
    val hasMoreEpisodes: Boolean = false,
    val totalEpisodes: Int = 0,
    val isLoadingDetail: Boolean = false,
    val isLoadingEpisodes: Boolean = false,
    val isBatchDownloadingAll: Boolean = false,
    val errorMessage: String = "",
)

data class PersonDetailUiState(
    val personId: Int = 0,
    val person: SmotrimPersonCard? = null,
    val isLoading: Boolean = false,
    val errorMessage: String = "",
)

data class DownloadQualityDialogState(
    val vod: SmotrimVodStreams,
    val customEpisodeTitle: String,
    val customImageUrl: String?,
)

data class ActiveDuneSessionState(
    val profile: DunePlayerProfile,
    val workId: String,
    val title: String,
    val status: DuneStatus,
)

sealed interface PlaybackLaunchCommand {
    data class BuiltInPlayer(val session: PlaybackSession) : PlaybackLaunchCommand
    data class ExternalPlayer(
        val session: PlaybackSession,
        val forceVimu: Boolean = false,
        val preferredDesktopPlayerId: String = "",
    ) : PlaybackLaunchCommand
}

class SmotrimViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as RuSmotrimApp
    val container = app.container
    private val api = container.apiRepository
    val userDb = container.userDatabase
    val settingsRepo = container.settingsRepository
    val downloadManager = container.downloadManager
    val duneClient = container.duneClient
    val actorsRepository = container.actorsRepository
    val appUpdater = container.appUpdater
    val imageLoader = container.imageLoader

    private val snapshotJson = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val snapshotFile = File(app.filesDir, "startup_home_snapshot.json")

    val settingsFlow: StateFlow<SmotrimSettings> = settingsRepo.settingsFlow
    val watchHistoryFlow: StateFlow<List<WatchProgressRecord>> = userDb.watchHistoryFlow
    val favoritesFlow: StateFlow<List<FavoriteRecord>> = userDb.favoritesFlow
    val watchlistFlow: StateFlow<List<WatchlistRecord>> = userDb.watchlistFlow

    val downloadsFlow: StateFlow<List<LocalDownloadRecord>> = combine(
        userDb.downloadsFlow,
        downloadManager.liveOverlayFlow,
    ) { persisted, liveMap ->
        if (liveMap.isEmpty()) persisted else persisted.map { liveMap[it.downloadId] ?: it }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), userDb.downloadsFlow.value)

    private val _homeState = MutableStateFlow(HomeUiState())
    val homeState: StateFlow<HomeUiState> = _homeState.asStateFlow()

    private val _searchState = MutableStateFlow(GlobalSearchUiState())
    val searchState: StateFlow<GlobalSearchUiState> = _searchState.asStateFlow()

    private val _catalogState = MutableStateFlow(CatalogUiState())
    val catalogState: StateFlow<CatalogUiState> = _catalogState.asStateFlow()

    private val _cinemaState = MutableStateFlow(CinemaUiState())
    val cinemaState: StateFlow<CinemaUiState> = _cinemaState.asStateFlow()

    private val _phonotekaState = MutableStateFlow(PhonotekaUiState())
    val phonotekaState: StateFlow<PhonotekaUiState> = _phonotekaState.asStateFlow()

    private val _tvState = MutableStateFlow(LiveTvAndEpgUiState())
    val tvState: StateFlow<LiveTvAndEpgUiState> = _tvState.asStateFlow()

    private val _brandDetailStack = MutableStateFlow<List<BrandDetailUiState>>(emptyList())
    val activeBrandDetailFlow: StateFlow<BrandDetailUiState?> = combine(_brandDetailStack) { arr ->
        arr.first().lastOrNull()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _personDetailState = MutableStateFlow<PersonDetailUiState?>(null)
    val personDetailFlow: StateFlow<PersonDetailUiState?> = _personDetailState.asStateFlow()

    private val _downloadPickerState = MutableStateFlow<DownloadQualityDialogState?>(null)
    val downloadPickerFlow: StateFlow<DownloadQualityDialogState?> = _downloadPickerState.asStateFlow()

    private val _activeDuneSession = MutableStateFlow<ActiveDuneSessionState?>(null)
    val activeDuneSessionFlow: StateFlow<ActiveDuneSessionState?> = _activeDuneSession.asStateFlow()

    private val _isDiscoveringDune = MutableStateFlow(false)
    val isDiscoveringDuneFlow: StateFlow<Boolean> = _isDiscoveringDune.asStateFlow()

    private val _appUpdateState = MutableStateFlow(SmotrimAppUpdateState())
    val appUpdateStateFlow: StateFlow<SmotrimAppUpdateState> = _appUpdateState.asStateFlow()

    private val _actorsCountFlow = MutableStateFlow(0)
    val actorsCountFlow: StateFlow<Int> = _actorsCountFlow.asStateFlow()

    private val _snackbarMessages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val snackbarMessages: SharedFlow<String> = _snackbarMessages.asSharedFlow()

    private val _playbackCommands = MutableSharedFlow<PlaybackLaunchCommand>(extraBufferCapacity = 2)
    val playbackCommands: SharedFlow<PlaybackLaunchCommand> = _playbackCommands.asSharedFlow()

    private var searchDebounceJob: Job? = null
    private var episodeSearchJob: Job? = null
    private var cinemaLoadJob: Job? = null
    private var phonotekaLoadJob: Job? = null
    private var dunePollJob: Job? = null

    init {
        loadHomeSnapshotFast()
        refreshHomeShelves(silentIfCached = true)
        loadCatalogCategory(SmotrimBrandCategory.PROGRAMS)
        loadCinemaCuratedShelves()
        loadPhonotekaCuratedShelves()
        viewModelScope.launch {
            val snap = settingsRepo.getSnapshot()
            refreshChannelsList()
            selectLiveChannel(snap.lastSelectedChannelId)
        }
        // Warm up offline actors.db (10,009 Soviet/Russian/World portraits) in background
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            actorsRepository.getActorPhotoBytes("михаил пуговкин")
            _actorsCountFlow.value = actorsRepository.totalActorsCount
        }
        // Automatic 2-source (GitHub + Hugging Face) update check on startup
        viewModelScope.launch {
            delay(2_800L)
            if (settingsRepo.getSnapshot().autoCheckAppUpdates) {
                checkAppUpdate(silent = true)
            }
        }
    }

    fun postMessage(msg: String) {
        _snackbarMessages.tryEmit(msg)
    }

    // --- Home Showcase ---

    private fun loadHomeSnapshotFast() {
        runCatching {
            if (snapshotFile.isFile) {
                val snap = snapshotJson.decodeFromString(StartupHomeSnapshot.serializer(), snapshotFile.readText())
                if (snap.shelves.isNotEmpty()) {
                    _homeState.update { it.copy(shelves = snap.shelves) }
                }
            }
        }
    }

    fun refreshHomeShelves(silentIfCached: Boolean = false) {
        val hasCached = _homeState.value.shelves.isNotEmpty()
        _homeState.update {
            it.copy(
                isLoading = !hasCached || !silentIfCached,
                isRefreshingBackground = hasCached && silentIfCached,
                errorMessage = "",
            )
        }
        viewModelScope.launch {
            val hideReg = settingsFlow.value.hideRegionalContent
            api.fetchHomeShelves(hideRegional = hideReg)
                .onSuccess { shelves ->
                    _homeState.update {
                        it.copy(
                            isLoading = false,
                            isRefreshingBackground = false,
                            shelves = shelves,
                            errorMessage = "",
                        )
                    }
                    runCatching {
                        val snap = StartupHomeSnapshot(System.currentTimeMillis(), shelves)
                        snapshotFile.writeText(snapshotJson.encodeToString(StartupHomeSnapshot.serializer(), snap))
                    }
                }
                .onFailure { err ->
                    _homeState.update {
                        it.copy(
                            isLoading = false,
                            isRefreshingBackground = false,
                            errorMessage = if (it.shelves.isEmpty()) (err.message ?: "Ошибка сети") else "",
                        )
                    }
                }
        }
    }

    // --- Global Platform Search ---

    fun updateSearchQuery(newQuery: String, triggerAutoSearch: Boolean = true) {
        _searchState.update { it.copy(query = newQuery, errorMessage = "") }
        searchDebounceJob?.cancel()
        if (newQuery.trim().isEmpty()) {
            _searchState.update { it.copy(isLoading = false, rawResult = null) }
            return
        }
        if (triggerAutoSearch && newQuery.trim().length >= 2) {
            searchDebounceJob = viewModelScope.launch {
                delay(420L)
                submitGlobalSearch()
            }
        }
    }

    fun selectSearchSection(section: SmotrimSearchSectionFilter) {
        _searchState.update { it.copy(sectionFilter = section) }
    }

    fun selectSearchChannelFilter(channelId: Int?) {
        _searchState.update { it.copy(channelIdFilter = channelId) }
    }

    fun submitGlobalSearch(explicitQuery: String? = null) {
        searchDebounceJob?.cancel()
        val q = (explicitQuery ?: _searchState.value.query).trim()
        if (explicitQuery != null) {
            _searchState.update { it.copy(query = q) }
        }
        if (q.isEmpty()) return

        _searchState.update { it.copy(isLoading = true, errorMessage = "") }
        viewModelScope.launch {
            // Save query in recent searches
            settingsRepo.update { cur ->
                val updated = (listOf(q) + cur.recentSearchQueries.filterNot { it.equals(q, ignoreCase = true) }).take(14)
                cur.copy(recentSearchQueries = updated)
            }
            api.searchGlobal(q)
                .onSuccess { res ->
                    _searchState.update {
                        it.copy(isLoading = false, rawResult = res, errorMessage = "")
                    }
                }
                .onFailure { err ->
                    _searchState.update {
                        it.copy(isLoading = false, errorMessage = err.message ?: "Ошибка поиска")
                    }
                }
        }
    }

    fun clearRecentSearches() {
        viewModelScope.launch {
            settingsRepo.update { it.copy(recentSearchQueries = emptyList()) }
        }
    }

    // --- Catalog Rubrics ---

    fun loadCatalogCategory(category: SmotrimBrandCategory) {
        _catalogState.update {
            it.copy(
                selectedCategory = category,
                isLoading = true,
                brands = emptyList(),
                currentPage = 1,
                hasMorePages = false,
                errorMessage = "",
            )
        }
        viewModelScope.launch {
            val hideReg = settingsFlow.value.hideRegionalContent
            api.fetchCatalogBrands(typeId = category.typeId, page = 1, first = 36, hideRegional = hideReg)
                .onSuccess { page ->
                    _catalogState.update {
                        it.copy(
                            isLoading = false,
                            brands = page.brands,
                            currentPage = page.currentPage,
                            hasMorePages = page.hasMorePages,
                            totalCount = page.totalCount,
                        )
                    }
                }
                .onFailure { err ->
                    _catalogState.update {
                        it.copy(isLoading = false, errorMessage = err.message ?: "Не удалось загрузить каталог")
                    }
                }
        }
    }

    fun loadMoreCatalogBrands() {
        val cur = _catalogState.value
        if (cur.isLoading || cur.isLoadingMore || !cur.hasMorePages) return
        val nextPage = cur.currentPage + 1
        _catalogState.update { it.copy(isLoadingMore = true) }
        viewModelScope.launch {
            val hideReg = settingsFlow.value.hideRegionalContent
            api.fetchCatalogBrands(typeId = cur.selectedCategory.typeId, page = nextPage, first = 36, hideRegional = hideReg)
                .onSuccess { page ->
                    _catalogState.update { st ->
                        st.copy(
                            isLoadingMore = false,
                            brands = (st.brands + page.brands).distinctBy { it.brandId },
                            currentPage = page.currentPage,
                            hasMorePages = page.hasMorePages,
                            totalCount = page.totalCount,
                        )
                    }
                }
                .onFailure {
                    _catalogState.update { it.copy(isLoadingMore = false) }
                }
        }
    }

    // --- Cinema Hall («Кинозал»: Подборки • Фильмы • Сериалы • Спектакли • Документальное • Мультфильмы) ---

    fun loadCinemaCuratedShelves(forceReload: Boolean = false) {
        val cur = _cinemaState.value
        if (!forceReload && cur.curatedShelves.isNotEmpty()) return
        if (cur.selectedTab == CinemaFormatTab.COLLECTIONS) {
            _cinemaState.update { it.copy(isLoading = true, errorMessage = "") }
        }
        viewModelScope.launch {
            val hideReg = settingsFlow.value.hideRegionalContent
            api.fetchCinemaCuratedShelves(freeOnly = cur.freeOnly, hideRegional = hideReg)
                .onSuccess { shelves ->
                    _cinemaState.update {
                        it.copy(
                            curatedShelves = shelves,
                            isLoading = if (it.selectedTab == CinemaFormatTab.COLLECTIONS) false else it.isLoading,
                            errorMessage = if (it.selectedTab == CinemaFormatTab.COLLECTIONS) "" else it.errorMessage,
                        )
                    }
                }
                .onFailure { err ->
                    if (_cinemaState.value.selectedTab == CinemaFormatTab.COLLECTIONS) {
                        _cinemaState.update {
                            it.copy(isLoading = false, errorMessage = err.message ?: "Ошибка загрузки подборок Кинозала")
                        }
                    }
                }
        }
    }

    fun selectCinemaTab(
        tab: CinemaFormatTab,
        overrideFilterUrl: String? = null,
        overrideEra: CinemaEraPreset? = null,
        openedShelf: CinemaCuratedShelf? = null,
    ) {
        cinemaLoadJob?.cancel()
        if (tab == CinemaFormatTab.COLLECTIONS) {
            _cinemaState.update {
                it.copy(
                    selectedTab = CinemaFormatTab.COLLECTIONS,
                    openedCuratedShelf = null,
                    isFiltersExpanded = false,
                    errorMessage = "",
                )
            }
            loadCinemaCuratedShelves(forceReload = _cinemaState.value.curatedShelves.isEmpty())
            return
        }

        val targetEra = overrideEra ?: CinemaEraPreset.ALL
        val baseUrl = overrideFilterUrl ?: tab.baseCatalogUrl.orEmpty()
        _cinemaState.update {
            it.copy(
                selectedTab = tab,
                openedCuratedShelf = openedShelf,
                eraPreset = targetEra,
                ratingFilter = CinemaRatingFilter.ANY,
                episodesFormatFilter = CinemaEpisodesFormatFilter.ALL,
                studioQueryFilter = "",
                activeFilterUrl = baseUrl,
                spectacleGenreFilter = "",
                spectacleCountryFilter = "",
                inlineQuery = "",
                rawBrands = openedShelf?.brands.orEmpty(),
                facets = emptyList(),
                nextPageUrl = null,
                hasMorePages = false,
                totalServerCount = openedShelf?.brands?.size ?: 0,
                isLoading = true,
                isLoadingMore = false,
                errorMessage = "",
            )
        }
        if (tab == CinemaFormatTab.SPECTACLES) {
            loadSpectaclesTabInternal()
        } else {
            val effectiveUrl = if (targetEra.preferUssrSlug && overrideFilterUrl == null && baseUrl == "/movie") {
                "/movie/su"
            } else {
                baseUrl
            }
            loadCinemaFacetUrlInternal(effectiveUrl, ensureMinDisplayed = 20)
        }
    }

    fun openCinemaShelf(shelf: CinemaCuratedShelf) {
        selectCinemaTab(
            tab = shelf.targetTab,
            overrideFilterUrl = shelf.targetFilterUrl,
            overrideEra = shelf.targetEra,
            openedShelf = shelf,
        )
    }

    fun closeOpenedCinemaShelf(): Boolean {
        if (_cinemaState.value.openedCuratedShelf == null) return false
        selectCinemaTab(CinemaFormatTab.COLLECTIONS)
        return true
    }

    fun selectCinemaFacetOption(groupKey: String, option: CinemaFacetOption) {
        val cur = _cinemaState.value
        if (cur.selectedTab == CinemaFormatTab.SPECTACLES) {
            when (groupKey) {
                "genres" -> _cinemaState.update {
                    it.copy(spectacleGenreFilter = if (option.url == "all") "" else option.name)
                }
                "country" -> _cinemaState.update {
                    it.copy(spectacleCountryFilter = if (option.url == "all") "" else option.name)
                }
            }
            return
        }
        // When selecting an explicit server year option, clear conflicting decade preset
        val nextEra = if (groupKey == "year") CinemaEraPreset.ALL else cur.eraPreset
        _cinemaState.update {
            it.copy(
                eraPreset = nextEra,
                activeFilterUrl = option.url,
                isLoading = true,
                rawBrands = emptyList(),
                errorMessage = "",
            )
        }
        loadCinemaFacetUrlInternal(option.url, ensureMinDisplayed = 16)
    }

    fun selectCinemaEraPreset(era: CinemaEraPreset) {
        val cur = _cinemaState.value
        if (cur.selectedTab == CinemaFormatTab.COLLECTIONS) {
            selectCinemaTab(
                tab = CinemaFormatTab.MOVIES,
                overrideFilterUrl = if (era.preferUssrSlug) "/movie/su" else "/movie",
                overrideEra = era,
            )
            return
        }
        _cinemaState.update { it.copy(eraPreset = era) }
        if (cur.selectedTab == CinemaFormatTab.SPECTACLES) return

        // Smart USSR server-side jump: if selecting a Soviet era and no specific country is active yet, use the USSR facet URL!
        val countryGroup = cur.facets.firstOrNull { it.key == "country" }
        val ussrOption = countryGroup?.options?.firstOrNull { it.name.equals("СССР", ignoreCase = true) }
        val allCountriesOption = countryGroup?.options?.firstOrNull()
        val isUssrSelectedNow = countryGroup?.selectedOption?.name?.equals("СССР", ignoreCase = true) == true

        when {
            era.preferUssrSlug && ussrOption != null && !isUssrSelectedNow -> {
                _cinemaState.update { it.copy(activeFilterUrl = ussrOption.url, isLoading = true, rawBrands = emptyList()) }
                loadCinemaFacetUrlInternal(ussrOption.url, ensureMinDisplayed = 18)
            }
            !era.preferUssrSlug && isUssrSelectedNow && allCountriesOption != null -> {
                _cinemaState.update { it.copy(activeFilterUrl = allCountriesOption.url, isLoading = true, rawBrands = emptyList()) }
                loadCinemaFacetUrlInternal(allCountriesOption.url, ensureMinDisplayed = 18)
            }
            else -> {
                // Ensure enough pages are loaded so client-side decade filtering has plenty of matching cards
                topUpCinemaPagesIfSparse(minDisplayed = 16)
            }
        }
    }

    fun selectCinemaRatingFilter(filter: CinemaRatingFilter) {
        val cur = _cinemaState.value
        if (cur.selectedTab == CinemaFormatTab.COLLECTIONS) {
            _cinemaState.update { it.copy(ratingFilter = filter) }
            selectCinemaTab(CinemaFormatTab.MOVIES)
            return
        }
        _cinemaState.update { it.copy(ratingFilter = filter) }
        if (filter != CinemaRatingFilter.ANY) {
            topUpCinemaPagesIfSparse(minDisplayed = 14)
        }
    }

    fun selectCinemaEpisodesFormatFilter(filter: CinemaEpisodesFormatFilter) {
        _cinemaState.update { it.copy(episodesFormatFilter = filter) }
        if (filter != CinemaEpisodesFormatFilter.ALL) {
            topUpCinemaPagesIfSparse(minDisplayed = 14)
        }
    }

    fun selectCinemaStudioFilter(studioTag: String) {
        val next = if (_cinemaState.value.studioQueryFilter.equals(studioTag, ignoreCase = true)) "" else studioTag
        _cinemaState.update { it.copy(studioQueryFilter = next) }
        if (next.isNotBlank()) {
            topUpCinemaPagesIfSparse(minDisplayed = 12)
        }
    }

    fun setCinemaFreeOnly(freeOnly: Boolean) {
        _cinemaState.update { it.copy(freeOnly = freeOnly) }
        val cur = _cinemaState.value
        when (cur.selectedTab) {
            CinemaFormatTab.COLLECTIONS -> loadCinemaCuratedShelves(forceReload = true)
            CinemaFormatTab.SPECTACLES -> Unit
            else -> {
                _cinemaState.update { it.copy(isLoading = true, rawBrands = emptyList()) }
                loadCinemaFacetUrlInternal(cur.activeFilterUrl, ensureMinDisplayed = 16)
            }
        }
    }

    fun updateCinemaInlineQuery(query: String) {
        _cinemaState.update { it.copy(inlineQuery = query) }
    }

    fun selectCinemaSortMode(mode: CinemaSortMode) {
        _cinemaState.update { it.copy(sortMode = mode) }
    }

    fun cycleCinemaSortMode() {
        val cur = _cinemaState.value
        if (cur.selectedTab == CinemaFormatTab.COLLECTIONS) {
            _cinemaState.update { it.copy(sortMode = CinemaSortMode.RATING_KP_DESC) }
            selectCinemaTab(CinemaFormatTab.MOVIES)
            postMessage("Кинозал • Сортировка: ${CinemaSortMode.RATING_KP_DESC.shortRu}")
            return
        }
        val all = CinemaSortMode.entries
        val next = all[(all.indexOf(cur.sortMode) + 1) % all.size]
        _cinemaState.update { it.copy(sortMode = next) }
        postMessage("Сортировка: ${next.labelRu}")
    }

    fun selectCinemaViewMode(mode: CinemaViewMode) {
        _cinemaState.update { it.copy(viewMode = mode) }
    }

    fun cycleCinemaViewMode() {
        val cur = _cinemaState.value
        if (cur.selectedTab == CinemaFormatTab.COLLECTIONS) {
            selectCinemaTab(CinemaFormatTab.MOVIES)
            postMessage("Кинозал • Витрина фильмов (${cur.viewMode.labelRu})")
            return
        }
        val next = if (cur.viewMode == CinemaViewMode.POSTER_GRID) {
            CinemaViewMode.DETAILED_LIST
        } else {
            CinemaViewMode.POSTER_GRID
        }
        _cinemaState.update { it.copy(viewMode = next) }
        postMessage("Вид Кинозала: ${next.labelRu}")
    }

    fun toggleCinemaFiltersPanel() {
        val cur = _cinemaState.value
        if (cur.selectedTab == CinemaFormatTab.COLLECTIONS) {
            _cinemaState.update { it.copy(isFiltersExpanded = true) }
            selectCinemaTab(CinemaFormatTab.MOVIES)
            return
        }
        _cinemaState.update { it.copy(isFiltersExpanded = !it.isFiltersExpanded) }
    }

    fun resetCinemaFilters() {
        val cur = _cinemaState.value
        val shelf = cur.openedCuratedShelf
        val tab = cur.selectedTab
        if (shelf != null) {
            openCinemaShelf(shelf)
            postMessage("Фильтры подборки сброшены")
            return
        }
        _cinemaState.update {
            it.copy(
                eraPreset = CinemaEraPreset.ALL,
                ratingFilter = CinemaRatingFilter.ANY,
                episodesFormatFilter = CinemaEpisodesFormatFilter.ALL,
                studioQueryFilter = "",
                freeOnly = true,
                inlineQuery = "",
                spectacleGenreFilter = "",
                spectacleCountryFilter = "",
            )
        }
        if (tab != CinemaFormatTab.COLLECTIONS) {
            selectCinemaTab(tab)
        }
        postMessage("Фильтры Кинозала сброшены")
    }

    private fun loadSpectaclesTabInternal() {
        cinemaLoadJob = viewModelScope.launch {
            val hideReg = settingsFlow.value.hideRegionalContent
            api.fetchAllSpectaclesCatalog(hideRegional = hideReg)
                .onSuccess { list ->
                    val genreCounts = list.flatMap { it.genres }.groupingBy { it }.eachCount()
                        .entries.sortedByDescending { it.value }.map { it.key }
                    val countries = list.map { it.compactCountriesLabel }
                        .flatMap { it.split(",") }
                        .map { it.trim() }
                        .filter { it.isNotBlank() }
                        .distinct()

                    val dynamicFacets = buildList {
                        if (genreCounts.isNotEmpty()) {
                            add(
                                CinemaFacetGroup(
                                    key = "genres",
                                    placeholder = "Все жанры сцены",
                                    options = listOf(CinemaFacetOption("Все жанры", "all", isSelected = true)) +
                                        genreCounts.map { g -> CinemaFacetOption(g, g, isSelected = false) },
                                ),
                            )
                        }
                        if (countries.isNotEmpty()) {
                            add(
                                CinemaFacetGroup(
                                    key = "country",
                                    placeholder = "Страна",
                                    options = listOf(CinemaFacetOption("Все страны", "all", isSelected = true)) +
                                        countries.map { c -> CinemaFacetOption(c, c, isSelected = false) },
                                ),
                            )
                        }
                    }
                    _cinemaState.update {
                        it.copy(
                            isLoading = false,
                            rawBrands = list,
                            totalServerCount = list.size,
                            facets = dynamicFacets,
                            hasMorePages = false,
                            nextPageUrl = null,
                            errorMessage = "",
                        )
                    }
                }
                .onFailure { err ->
                    _cinemaState.update {
                        it.copy(isLoading = false, errorMessage = err.message ?: "Не удалось загрузить спектакли")
                    }
                }
        }
    }

    private fun loadCinemaFacetUrlInternal(url: String, ensureMinDisplayed: Int = 16) {
        cinemaLoadJob?.cancel()
        cinemaLoadJob = viewModelScope.launch {
            val hideReg = settingsFlow.value.hideRegionalContent
            val freeOnly = _cinemaState.value.freeOnly
            api.fetchCinemaCatalogFilter(
                url = url,
                freeOnly = freeOnly,
                batchPages = 2,
                hideRegional = hideReg,
            ).onSuccess { page ->
                _cinemaState.update {
                    it.copy(
                        isLoading = false,
                        activeFilterUrl = page.currentUrl.ifBlank { url },
                        nextPageUrl = page.nextPageUrl,
                        hasMorePages = page.hasMorePages,
                        totalServerCount = page.totalCount,
                        facets = page.facets,
                        rawBrands = page.brands,
                        errorMessage = "",
                    )
                }
                topUpCinemaPagesIfSparse(minDisplayed = ensureMinDisplayed)
            }.onFailure { err ->
                _cinemaState.update {
                    it.copy(isLoading = false, errorMessage = err.message ?: "Не удалось загрузить раздел Кинозала")
                }
            }
        }
    }

    private fun topUpCinemaPagesIfSparse(minDisplayed: Int) {
        val snap = _cinemaState.value
        if (snap.isLoading || snap.isLoadingMore || !snap.hasMorePages || snap.nextPageUrl.isNullOrBlank()) return
        if (snap.displayedBrands().size >= minDisplayed) return

        viewModelScope.launch {
            var attempts = 0
            while (attempts < 2) {
                val cur = _cinemaState.value
                if (cur.isLoading || cur.isLoadingMore || !cur.hasMorePages || cur.nextPageUrl.isNullOrBlank()) break
                if (cur.displayedBrands().size >= minDisplayed) break
                _cinemaState.update { it.copy(isLoadingMore = true) }
                val hideReg = settingsFlow.value.hideRegionalContent
                val nextRes = api.fetchCinemaCatalogFilter(
                    url = cur.nextPageUrl!!,
                    freeOnly = cur.freeOnly,
                    batchPages = 2,
                    hideRegional = hideReg,
                ).getOrNull()
                if (nextRes == null) {
                    _cinemaState.update { it.copy(isLoadingMore = false) }
                    break
                }
                _cinemaState.update { st ->
                    st.copy(
                        isLoadingMore = false,
                        nextPageUrl = nextRes.nextPageUrl,
                        hasMorePages = nextRes.hasMorePages,
                        rawBrands = (st.rawBrands + nextRes.brands).distinctBy { it.brandId },
                    )
                }
                attempts++
            }
        }
    }

    fun loadMoreCinemaBrands() {
        val cur = _cinemaState.value
        if (cur.selectedTab == CinemaFormatTab.COLLECTIONS || cur.selectedTab == CinemaFormatTab.SPECTACLES) return
        if (cur.isLoading || cur.isLoadingMore || !cur.hasMorePages || cur.nextPageUrl.isNullOrBlank()) return

        _cinemaState.update { it.copy(isLoadingMore = true) }
        viewModelScope.launch {
            val hideReg = settingsFlow.value.hideRegionalContent
            api.fetchCinemaCatalogFilter(
                url = cur.nextPageUrl!!,
                freeOnly = cur.freeOnly,
                batchPages = 2,
                hideRegional = hideReg,
            ).onSuccess { nextPage ->
                _cinemaState.update { st ->
                    st.copy(
                        isLoadingMore = false,
                        nextPageUrl = nextPage.nextPageUrl,
                        hasMorePages = nextPage.hasMorePages,
                        rawBrands = (st.rawBrands + nextPage.brands).distinctBy { it.brandId },
                    )
                }
            }.onFailure {
                _cinemaState.update { it.copy(isLoadingMore = false) }
            }
        }
    }

    // --- Phonoteka («Фонотека»: Подборки • Аудиокниги • Радиоспектакли • Литература • Подкасты • Радиоциклы) ---

    fun loadPhonotekaCuratedShelves(forceReload: Boolean = false) {
        val cur = _phonotekaState.value
        if (!forceReload && cur.curatedShelves.isNotEmpty()) return
        if (cur.selectedTab == PhonotekaFormatTab.COLLECTIONS) {
            _phonotekaState.update { it.copy(isLoading = true, errorMessage = "") }
        }
        viewModelScope.launch {
            val hideReg = settingsFlow.value.hideRegionalContent
            api.fetchPhonotekaCuratedShelves(freeOnly = cur.freeOnly, hideRegional = hideReg)
                .onSuccess { shelves ->
                    _phonotekaState.update {
                        it.copy(
                            curatedShelves = shelves,
                            isLoading = if (it.selectedTab == PhonotekaFormatTab.COLLECTIONS) false else it.isLoading,
                            errorMessage = if (it.selectedTab == PhonotekaFormatTab.COLLECTIONS) "" else it.errorMessage,
                        )
                    }
                }
                .onFailure { err ->
                    if (_phonotekaState.value.selectedTab == PhonotekaFormatTab.COLLECTIONS) {
                        _phonotekaState.update {
                            it.copy(isLoading = false, errorMessage = err.message ?: "Ошибка загрузки подборок Фонотеки")
                        }
                    }
                }
        }
    }

    fun selectPhonotekaTab(
        tab: PhonotekaFormatTab,
        overrideFilterUrl: String? = null,
        overrideEra: PhonotekaEraPreset? = null,
        openedShelf: PhonotekaCuratedShelf? = null,
    ) {
        phonotekaLoadJob?.cancel()
        if (tab == PhonotekaFormatTab.COLLECTIONS) {
            _phonotekaState.update {
                it.copy(
                    selectedTab = PhonotekaFormatTab.COLLECTIONS,
                    openedCuratedShelf = null,
                    isFiltersExpanded = false,
                    errorMessage = "",
                )
            }
            loadPhonotekaCuratedShelves(forceReload = _phonotekaState.value.curatedShelves.isEmpty())
            return
        }

        val targetEra = overrideEra ?: PhonotekaEraPreset.ALL
        val baseUrl = overrideFilterUrl ?: tab.baseCatalogUrl.orEmpty()
        _phonotekaState.update {
            it.copy(
                selectedTab = tab,
                openedCuratedShelf = openedShelf,
                eraPreset = targetEra,
                stationFilter = PhonotekaStationFilter.ALL,
                chaptersFilter = PhonotekaChaptersFilter.ALL,
                narratorQueryFilter = "",
                activeFilterUrl = baseUrl,
                localGenreFilter = "",
                localCountryFilter = "",
                inlineQuery = "",
                rawBrands = openedShelf?.brands.orEmpty(),
                facets = emptyList(),
                nextPageUrl = null,
                hasMorePages = false,
                totalServerCount = openedShelf?.brands?.size ?: 0,
                isLoading = openedShelf?.id != "phono_great_actors",
                isLoadingMore = false,
                errorMessage = "",
            )
        }
        when {
            openedShelf?.id == "phono_great_actors" -> {
                populateLocalPhonotekaFacets(openedShelf.brands)
            }
            tab == PhonotekaFormatTab.RADIO_PLAYS -> loadPhonotekaRadioPlaysInternal()
            tab == PhonotekaFormatTab.RADIO_CYCLES -> loadPhonotekaRadioCyclesInternal(page = 1)
            else -> {
                val effectiveUrl = if (targetEra.preferUssrSlug && overrideFilterUrl == null && baseUrl == "/audiobooks") {
                    "/audiobooks?filter&country=su"
                } else {
                    baseUrl
                }
                loadPhonotekaFacetUrlInternal(effectiveUrl, ensureMinDisplayed = 20)
            }
        }
    }

    fun openPhonotekaShelf(shelf: PhonotekaCuratedShelf) {
        selectPhonotekaTab(
            tab = shelf.targetTab,
            overrideFilterUrl = shelf.targetFilterUrl,
            overrideEra = shelf.targetEra,
            openedShelf = shelf,
        )
    }

    fun closeOpenedPhonotekaShelf(): Boolean {
        if (_phonotekaState.value.openedCuratedShelf == null) return false
        selectPhonotekaTab(PhonotekaFormatTab.COLLECTIONS)
        return true
    }

    fun selectPhonotekaFacetOption(groupKey: String, option: CinemaFacetOption) {
        val cur = _phonotekaState.value
        if (cur.isLocalFacetTab) {
            when (groupKey) {
                "genres" -> _phonotekaState.update {
                    it.copy(localGenreFilter = if (option.url == "all") "" else option.name)
                }
                "country" -> _phonotekaState.update {
                    it.copy(localCountryFilter = if (option.url == "all") "" else option.name)
                }
            }
            return
        }
        val nextEra = if (groupKey == "year") PhonotekaEraPreset.ALL else cur.eraPreset
        _phonotekaState.update {
            it.copy(
                eraPreset = nextEra,
                activeFilterUrl = option.url,
                isLoading = true,
                rawBrands = emptyList(),
                errorMessage = "",
            )
        }
        loadPhonotekaFacetUrlInternal(option.url, ensureMinDisplayed = 16)
    }

    fun selectPhonotekaEraPreset(era: PhonotekaEraPreset) {
        val cur = _phonotekaState.value
        if (cur.selectedTab == PhonotekaFormatTab.COLLECTIONS) {
            selectPhonotekaTab(
                tab = PhonotekaFormatTab.AUDIOBOOKS,
                overrideFilterUrl = if (era.preferUssrSlug) "/audiobooks?filter&country=su" else "/audiobooks",
                overrideEra = era,
            )
            return
        }
        _phonotekaState.update { it.copy(eraPreset = era) }
        if (cur.isLocalFacetTab) return

        val countryGroup = cur.facets.firstOrNull { it.key == "country" }
        val ussrOption = countryGroup?.options?.firstOrNull { it.name.equals("СССР", ignoreCase = true) }
        val allCountriesOption = countryGroup?.options?.firstOrNull()
        val isUssrSelectedNow = countryGroup?.selectedOption?.name?.equals("СССР", ignoreCase = true) == true

        when {
            era.preferUssrSlug && ussrOption != null && !isUssrSelectedNow -> {
                _phonotekaState.update { it.copy(activeFilterUrl = ussrOption.url, isLoading = true, rawBrands = emptyList()) }
                loadPhonotekaFacetUrlInternal(ussrOption.url, ensureMinDisplayed = 16)
            }
            !era.preferUssrSlug && isUssrSelectedNow && allCountriesOption != null -> {
                _phonotekaState.update { it.copy(activeFilterUrl = allCountriesOption.url, isLoading = true, rawBrands = emptyList()) }
                loadPhonotekaFacetUrlInternal(allCountriesOption.url, ensureMinDisplayed = 16)
            }
            else -> topUpPhonotekaPagesIfSparse(minDisplayed = 16)
        }
    }

    fun selectPhonotekaStationFilter(filter: PhonotekaStationFilter) {
        val cur = _phonotekaState.value
        if (cur.selectedTab == PhonotekaFormatTab.COLLECTIONS) {
            _phonotekaState.update { it.copy(stationFilter = filter) }
            selectPhonotekaTab(PhonotekaFormatTab.AUDIOBOOKS)
            return
        }
        _phonotekaState.update { it.copy(stationFilter = filter) }
        if (filter != PhonotekaStationFilter.ALL) {
            topUpPhonotekaPagesIfSparse(minDisplayed = 14)
        }
    }

    fun selectPhonotekaChaptersFilter(filter: PhonotekaChaptersFilter) {
        _phonotekaState.update { it.copy(chaptersFilter = filter) }
        if (filter != PhonotekaChaptersFilter.ALL) {
            topUpPhonotekaPagesIfSparse(minDisplayed = 14)
        }
    }

    fun selectPhonotekaNarratorFilter(narratorTag: String) {
        val next = if (_phonotekaState.value.narratorQueryFilter.equals(narratorTag, ignoreCase = true)) "" else narratorTag
        _phonotekaState.update { it.copy(narratorQueryFilter = next) }
        if (next.isNotBlank()) {
            topUpPhonotekaPagesIfSparse(minDisplayed = 10)
        }
    }

    fun setPhonotekaFreeOnly(freeOnly: Boolean) {
        _phonotekaState.update { it.copy(freeOnly = freeOnly) }
        val cur = _phonotekaState.value
        when {
            cur.selectedTab == PhonotekaFormatTab.COLLECTIONS -> loadPhonotekaCuratedShelves(forceReload = true)
            cur.selectedTab == PhonotekaFormatTab.RADIO_PLAYS -> loadPhonotekaRadioPlaysInternal()
            cur.isLocalFacetTab -> Unit
            else -> {
                _phonotekaState.update { it.copy(isLoading = true, rawBrands = emptyList()) }
                loadPhonotekaFacetUrlInternal(cur.activeFilterUrl, ensureMinDisplayed = 16)
            }
        }
    }

    fun updatePhonotekaInlineQuery(query: String) {
        _phonotekaState.update { it.copy(inlineQuery = query) }
    }

    fun selectPhonotekaSortMode(mode: PhonotekaSortMode) {
        _phonotekaState.update { it.copy(sortMode = mode) }
    }

    fun cyclePhonotekaSortMode() {
        val cur = _phonotekaState.value
        if (cur.selectedTab == PhonotekaFormatTab.COLLECTIONS) {
            _phonotekaState.update { it.copy(sortMode = PhonotekaSortMode.YEAR_ASC) }
            selectPhonotekaTab(PhonotekaFormatTab.AUDIOBOOKS)
            postMessage("Фонотека • Сортировка: ${PhonotekaSortMode.YEAR_ASC.shortRu}")
            return
        }
        val all = PhonotekaSortMode.entries
        val next = all[(all.indexOf(cur.sortMode) + 1) % all.size]
        _phonotekaState.update { it.copy(sortMode = next) }
        postMessage("Сортировка Фонотеки: ${next.labelRu}")
    }

    fun cyclePhonotekaViewMode() {
        val cur = _phonotekaState.value
        if (cur.selectedTab == PhonotekaFormatTab.COLLECTIONS) {
            selectPhonotekaTab(PhonotekaFormatTab.AUDIOBOOKS)
            postMessage("Фонотека • Аудиокниги (${cur.viewMode.labelRu})")
            return
        }
        val next = if (cur.viewMode == CinemaViewMode.POSTER_GRID) {
            CinemaViewMode.DETAILED_LIST
        } else {
            CinemaViewMode.POSTER_GRID
        }
        _phonotekaState.update { it.copy(viewMode = next) }
        postMessage("Вид Фонотеки: ${next.labelRu}")
    }

    fun togglePhonotekaFiltersPanel() {
        val cur = _phonotekaState.value
        if (cur.selectedTab == PhonotekaFormatTab.COLLECTIONS) {
            _phonotekaState.update { it.copy(isFiltersExpanded = true) }
            selectPhonotekaTab(PhonotekaFormatTab.AUDIOBOOKS)
            return
        }
        _phonotekaState.update { it.copy(isFiltersExpanded = !it.isFiltersExpanded) }
    }

    fun resetPhonotekaFilters() {
        val cur = _phonotekaState.value
        val shelf = cur.openedCuratedShelf
        val tab = cur.selectedTab
        if (shelf != null) {
            openPhonotekaShelf(shelf)
            postMessage("Фильтры подборки Фонотеки сброшены")
            return
        }
        _phonotekaState.update {
            it.copy(
                eraPreset = PhonotekaEraPreset.ALL,
                stationFilter = PhonotekaStationFilter.ALL,
                chaptersFilter = PhonotekaChaptersFilter.ALL,
                narratorQueryFilter = "",
                freeOnly = true,
                inlineQuery = "",
                localGenreFilter = "",
                localCountryFilter = "",
            )
        }
        if (tab != PhonotekaFormatTab.COLLECTIONS) {
            selectPhonotekaTab(tab)
        }
        postMessage("Фильтры Фонотеки сброшены")
    }

    private fun populateLocalPhonotekaFacets(list: List<SmotrimBrandCard>, hasMore: Boolean = false, nextUrl: String? = null) {
        val genreCounts = list.flatMap { it.genres }.groupingBy { it }.eachCount()
            .entries.sortedByDescending { it.value }.map { it.key }
        val countries = list.map { it.compactCountriesLabel }
            .flatMap { it.split(",") }
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()

        val dynamicFacets = buildList {
            if (genreCounts.isNotEmpty()) {
                add(
                    CinemaFacetGroup(
                        key = "genres",
                        placeholder = "Все жанры",
                        options = listOf(CinemaFacetOption("Все жанры", "all", isSelected = true)) +
                            genreCounts.map { g -> CinemaFacetOption(g, g, isSelected = false) },
                    ),
                )
            }
            if (countries.isNotEmpty()) {
                add(
                    CinemaFacetGroup(
                        key = "country",
                        placeholder = "Страна / Фонд",
                        options = listOf(CinemaFacetOption("Все страны", "all", isSelected = true)) +
                            countries.map { c -> CinemaFacetOption(c, c, isSelected = false) },
                    ),
                )
            }
        }
        _phonotekaState.update {
            it.copy(
                isLoading = false,
                isLoadingMore = false,
                rawBrands = list,
                totalServerCount = list.size.coerceAtLeast(it.totalServerCount),
                facets = dynamicFacets,
                hasMorePages = hasMore,
                nextPageUrl = nextUrl,
                errorMessage = "",
            )
        }
    }

    private fun loadPhonotekaRadioPlaysInternal() {
        phonotekaLoadJob = viewModelScope.launch {
            val hideReg = settingsFlow.value.hideRegionalContent
            api.fetchAllAudioSpectaclesCatalog(freeOnly = _phonotekaState.value.freeOnly, hideRegional = hideReg)
                .onSuccess { list ->
                    populateLocalPhonotekaFacets(list)
                }
                .onFailure { err ->
                    _phonotekaState.update {
                        it.copy(isLoading = false, errorMessage = err.message ?: "Не удалось загрузить радиоспектакли")
                    }
                }
        }
    }

    private fun loadPhonotekaRadioCyclesInternal(page: Int) {
        phonotekaLoadJob = viewModelScope.launch {
            val hideReg = settingsFlow.value.hideRegionalContent
            api.fetchCatalogBrands(typeId = 5, page = page, first = 48, hideRegional = hideReg)
                .onSuccess { p ->
                    val merged = if (page <= 1) p.brands else (_phonotekaState.value.rawBrands + p.brands).distinctBy { it.brandId }
                    _phonotekaState.update { it.copy(totalServerCount = p.totalCount) }
                    populateLocalPhonotekaFacets(
                        list = merged,
                        hasMore = p.hasMorePages,
                        nextUrl = if (p.hasMorePages) "radio_page:${p.currentPage + 1}" else null,
                    )
                }
                .onFailure { err ->
                    _phonotekaState.update {
                        it.copy(
                            isLoading = false,
                            isLoadingMore = false,
                            errorMessage = if (it.rawBrands.isEmpty()) (err.message ?: "Не удалось загрузить радиоциклы") else "",
                        )
                    }
                }
        }
    }

    private fun loadPhonotekaFacetUrlInternal(url: String, ensureMinDisplayed: Int = 16) {
        phonotekaLoadJob?.cancel()
        phonotekaLoadJob = viewModelScope.launch {
            val hideReg = settingsFlow.value.hideRegionalContent
            val freeOnly = _phonotekaState.value.freeOnly
            api.fetchCinemaCatalogFilter(
                url = url,
                freeOnly = freeOnly,
                batchPages = 2,
                hideRegional = hideReg,
            ).onSuccess { page ->
                _phonotekaState.update {
                    it.copy(
                        isLoading = false,
                        activeFilterUrl = page.currentUrl.ifBlank { url },
                        nextPageUrl = page.nextPageUrl,
                        hasMorePages = page.hasMorePages,
                        totalServerCount = page.totalCount,
                        facets = page.facets,
                        rawBrands = page.brands,
                        errorMessage = "",
                    )
                }
                topUpPhonotekaPagesIfSparse(minDisplayed = ensureMinDisplayed)
            }.onFailure { err ->
                _phonotekaState.update {
                    it.copy(isLoading = false, errorMessage = err.message ?: "Не удалось загрузить раздел Фонотеки")
                }
            }
        }
    }

    private fun topUpPhonotekaPagesIfSparse(minDisplayed: Int) {
        val snap = _phonotekaState.value
        if (snap.isLocalFacetTab || snap.isLoading || snap.isLoadingMore || !snap.hasMorePages || snap.nextPageUrl.isNullOrBlank()) return
        if (snap.displayedBrands().size >= minDisplayed) return

        viewModelScope.launch {
            var attempts = 0
            while (attempts < 2) {
                val cur = _phonotekaState.value
                if (cur.isLocalFacetTab || cur.isLoading || cur.isLoadingMore || !cur.hasMorePages || cur.nextPageUrl.isNullOrBlank()) break
                if (cur.displayedBrands().size >= minDisplayed) break
                _phonotekaState.update { it.copy(isLoadingMore = true) }
                val hideReg = settingsFlow.value.hideRegionalContent
                val nextRes = api.fetchCinemaCatalogFilter(
                    url = cur.nextPageUrl!!,
                    freeOnly = cur.freeOnly,
                    batchPages = 2,
                    hideRegional = hideReg,
                ).getOrNull()
                if (nextRes == null) {
                    _phonotekaState.update { it.copy(isLoadingMore = false) }
                    break
                }
                _phonotekaState.update { st ->
                    st.copy(
                        isLoadingMore = false,
                        nextPageUrl = nextRes.nextPageUrl,
                        hasMorePages = nextRes.hasMorePages,
                        rawBrands = (st.rawBrands + nextRes.brands).distinctBy { it.brandId },
                    )
                }
                attempts++
            }
        }
    }

    fun loadMorePhonotekaBrands() {
        val cur = _phonotekaState.value
        if (cur.selectedTab == PhonotekaFormatTab.COLLECTIONS || cur.selectedTab == PhonotekaFormatTab.RADIO_PLAYS) return
        if (cur.isLoading || cur.isLoadingMore || !cur.hasMorePages || cur.nextPageUrl.isNullOrBlank()) return

        if (cur.selectedTab == PhonotekaFormatTab.RADIO_CYCLES && cur.nextPageUrl.startsWith("radio_page:")) {
            val nextPage = cur.nextPageUrl.removePrefix("radio_page:").toIntOrNull() ?: return
            _phonotekaState.update { it.copy(isLoadingMore = true) }
            loadPhonotekaRadioCyclesInternal(page = nextPage)
            return
        }

        _phonotekaState.update { it.copy(isLoadingMore = true) }
        viewModelScope.launch {
            val hideReg = settingsFlow.value.hideRegionalContent
            api.fetchCinemaCatalogFilter(
                url = cur.nextPageUrl!!,
                freeOnly = cur.freeOnly,
                batchPages = 2,
                hideRegional = hideReg,
            ).onSuccess { nextPage ->
                _phonotekaState.update { st ->
                    st.copy(
                        isLoadingMore = false,
                        nextPageUrl = nextPage.nextPageUrl,
                        hasMorePages = nextPage.hasMorePages,
                        rawBrands = (st.rawBrands + nextPage.brands).distinctBy { it.brandId },
                    )
                }
            }.onFailure {
                _phonotekaState.update { it.copy(isLoadingMore = false) }
            }
        }
    }

    // --- Live TV, Radio & 12-Day EPG Archive ---

    fun refreshChannelsList() {
        viewModelScope.launch {
            val includeReg = !settingsFlow.value.hideRegionalContent
            api.fetchChannelsCatalog(includeRegional = includeReg)
                .onSuccess { list ->
                    _tvState.update { it.copy(channels = list) }
                }
        }
    }

    fun selectChannelGroup(group: SmotrimChannelGroup) {
        _tvState.update { it.copy(channelGroup = group) }
    }

    fun selectChannelSubMode(mode: ChannelContentSubMode) {
        _tvState.update { it.copy(subMode = mode) }
    }

    fun selectLiveChannel(channelId: Int, forceReload: Boolean = false) {
        val cur = _tvState.value
        if (!forceReload && cur.selectedChannelId == channelId && cur.liveStream != null) return

        _tvState.update {
            it.copy(
                selectedChannelId = channelId,
                liveStream = null,
                epgDays = emptyList(),
                latestEpisodes = emptyList(),
                selectedDateIso = "",
                isLoadingLive = true,
                isLoadingEpg = true,
                errorMessage = "",
            )
        }
        viewModelScope.launch {
            settingsRepo.update { it.copy(lastSelectedChannelId = channelId) }
        }
        viewModelScope.launch {
            api.fetchLiveChannel(channelId)
                .onSuccess { stream ->
                    _tvState.update { it.copy(liveStream = stream, isLoadingLive = false) }
                }
                .onFailure { err ->
                    _tvState.update { it.copy(isLoadingLive = false, errorMessage = err.message ?: "Эфир недоступен") }
                }
        }
        viewModelScope.launch {
            api.fetchChannelScheduleAndLatest(channelId = channelId, daysBack = 10, totalDays = 12)
                .onSuccess { bundle ->
                    val days = bundle.epgDays
                    val latest = bundle.latestEpisodes
                    val todayIso = days.firstOrNull { it.isToday }?.dateIso ?: days.firstOrNull()?.dateIso.orEmpty()
                    _tvState.update { prev ->
                        val resolvedMode = when {
                            days.isEmpty() && latest.isNotEmpty() -> ChannelContentSubMode.LATEST_RECORDINGS
                            latest.isEmpty() -> ChannelContentSubMode.SCHEDULE
                            else -> prev.subMode
                        }
                        prev.copy(
                            epgDays = days,
                            latestEpisodes = latest,
                            subMode = resolvedMode,
                            selectedDateIso = todayIso,
                            isLoadingEpg = false,
                        )
                    }
                }
                .onFailure {
                    _tvState.update { it.copy(epgDays = emptyList(), latestEpisodes = emptyList(), isLoadingEpg = false) }
                }
        }
    }

    fun selectEpgDate(dateIso: String) {
        _tvState.update { it.copy(selectedDateIso = dateIso) }
    }

    fun updateEpgFilterQuery(q: String) {
        _tvState.update { it.copy(epgFilterQuery = q) }
    }

    // --- Brand Detail (Movie / Series / Show / Podcast) & Person Detail ---

    fun openBrandDetail(brandId: Int, fallbackCard: SmotrimBrandCard? = null) {
        if (brandId <= 0) return
        val initialOrder = if (fallbackCard?.isAudioBookOrPlay == true) {
            EpisodeSortOrder.CHRONOLOGICAL_ASC
        } else {
            EpisodeSortOrder.NEWEST_FIRST
        }
        val newEntry = BrandDetailUiState(
            brandId = brandId,
            fallbackCard = fallbackCard,
            episodeSortOrder = initialOrder,
            isLoadingDetail = true,
            isLoadingEpisodes = true,
        )
        _brandDetailStack.update { (it + newEntry).takeLast(5) }

        viewModelScope.launch {
            val hideReg = settingsFlow.value.hideRegionalContent
            val detailRes = api.fetchBrandDetail(brandId, hideRegional = hideReg)
            val detail = detailRes.getOrNull()
            val firstSeasonId = detail?.seasons?.firstOrNull()?.seasonId
            val resolvedOrder = if (detail?.card?.isAudioBookOrPlay == true || fallbackCard?.isAudioBookOrPlay == true) {
                EpisodeSortOrder.CHRONOLOGICAL_ASC
            } else {
                EpisodeSortOrder.NEWEST_FIRST
            }

            updateTopBrandDetail(brandId) { st ->
                st.copy(
                    detail = detail,
                    selectedSeasonId = firstSeasonId,
                    episodeSortOrder = resolvedOrder,
                    isLoadingDetail = false,
                    errorMessage = detailRes.exceptionOrNull()?.message.orEmpty(),
                )
            }
            loadBrandEpisodesInternal(
                brandId = brandId,
                seasonId = firstSeasonId,
                searchTitle = "",
                page = 1,
                sortOrder = resolvedOrder,
            )
        }
    }

    fun toggleBrandEpisodeSortOrder() {
        val top = _brandDetailStack.value.lastOrNull() ?: return
        val nextOrder = if (top.episodeSortOrder == EpisodeSortOrder.CHRONOLOGICAL_ASC) {
            EpisodeSortOrder.NEWEST_FIRST
        } else {
            EpisodeSortOrder.CHRONOLOGICAL_ASC
        }
        updateTopBrandDetail(top.brandId) {
            it.copy(episodeSortOrder = nextOrder, episodes = emptyList(), isLoadingEpisodes = true)
        }
        viewModelScope.launch {
            loadBrandEpisodesInternal(
                brandId = top.brandId,
                seasonId = top.selectedSeasonId,
                searchTitle = top.episodeSearchQuery,
                page = 1,
                sortOrder = nextOrder,
            )
        }
    }

    fun selectBrandSeason(seasonId: Int?) {
        val top = _brandDetailStack.value.lastOrNull() ?: return
        if (top.selectedSeasonId == seasonId) return
        updateTopBrandDetail(top.brandId) {
            it.copy(selectedSeasonId = seasonId, episodes = emptyList(), isLoadingEpisodes = true)
        }
        viewModelScope.launch {
            loadBrandEpisodesInternal(top.brandId, seasonId, top.episodeSearchQuery, page = 1, sortOrder = top.episodeSortOrder)
        }
    }

    fun updateBrandEpisodeSearch(query: String) {
        val top = _brandDetailStack.value.lastOrNull() ?: return
        updateTopBrandDetail(top.brandId) { it.copy(episodeSearchQuery = query) }
        episodeSearchJob?.cancel()
        episodeSearchJob = viewModelScope.launch {
            delay(380L)
            updateTopBrandDetail(top.brandId) { it.copy(isLoadingEpisodes = true) }
            loadBrandEpisodesInternal(top.brandId, top.selectedSeasonId, query, page = 1, sortOrder = top.episodeSortOrder)
        }
    }

    fun loadMoreBrandEpisodes() {
        val top = _brandDetailStack.value.lastOrNull() ?: return
        if (top.isLoadingEpisodes || !top.hasMoreEpisodes) return
        val nextPage = top.currentPage + 1
        updateTopBrandDetail(top.brandId) { it.copy(isLoadingEpisodes = true) }
        viewModelScope.launch {
            loadBrandEpisodesInternal(top.brandId, top.selectedSeasonId, top.episodeSearchQuery, page = nextPage, sortOrder = top.episodeSortOrder)
        }
    }

    private suspend fun loadBrandEpisodesInternal(
        brandId: Int,
        seasonId: Int?,
        searchTitle: String,
        page: Int,
        sortOrder: EpisodeSortOrder = EpisodeSortOrder.NEWEST_FIRST,
    ) {
        api.fetchBrandEpisodes(
            brandId = brandId,
            seasonId = seasonId,
            searchTitle = searchTitle,
            page = page,
            first = 50,
            ascendingOrder = sortOrder == EpisodeSortOrder.CHRONOLOGICAL_ASC,
        ).onSuccess { epPage ->
            updateTopBrandDetail(brandId) { st ->
                val rawMerged = if (page <= 1) {
                    epPage.episodes
                } else {
                    (st.episodes + epPage.episodes).distinctBy { it.episodeId }
                }
                val isBookOrPlay = st.detail?.card?.isAudioBookOrPlay == true || st.fallbackCard?.isAudioBookOrPlay == true
                val sortedMerged = sortBrandEpisodesDeterministically(
                    episodes = rawMerged,
                    sortOrder = sortOrder,
                    isAudioBookOrPlay = isBookOrPlay,
                )
                st.copy(
                    episodes = sortedMerged,
                    currentPage = epPage.currentPage,
                    hasMoreEpisodes = epPage.hasMorePages,
                    totalEpisodes = epPage.totalCount,
                    isLoadingEpisodes = false,
                )
            }
        }.onFailure { err ->
            updateTopBrandDetail(brandId) { st ->
                st.copy(
                    isLoadingEpisodes = false,
                    errorMessage = if (st.episodes.isEmpty()) (err.message ?: "Ошибка загрузки выпусков") else st.errorMessage,
                )
            }
        }
    }

    private fun updateTopBrandDetail(brandId: Int, transform: (BrandDetailUiState) -> BrandDetailUiState) {
        _brandDetailStack.update { stack ->
            stack.map { if (it.brandId == brandId) transform(it) else it }
        }
    }

    companion object {
        /**
         * Deterministically orders brand episodes / chapters:
         * - When Smotrim batch-imported all parts of an audiobook/series with the same timestamp (e.g. "Метель", 2020-03-20T00:01),
         *   Postgres `ORDER BY air_date ASC` returns arbitrary order (`[1, 2, 4, 3]`) and CMS `number` can be scrambled.
         * - Parsing explicit title sequence numbers ("Первая серия" .. "Четвертая серия", "Часть 1-я" .. "Часть 7-я")
         *   + `audioPublicId / vodPublicId` tie-breaking guarantees strict `1 -> 2 -> 3 -> 4` ordering!
         */
        internal fun sortBrandEpisodesDeterministically(
            episodes: List<SmotrimEpisodeCard>,
            sortOrder: EpisodeSortOrder,
            isAudioBookOrPlay: Boolean,
        ): List<SmotrimEpisodeCard> {
            if (episodes.size <= 1) return episodes
            val titleNums = episodes.map { it.extractTitleSequenceNumber() }
            val nonNullTitleNums = titleNums.filterNotNull()
            val hasUniqueExplicitTitleOrder = isAudioBookOrPlay &&
                nonNullTitleNums.size >= (episodes.size + 1) / 2 &&
                nonNullTitleNums.distinct().size == nonNullTitleNums.size

            return when (sortOrder) {
                EpisodeSortOrder.CHRONOLOGICAL_ASC -> {
                    if (hasUniqueExplicitTitleOrder) {
                        episodes.sortedWith(
                            compareBy<SmotrimEpisodeCard> { it.extractTitleSequenceNumber() ?: Int.MAX_VALUE }
                                .thenBy { SmotrimPlatformRepository.parseSmotrimIsoToEpochMs(it.airDateRaw) }
                                .thenBy { it.audioPublicId ?: it.vodPublicId ?: it.episodeId },
                        )
                    } else {
                        episodes.sortedWith(
                            compareBy<SmotrimEpisodeCard> { it.airDateRaw.take(10) }
                                .thenBy { it.extractTitleSequenceNumber() ?: Int.MAX_VALUE }
                                .thenBy { SmotrimPlatformRepository.parseSmotrimIsoToEpochMs(it.airDateRaw) }
                                .thenBy { it.audioPublicId ?: it.vodPublicId ?: it.episodeId },
                        )
                    }
                }
                EpisodeSortOrder.NEWEST_FIRST -> {
                    if (hasUniqueExplicitTitleOrder) {
                        episodes.sortedWith(
                            compareByDescending<SmotrimEpisodeCard> { it.extractTitleSequenceNumber() ?: -1 }
                                .thenByDescending { SmotrimPlatformRepository.parseSmotrimIsoToEpochMs(it.airDateRaw) }
                                .thenByDescending { it.audioPublicId ?: it.vodPublicId ?: it.episodeId },
                        )
                    } else {
                        episodes.sortedWith(
                            compareByDescending<SmotrimEpisodeCard> { it.airDateRaw.take(10) }
                                .thenByDescending { SmotrimPlatformRepository.parseSmotrimIsoToEpochMs(it.airDateRaw) }
                                .thenByDescending { it.extractTitleSequenceNumber() ?: -1 }
                                .thenByDescending { it.audioPublicId ?: it.vodPublicId ?: it.episodeId },
                        )
                    }
                }
            }
        }
    }

    fun popBrandDetail(): Boolean {
        if (_brandDetailStack.value.isEmpty()) return false
        _brandDetailStack.update { it.dropLast(1) }
        return true
    }

    fun closeAllOverlays() {
        _personDetailState.value = null
        _brandDetailStack.value = emptyList()
    }

    fun openPersonDetail(personId: Int, preview: SmotrimPersonCard? = null) {
        if (personId <= 0) return
        _personDetailState.value = PersonDetailUiState(
            personId = personId,
            person = preview,
            isLoading = true,
        )
        viewModelScope.launch {
            val hideReg = settingsFlow.value.hideRegionalContent
            api.fetchPersonDetail(personId, hideRegional = hideReg)
                .onSuccess { full ->
                    _personDetailState.value = PersonDetailUiState(personId = personId, person = full, isLoading = false)
                }
                .onFailure { err ->
                    _personDetailState.update {
                        it?.copy(isLoading = false, errorMessage = err.message ?: "Не удалось загрузить персону")
                    }
                }
        }
    }

    fun closePersonDetail(): Boolean {
        if (_personDetailState.value == null) return false
        _personDetailState.value = null
        return true
    }

    // --- Playback Orchestration (ExoPlayer / ViMu / Dune HD / Windows 11 Players) ---

    fun playLiveChannel(
        channelId: Int = _tvState.value.selectedChannelId,
        forceExternal: Boolean = false,
    ) {
        viewModelScope.launch {
            val live = (_tvState.value.liveStream?.takeIf { it.channelId == channelId })
                ?: api.fetchLiveChannel(channelId).getOrElse { err ->
                    postMessage(err.message ?: "Прямой эфир недоступен")
                    return@launch
                }
            val streamUrl = live.preferredStreamUrl
            if (streamUrl.isBlank()) {
                postMessage("Поток канала «${live.title}» временно недоступен")
                return@launch
            }
            val item = PlayableMediaItem(
                workId = "live_channel:${live.channelId}",
                title = live.title,
                subtitle = live.currentProgramName.ifBlank { if (live.isAudio) "Прямой радиоэфир" else "Прямой эфир HD" },
                streamUrl = streamUrl,
                directMp4OrMp3Url = streamUrl,
                posterUrl = live.splashUrl,
                isLive = true,
                isAudio = live.isAudio,
                httpHeaders = SmotrimPlatformRepository.SMOTRIM_HTTP_HEADERS,
            )
            dispatchPlaybackSession(PlaybackSession(listOf(item), 0), forceExternal = forceExternal)
        }
    }

    fun playVideoVod(
        publicId: Long,
        fallbackTitle: String = "",
        fallbackSubtitle: String = "",
        posterUrl: String? = null,
        brandId: Int? = null,
        forceRestart: Boolean = false,
        forceExternal: Boolean = false,
        preferHls: Boolean = false,
        playerOverride: PlayerPreferenceMode? = null,
    ) {
        if (publicId <= 0L) return
        viewModelScope.launch {
            // Check if already downloaded locally!
            val localCompleted = downloadsFlow.value.firstOrNull {
                !it.isAudio && it.publicId == publicId && it.status == LocalDownloadStatus.COMPLETED && File(it.filePath).isFile
            }
            if (localCompleted != null && !preferHls) {
                playLocalDownload(localCompleted, forceRestart = forceRestart, forceExternal = forceExternal)
                return@launch
            }

            val vod = api.fetchVodStreams(publicId).getOrElse { err ->
                postMessage(err.message ?: "Выпуск недоступен")
                return@launch
            }
            val settings = settingsFlow.value
            val workId = buildSmotrimVideoWorkId(publicId)
            val savedMs = if (forceRestart) 0L else userDb.getSavedPositionMs(workId)
            val directUrl = if (preferHls) {
                vod.preferredExoPlayerUrl()
            } else {
                vod.preferredDirectOrHls(settings.preferredStreamQuality.maxHeight)
            }
            val exoUrl = if (preferHls) vod.preferredExoPlayerUrl() else vod.preferredExoPlayerUrl().ifBlank { directUrl }
            val item = PlayableMediaItem(
                workId = workId,
                title = fallbackTitle.ifBlank { vod.displayTitle },
                subtitle = fallbackSubtitle.ifBlank { vod.brandTitle },
                streamUrl = exoUrl,
                directMp4OrMp3Url = directUrl,
                posterUrl = posterUrl ?: vod.splashUrl ?: vod.brandPosterUrl,
                isLive = false,
                isAudio = false,
                startPositionMs = savedMs,
                durationSec = vod.durationSec,
                brandId = brandId ?: vod.brandId,
                httpHeaders = SmotrimPlatformRepository.SMOTRIM_HTTP_HEADERS,
            )
            dispatchPlaybackSession(
                session = PlaybackSession(listOf(item), 0),
                forceExternal = forceExternal,
                playerOverride = playerOverride,
            )
        }
    }

    fun playAudioVod(
        publicId: Long,
        directFallbackUrl: String = "",
        fallbackTitle: String = "",
        fallbackSubtitle: String = "",
        posterUrl: String? = null,
        brandId: Int? = null,
        forceRestart: Boolean = false,
        forceExternal: Boolean = false,
    ) {
        viewModelScope.launch {
            val localCompleted = downloadsFlow.value.firstOrNull {
                it.isAudio && it.publicId == publicId && it.status == LocalDownloadStatus.COMPLETED && File(it.filePath).isFile
            }
            if (localCompleted != null) {
                playLocalDownload(localCompleted, forceRestart = forceRestart, forceExternal = forceExternal)
                return@launch
            }

            val vod = if (publicId > 0L) api.fetchAudioStreams(publicId).getOrNull() else null
            val streamUrl = vod?.preferredExoPlayerUrl()?.takeIf { it.isNotBlank() } ?: directFallbackUrl
            if (streamUrl.isBlank()) {
                postMessage("Аудиопоток недоступен")
                return@launch
            }
            val workId = if (publicId > 0L) buildSmotrimAudioWorkId(publicId) else "smotrim_audio_url:${streamUrl.hashCode()}"
            val savedMs = if (forceRestart) 0L else userDb.getSavedPositionMs(workId)
            val item = PlayableMediaItem(
                workId = workId,
                title = fallbackTitle.ifBlank { vod?.displayTitle ?: "Аудиовыпуск" },
                subtitle = fallbackSubtitle.ifBlank { vod?.brandTitle.orEmpty() },
                streamUrl = streamUrl,
                directMp4OrMp3Url = streamUrl,
                posterUrl = posterUrl ?: vod?.splashUrl ?: vod?.brandPosterUrl,
                isLive = false,
                isAudio = true,
                startPositionMs = savedMs,
                durationSec = vod?.durationSec ?: 0,
                brandId = brandId ?: vod?.brandId,
                httpHeaders = SmotrimPlatformRepository.SMOTRIM_HTTP_HEADERS,
            )
            dispatchPlaybackSession(PlaybackSession(listOf(item), 0), forceExternal = forceExternal)
        }
    }

    /**
     * Plays an episode from inside a Brand Detail screen:
     * If the project has multiple audio chapters (`hasAudioVod` && `!hasVideoVod`), builds a continuous multi-chapter
     * `PlaybackSession` across all chapters in the current order (substituting local saved `.mp3` files when available!),
     * so Chapter 1 transitions smoothly to Chapter 2 -> Chapter N without manual clicks!
     */
    fun playBrandEpisodeInContext(episode: SmotrimEpisodeCard) {
        val top = _brandDetailStack.value.lastOrNull()
        val audioChapters = top?.episodes?.filter { !it.hasVideoVod && it.hasAudioVod }.orEmpty()
        if (top != null && !episode.hasVideoVod && episode.hasAudioVod && audioChapters.size > 1) {
            viewModelScope.launch {
                val brandPoster = top.detail?.card?.bestImageUrl ?: top.fallbackCard?.bestImageUrl
                val brandTitle = top.detail?.card?.title ?: top.fallbackCard?.title.orEmpty()
                val localByPublicId = downloadsFlow.value
                    .filter { it.isAudio && it.status == LocalDownloadStatus.COMPLETED && File(it.filePath).isFile }
                    .associateBy { it.publicId }

                val items = mutableListOf<PlayableMediaItem>()
                var startIdx = 0
                for (ch in audioChapters) {
                    val pid = ch.audioPublicId ?: 0L
                    val localRec = if (pid > 0L) localByPublicId[pid] else null
                    val resolvedStream = when {
                        localRec != null -> File(localRec.filePath).toURI().toString()
                        ch.directAudioUrl.isNotBlank() -> ch.directAudioUrl
                        pid > 0L -> api.fetchAudioStreams(pid).getOrNull()?.preferredExoPlayerUrl().orEmpty()
                        else -> ""
                    }
                    if (resolvedStream.isBlank()) continue
                    val workId = if (pid > 0L) buildSmotrimAudioWorkId(pid) else "smotrim_audio_url:${resolvedStream.hashCode()}"
                    val isStartTarget = ch.episodeId == episode.episodeId
                    if (isStartTarget) startIdx = items.size
                    val savedMs = if (isStartTarget) userDb.getSavedPositionMs(workId) else 0L
                    items.add(
                        PlayableMediaItem(
                            workId = workId,
                            title = ch.concisePlaybackTitle(brandTitle),
                            subtitle = if (localRec != null) "Сохранено • MP3 • $brandTitle" else brandTitle,
                            streamUrl = resolvedStream,
                            directMp4OrMp3Url = if (localRec != null) localRec.filePath else resolvedStream,
                            posterUrl = ch.imageUrl ?: brandPoster,
                            isLive = false,
                            isAudio = true,
                            isLocalFile = localRec != null,
                            startPositionMs = savedMs,
                            durationSec = ch.durationSec,
                            brandId = top.brandId,
                            httpHeaders = if (localRec != null) emptyMap() else SmotrimPlatformRepository.SMOTRIM_HTTP_HEADERS,
                        ),
                    )
                }
                if (items.isNotEmpty()) {
                    dispatchPlaybackSession(PlaybackSession(items, startIdx.coerceIn(0, items.lastIndex)))
                } else {
                    playEpisodeCard(episode)
                }
            }
            return
        }
        playEpisodeCard(episode)
    }

    /**
     * Enqueues ALL audio chapters of the currently opened audiobook / radio play / podcast into the local MP3 download queue,
     * automatically paging chronologically (`Chapter 1 -> Chapter N`, up to 180 chapters) and numbering filenames (`01 - ...`).
     */
    fun downloadAllBrandAudioChapters() {
        val top = _brandDetailStack.value.lastOrNull() ?: return
        if (top.isBatchDownloadingAll) return
        val brandId = top.brandId
        val card = top.detail?.card ?: top.fallbackCard
        val brandTitle = card?.title.orEmpty()
        val brandPoster = card?.bestImageUrl

        updateTopBrandDetail(brandId) { it.copy(isBatchDownloadingAll = true) }
        viewModelScope.launch {
            val allChapters = mutableListOf<SmotrimEpisodeCard>()
            var page = 1
            var hasMore = true
            while (hasMore && page <= 4 && allChapters.size < 180) {
                val res = api.fetchBrandEpisodes(
                    brandId = brandId,
                    seasonId = top.selectedSeasonId,
                    searchTitle = "",
                    page = page,
                    first = 50,
                    ascendingOrder = true,
                ).getOrNull() ?: break
                allChapters.addAll(res.episodes.filter { it.hasAudioVod })
                hasMore = res.hasMorePages
                page++
            }
            val uniqueAudio = sortBrandEpisodesDeterministically(
                episodes = allChapters.distinctBy { it.audioPublicId ?: it.episodeId },
                sortOrder = EpisodeSortOrder.CHRONOLOGICAL_ASC,
                isAudioBookOrPlay = card?.isAudioBookOrPlay == true,
            )
            if (uniqueAudio.isEmpty()) {
                updateTopBrandDetail(brandId) { it.copy(isBatchDownloadingAll = false) }
                postMessage("Доступные для сохранения MP3-главы не найдены")
                return@launch
            }

            val padWidth = if (uniqueAudio.size >= 100) 3 else 2
            var enqueuedCount = 0
            uniqueAudio.forEachIndexed { idx, ep ->
                val pid = ep.audioPublicId ?: 0L
                val directUrl = ep.directAudioUrl.ifBlank {
                    if (pid > 0L) api.fetchAudioStreams(pid).getOrNull()?.preferredExoPlayerUrl().orEmpty() else ""
                }
                if (directUrl.isNotBlank()) {
                    val cleanEp = ep.cleanLocalTitle(brandTitle).ifBlank { "Часть ${idx + 1}" }
                    val numberedTitle = if (uniqueAudio.size > 1 && !cleanEp.first().isDigit()) {
                        "${(idx + 1).toString().padStart(padWidth, '0')} - $cleanEp"
                    } else {
                        cleanEp
                    }
                    val vod = SmotrimVodStreams(
                        publicId = if (pid > 0L) pid else directUrl.hashCode().toLong().let { if (it < 0) -it else it },
                        isAudioOnly = true,
                        durationSec = ep.durationSec,
                        brandId = brandId,
                        brandTitle = brandTitle,
                        episodeTitle = numberedTitle,
                        mp3Url = directUrl,
                        allowLocalDownload = true,
                    )
                    val link = SmotrimDirectMediaLink(quality = 0, name = "MP3", url = directUrl, isAudio = true)
                    downloadManager.enqueueDownload(vod, link, numberedTitle, ep.imageUrl ?: brandPoster)
                    enqueuedCount++
                }
            }
            updateTopBrandDetail(brandId) { it.copy(isBatchDownloadingAll = false) }
            postMessage("Добавлено в очередь сохранения: $enqueuedCount гл. (MP3) → «$brandTitle»")
        }
    }

    fun playEpisodeCard(
        episode: SmotrimEpisodeCard,
        forceRestart: Boolean = false,
        forceExternal: Boolean = false,
    ) {
        when {
            episode.hasVideoVod -> playVideoVod(
                publicId = episode.vodPublicId!!,
                fallbackTitle = episode.concisePlaybackTitle(),
                fallbackSubtitle = episode.brandTitle.ifBlank { episode.airDateFormatted },
                posterUrl = episode.imageUrl,
                brandId = episode.brandId,
                forceRestart = forceRestart,
                forceExternal = forceExternal,
            )
            episode.hasAudioVod -> playAudioVod(
                publicId = episode.audioPublicId ?: 0L,
                directFallbackUrl = episode.directAudioUrl,
                fallbackTitle = episode.concisePlaybackTitle(),
                fallbackSubtitle = episode.brandTitle.ifBlank { episode.airDateFormatted },
                posterUrl = episode.imageUrl,
                brandId = episode.brandId,
                forceRestart = forceRestart,
                forceExternal = forceExternal,
            )
            else -> postMessage("У этого выпуска нет доступного видео или аудиопотока")
        }
    }

    fun playPlotCard(plot: SmotrimPlotCard, forceExternal: Boolean = false) {
        val pid = plot.vodPublicId ?: return
        playVideoVod(
            publicId = pid,
            fallbackTitle = plot.displayFullTitle,
            fallbackSubtitle = plot.airDateFormatted.ifBlank { plot.brandTitle },
            posterUrl = plot.imageUrl,
            brandId = plot.brandId,
            forceExternal = forceExternal,
        )
    }

    fun playLocalDownload(
        record: LocalDownloadRecord,
        forceRestart: Boolean = false,
        forceExternal: Boolean = false,
    ) {
        val file = File(record.filePath)
        val uriStr = when {
            file.isFile -> file.toURI().toString()
            record.safUriString.isNotBlank() -> record.safUriString
            else -> {
                postMessage("Локальный файл не найден на носителе")
                return
            }
        }
        val workId = record.watchWorkId
        val savedMs = if (forceRestart) 0L else userDb.getSavedPositionMs(workId)
        val settings = settingsFlow.value
        val activeTarget = settings.resolvedActivePlaybackTarget()

        // If playback target is Dune HD, stream local saved file over LAN HTTP server!
        if (activeTarget.isDune && activeTarget.duneProfile != null && file.isFile) {
            val lanUrl = container.localStreamServer.buildLanUrlForFile(file)
            if (lanUrl != null) {
                launchOnDune(
                    profile = activeTarget.duneProfile,
                    mediaUrl = lanUrl,
                    workId = workId,
                    title = record.displayTitle,
                    posterUrl = record.imageUrl,
                    brandId = record.brandId,
                    isAudio = record.isAudio,
                    startPositionSec = (savedMs / 1000L).toInt(),
                )
                return
            }
        }

        val item = PlayableMediaItem(
            workId = workId,
            title = record.displayTitle,
            subtitle = "Сохранено • ${record.qualityLabel}",
            streamUrl = uriStr,
            directMp4OrMp3Url = if (file.isFile) file.absolutePath else uriStr,
            posterUrl = record.imageUrl,
            isLive = false,
            isAudio = record.isAudio,
            isLocalFile = true,
            startPositionMs = savedMs,
            durationSec = record.durationSec,
            brandId = record.brandId,
        )
        dispatchPlaybackSession(PlaybackSession(listOf(item), 0), forceExternal = forceExternal)
    }

    fun resumeFromWatchHistory(record: WatchProgressRecord, forceRestart: Boolean = false) {
        parseSmotrimVideoPublicId(record.workId)?.let { pid ->
            playVideoVod(
                publicId = pid,
                fallbackTitle = record.title,
                fallbackSubtitle = record.subtitle,
                posterUrl = record.posterUrl,
                brandId = record.brandId,
                forceRestart = forceRestart,
            )
            return
        }
        parseSmotrimAudioPublicId(record.workId)?.let { pid ->
            playAudioVod(
                publicId = pid,
                fallbackTitle = record.title,
                fallbackSubtitle = record.subtitle,
                posterUrl = record.posterUrl,
                brandId = record.brandId,
                forceRestart = forceRestart,
            )
            return
        }
        if (record.brandId != null && record.brandId > 0) {
            openBrandDetail(record.brandId)
        }
    }

    fun requestDownloadFromHistory(record: WatchProgressRecord) {
        parseSmotrimVideoPublicId(record.workId)?.let { pid ->
            requestDownloadVideo(
                publicId = pid,
                customTitle = record.title,
                customImageUrl = record.posterUrl,
            )
            return
        }
        parseSmotrimAudioPublicId(record.workId)?.let { pid ->
            requestDownloadAudio(
                publicId = pid,
                brandId = record.brandId,
                episodeTitle = record.title,
                imageUrl = record.posterUrl,
                durationSec = (record.durationMs / 1000L).toInt(),
            )
            return
        }
        postMessage("Для этой записи прямая загрузка на носитель недоступна")
    }

    fun markHistoryItemCompleted(record: WatchProgressRecord) {
        viewModelScope.launch {
            userDb.markWatchHistoryCompleted(record)
            postMessage("Отмечено как досмотренное: ${record.title}")
        }
    }

    fun deleteHistoryRange(startMs: Long, endMs: Long, periodTitle: String) {
        viewModelScope.launch {
            val count = userDb.deleteWatchHistoryRange(startMs, endMs)
            postMessage("Очищено записей за период «$periodTitle»: $count")
        }
    }

    fun deleteHistoryOlderThan(cutoffMs: Long) {
        viewModelScope.launch {
            val count = userDb.deleteWatchHistoryOlderThan(cutoffMs)
            postMessage("Удалено записей старше 3 месяцев: $count")
        }
    }

    private fun dispatchPlaybackSession(
        session: PlaybackSession,
        forceExternal: Boolean = false,
        playerOverride: PlayerPreferenceMode? = null,
    ) {
        val first = session.items.getOrNull(session.initialIndex) ?: return
        val settings = settingsFlow.value
        val activeTarget = settings.resolvedActivePlaybackTarget()

        if (!forceExternal && activeTarget.isDune && activeTarget.duneProfile != null && !first.isLocalFile) {
            val duneUrl = first.directMp4OrMp3Url.ifBlank { first.streamUrl }
            launchOnDune(
                profile = activeTarget.duneProfile,
                mediaUrl = duneUrl,
                workId = first.workId,
                title = first.title,
                posterUrl = first.posterUrl,
                brandId = first.brandId,
                isAudio = first.isAudio,
                startPositionSec = if (first.isLive) 0 else (first.startPositionMs / 1000L).toInt(),
            )
            return
        }

        val mode = playerOverride ?: if (forceExternal) PlayerPreferenceMode.EXTERNAL else settings.playerMode
        when (mode) {
            PlayerPreferenceMode.BUILT_IN -> {
                _playbackCommands.tryEmit(PlaybackLaunchCommand.BuiltInPlayer(session))
            }
            PlayerPreferenceMode.VIMU -> {
                _playbackCommands.tryEmit(
                    PlaybackLaunchCommand.ExternalPlayer(
                        session = session,
                        forceVimu = true,
                        preferredDesktopPlayerId = settings.preferredExternalPlayerId,
                    ),
                )
            }
            PlayerPreferenceMode.EXTERNAL -> {
                _playbackCommands.tryEmit(
                    PlaybackLaunchCommand.ExternalPlayer(
                        session = session,
                        forceVimu = false,
                        preferredDesktopPlayerId = settings.preferredExternalPlayerId,
                    ),
                )
            }
            PlayerPreferenceMode.AUTO -> {
                _playbackCommands.tryEmit(
                    PlaybackLaunchCommand.BuiltInPlayer(session),
                )
            }
        }
    }

    fun savePlaybackProgress(
        item: PlayableMediaItem,
        positionMs: Long,
        durationMs: Long,
    ) {
        if (item.isLive || positionMs < 2_000L) return
        viewModelScope.launch {
            userDb.upsertWatchProgress(
                WatchProgressRecord(
                    workId = item.workId,
                    title = item.title,
                    subtitle = item.subtitle,
                    posterUrl = item.posterUrl,
                    brandId = item.brandId,
                    positionMs = positionMs,
                    durationMs = durationMs.coerceAtLeast(item.durationSec * 1000L),
                    isAudio = item.isAudio,
                    updatedAtMs = System.currentTimeMillis(),
                ),
            )
        }
    }

    // --- Dune HD Control ---

    private fun launchOnDune(
        profile: DunePlayerProfile,
        mediaUrl: String,
        workId: String,
        title: String,
        posterUrl: String?,
        brandId: Int?,
        isAudio: Boolean,
        startPositionSec: Int,
    ) {
        viewModelScope.launch {
            postMessage("Запуск на ${profile.name}…")
            duneClient.launchMediaUrl(
                profile = profile,
                mediaUrl = mediaUrl,
                caption = title,
                startPositionSec = startPositionSec,
            ).onSuccess { st ->
                _activeDuneSession.value = ActiveDuneSessionState(profile, workId, title, st)
                startDuneStatusPoller(profile, workId, title, posterUrl, brandId, isAudio)
            }.onFailure { err ->
                postMessage(err.message ?: "Не удалось отправить поток на Dune HD")
            }
        }
    }

    private fun startDuneStatusPoller(
        profile: DunePlayerProfile,
        workId: String,
        title: String,
        posterUrl: String?,
        brandId: Int?,
        isAudio: Boolean,
    ) {
        dunePollJob?.cancel()
        dunePollJob = viewModelScope.launch {
            while (true) {
                delay(4_000L)
                val st = duneClient.getStatus(profile)
                if (!st.isOnline) break
                _activeDuneSession.value = ActiveDuneSessionState(profile, workId, title, st)
                if (st.positionSec > 3 && !workId.startsWith("live_channel:")) {
                    userDb.upsertWatchProgress(
                        WatchProgressRecord(
                            workId = workId,
                            title = title,
                            subtitle = profile.name,
                            posterUrl = posterUrl,
                            brandId = brandId,
                            positionMs = st.positionSec * 1000L,
                            durationMs = st.durationSec.coerceAtLeast(0) * 1000L,
                            isAudio = isAudio,
                        ),
                    )
                }
                if (st.playerState.equals("navigator", true) || st.playerState.equals("standby", true)) {
                    _activeDuneSession.value = null
                    break
                }
            }
        }
    }

    fun sendDuneKey(key: DuneIrKey) {
        val sess = _activeDuneSession.value ?: return
        viewModelScope.launch { duneClient.sendIrKey(sess.profile, key) }
    }

    fun seekDuneToSec(positionSec: Int) {
        val sess = _activeDuneSession.value ?: return
        viewModelScope.launch {
            duneClient.seekToSecond(sess.profile, positionSec)
            val st = duneClient.getStatus(sess.profile)
            if (st.isOnline) _activeDuneSession.value = sess.copy(status = st)
        }
    }

    fun setDuneVolume(volumePercent: Int) {
        val sess = _activeDuneSession.value ?: return
        viewModelScope.launch {
            duneClient.setVolume(sess.profile, volumePercent)
            val st = duneClient.getStatus(sess.profile)
            if (st.isOnline) _activeDuneSession.value = sess.copy(status = st)
        }
    }

    fun toggleDuneMute() {
        val sess = _activeDuneSession.value ?: return
        viewModelScope.launch {
            duneClient.setMute(sess.profile, !sess.status.isMuted)
            val st = duneClient.getStatus(sess.profile)
            if (st.isOnline) _activeDuneSession.value = sess.copy(status = st)
        }
    }

    fun sendDuneToStandby() {
        val sess = _activeDuneSession.value ?: return
        dunePollJob?.cancel()
        _activeDuneSession.value = null
        viewModelScope.launch {
            duneClient.sendToStandby(sess.profile)
            postMessage("${sess.profile.name} переведён в режим ожидания")
        }
    }

    fun stopDuneSession() {
        val sess = _activeDuneSession.value ?: return
        dunePollJob?.cancel()
        _activeDuneSession.value = null
        viewModelScope.launch { duneClient.stopPlayback(sess.profile) }
    }

    fun discoverDunePlayers() {
        if (_isDiscoveringDune.value) return
        _isDiscoveringDune.value = true
        viewModelScope.launch {
            val found = duneClient.discoverInLocalSubnet()
            _isDiscoveringDune.value = false
            if (found.isEmpty()) {
                postMessage("Приставки Dune HD в локальной сети не найдены")
            } else {
                settingsRepo.update { cur ->
                    val existingHosts = cur.dunePlayers.map { it.cleanHost() }.toSet()
                    val merged = cur.dunePlayers + found.filter { it.cleanHost() !in existingHosts }
                    cur.copy(dunePlayers = merged)
                }
                postMessage("Найдено приставок Dune HD: ${found.size}")
            }
        }
    }

    fun addManualDunePlayer(name: String, host: String) {
        val clean = host.trim().removePrefix("http://").removePrefix("https://").trimEnd('/')
        if (clean.isBlank()) return
        viewModelScope.launch {
            val profile = DunePlayerProfile(
                id = "dune_${clean.replace('.', '_')}",
                name = name.trim().ifBlank { "Dune HD ($clean)" },
                host = clean,
            )
            settingsRepo.update { cur ->
                val filtered = cur.dunePlayers.filterNot { it.cleanHost().equals(clean, ignoreCase = true) }
                cur.copy(dunePlayers = filtered + profile, activePlaybackTargetId = "dune:${profile.id}")
            }
            postMessage("Добавлена приставка ${profile.name}")
        }
    }

    fun removeDunePlayer(profileId: String) {
        viewModelScope.launch {
            settingsRepo.update { cur ->
                val next = cur.dunePlayers.filterNot { it.id == profileId }
                val activeId = if (cur.activePlaybackTargetId == "dune:$profileId") "local_device" else cur.activePlaybackTargetId
                cur.copy(dunePlayers = next, activePlaybackTargetId = activeId)
            }
        }
    }

    // --- Local Storage Offline Downloads ("Сохранение выбранной передачи на локальный носитель") ---

    fun requestDownloadVideo(
        publicId: Long,
        customTitle: String = "",
        customImageUrl: String? = null,
        askQualityDialog: Boolean = true,
    ) {
        if (publicId <= 0L) return
        viewModelScope.launch {
            val vod = api.fetchVodStreams(publicId).getOrElse { err ->
                postMessage(err.message ?: "Не удалось получить прямые ссылки для сохранения")
                return@launch
            }
            if (!vod.allowLocalDownload || (vod.directVideoLinks.isEmpty() && vod.directAudioLinks.isEmpty())) {
                postMessage("Для данного выпуска прямая загрузка на носитель недоступна")
                return@launch
            }
            if (askQualityDialog && (vod.directVideoLinks.size > 1 || vod.directAudioLinks.isNotEmpty())) {
                _downloadPickerState.value = DownloadQualityDialogState(
                    vod = vod,
                    customEpisodeTitle = customTitle,
                    customImageUrl = customImageUrl,
                )
            } else {
                val chosen = vod.bestDownloadLink(settingsFlow.value.preferredDownloadQuality.maxHeight)
                if (chosen != null) {
                    val rec = downloadManager.enqueueDownload(vod, chosen, customTitle, customImageUrl)
                    postMessage("Сохранение добавлено в очередь: ${rec.displayTitle} (${rec.qualityLabel})")
                }
            }
        }
    }

    fun requestDownloadAudio(
        publicId: Long,
        directFallbackUrl: String = "",
        brandId: Int? = null,
        brandTitle: String = "",
        episodeTitle: String = "",
        imageUrl: String? = null,
        durationSec: Int = 0,
    ) {
        viewModelScope.launch {
            val vod = if (publicId > 0L) {
                api.fetchAudioStreams(publicId).getOrNull()
            } else {
                null
            }
            if (vod != null && !vod.allowLocalDownload) {
                postMessage(vod.downloadDisallowReason.ifBlank { "Сохранение этого аудио ограничено правообладателем" })
                return@launch
            }
            val effectiveVod = vod ?: SmotrimVodStreams(
                publicId = if (publicId > 0L) publicId else directFallbackUrl.hashCode().toLong().let { if (it < 0) -it else it },
                isAudioOnly = true,
                durationSec = durationSec,
                brandId = brandId,
                brandTitle = brandTitle,
                episodeTitle = episodeTitle,
                mp3Url = directFallbackUrl,
                allowLocalDownload = directFallbackUrl.isNotBlank(),
            )
            val link = effectiveVod.bestDownloadLink(preferAudioOnly = true)
            if (link == null) {
                postMessage("Прямая ссылка для сохранения аудио недоступна")
                return@launch
            }
            val rec = downloadManager.enqueueDownload(effectiveVod, link, episodeTitle, imageUrl)
            postMessage("Аудио сохраняется: ${rec.displayTitle}")
        }
    }

    fun requestDownloadEpisode(episode: SmotrimEpisodeCard, askQualityDialog: Boolean = true) {
        when {
            episode.hasVideoVod -> requestDownloadVideo(
                publicId = episode.vodPublicId!!,
                customTitle = episode.title.ifBlank { episode.displayFullTitle },
                customImageUrl = episode.imageUrl,
                askQualityDialog = askQualityDialog,
            )
            episode.hasAudioVod -> requestDownloadAudio(
                publicId = episode.audioPublicId ?: 0L,
                directFallbackUrl = episode.directAudioUrl,
                brandId = episode.brandId,
                brandTitle = episode.brandTitle,
                episodeTitle = episode.title.ifBlank { episode.displayFullTitle },
                imageUrl = episode.imageUrl,
                durationSec = episode.durationSec,
            )
            else -> postMessage("У выбранного выпуска нет файла для сохранения")
        }
    }

    fun confirmDownloadQuality(link: SmotrimDirectMediaLink) {
        val dlg = _downloadPickerState.value ?: return
        _downloadPickerState.value = null
        val rec = downloadManager.enqueueDownload(
            vod = dlg.vod,
            chosenLink = link,
            customEpisodeTitle = dlg.customEpisodeTitle,
            customImageUrl = dlg.customImageUrl,
        )
        postMessage("Сохранение на носитель: ${rec.displayTitle} (${rec.qualityLabel})")
    }

    fun dismissDownloadPicker() {
        _downloadPickerState.value = null
    }

    // --- Favorites, Watchlist & Settings ---

    fun toggleFavoriteBrand(card: SmotrimBrandCard) {
        viewModelScope.launch {
            val added = userDb.toggleFavorite(
                FavoriteRecord(
                    key = "brand:${card.brandId}",
                    kind = FavoriteKind.BRAND,
                    entityId = card.brandId,
                    title = card.title,
                    subtitle = card.typeName.ifBlank { card.yearLabel },
                    imageUrl = card.bestImageUrl,
                    isAudio = card.isAudioProject,
                ),
            )
            postMessage(if (added) "Добавлено в Избранное: ${card.title}" else "Убрано из Избранного: ${card.title}")
        }
    }

    fun toggleFavoriteChannel(channel: SmotrimChannelCard) {
        viewModelScope.launch {
            val added = userDb.toggleFavorite(
                FavoriteRecord(
                    key = "channel:${channel.channelId}",
                    kind = FavoriteKind.CHANNEL,
                    entityId = channel.channelId,
                    title = channel.title,
                    subtitle = channel.subtitle,
                    imageUrl = channel.imageUrl,
                    isAudio = channel.isRadio,
                ),
            )
            postMessage(if (added) "Канал в Избранном: ${channel.title}" else "Канал убран из Избранного")
        }
    }

    fun toggleFavoritePerson(person: SmotrimPersonCard) {
        viewModelScope.launch {
            val added = userDb.toggleFavorite(
                FavoriteRecord(
                    key = "person:${person.personId}",
                    kind = FavoriteKind.PERSON,
                    entityId = person.personId,
                    title = person.fullName,
                    subtitle = person.activity,
                    imageUrl = person.avatarUrl,
                ),
            )
            postMessage(if (added) "Персона в Избранном: ${person.fullName}" else "Убрано из Избранного")
        }
    }

    fun toggleWatchlistEpisode(episode: SmotrimEpisodeCard) {
        val workId = episode.watchWorkId ?: "episode:${episode.episodeId}"
        viewModelScope.launch {
            val added = userDb.toggleWatchlist(
                WatchlistRecord(
                    workId = workId,
                    brandId = episode.brandId,
                    publicId = episode.vodPublicId ?: episode.audioPublicId,
                    isAudio = !episode.hasVideoVod && episode.hasAudioVod,
                    title = episode.displayFullTitle,
                    subtitle = episode.airDateFormatted.ifBlank { episode.brandTitle },
                    imageUrl = episode.imageUrl,
                    durationSec = episode.durationSec,
                ),
            )
            postMessage(if (added) "Отложено в «Позже»" else "Убрано из «Позже»")
        }
    }

    fun setHideRegionalContent(hide: Boolean) {
        viewModelScope.launch {
            settingsRepo.update { it.copy(hideRegionalContent = hide) }
            refreshChannelsList()
            refreshHomeShelves(silentIfCached = false)
            loadCatalogCategory(_catalogState.value.selectedCategory)
            loadCinemaCuratedShelves(forceReload = true)
            loadPhonotekaCuratedShelves(forceReload = true)
        }
    }

    fun setTvUiMode(mode: TvUiMode) {
        viewModelScope.launch { settingsRepo.update { it.copy(tvUiMode = mode) } }
    }

    fun setPlayerMode(mode: PlayerPreferenceMode) {
        viewModelScope.launch { settingsRepo.update { it.copy(playerMode = mode) } }
    }

    fun cyclePlayerMode() {
        val order = PlayerPreferenceMode.entries
        val cur = settingsFlow.value.playerMode
        val next = order[(order.indexOf(cur) + 1) % order.size]
        setPlayerMode(next)
    }

    fun setPreferredStreamQuality(q: PreferredQuality) {
        viewModelScope.launch { settingsRepo.update { it.copy(preferredStreamQuality = q) } }
    }

    fun setPreferredDownloadQuality(q: PreferredQuality) {
        viewModelScope.launch { settingsRepo.update { it.copy(preferredDownloadQuality = q) } }
    }

    fun setOrganizeDownloadsByBrand(enabled: Boolean) {
        viewModelScope.launch { settingsRepo.update { it.copy(organizeDownloadsByBrandFolder = enabled) } }
    }

    fun setCustomDownloadDirectoryPath(path: String) {
        viewModelScope.launch {
            settingsRepo.update { it.copy(customDownloadDirectoryPath = path.trim(), customDownloadTreeUri = "") }
        }
    }

    fun setCustomDownloadTreeUri(uriString: String) {
        viewModelScope.launch {
            settingsRepo.update { it.copy(customDownloadTreeUri = uriString.trim(), customDownloadDirectoryPath = "") }
        }
    }

    fun setActivePlaybackTarget(targetId: String) {
        viewModelScope.launch { settingsRepo.update { it.copy(activePlaybackTargetId = targetId) } }
    }

    fun setPreferredExternalPlayerId(playerId: String) {
        viewModelScope.launch { settingsRepo.update { it.copy(preferredExternalPlayerId = playerId) } }
    }

    // --- Dual-Source App Updates (GitHub + Hugging Face) ---

    fun setAppUpdateSourceMode(mode: AppUpdateSourceMode) {
        viewModelScope.launch { settingsRepo.update { it.copy(updateSourceMode = mode) } }
    }

    fun setAutoCheckAppUpdates(enabled: Boolean) {
        viewModelScope.launch { settingsRepo.update { it.copy(autoCheckAppUpdates = enabled) } }
    }

    fun checkAppUpdate(silent: Boolean = false) {
        if (_appUpdateState.value.isChecking || _appUpdateState.value.isDownloading) return
        _appUpdateState.update { it.copy(isChecking = true, errorMessage = "") }
        viewModelScope.launch {
            val mode = settingsRepo.getSnapshot().updateSourceMode
            val result = appUpdater.checkForUpdate(mode)
            _appUpdateState.value = result
            if (result.hasUpdate) {
                postMessage("Доступно обновление RuSmotrim ${result.latestTag} (${result.sourceLabel})")
            } else if (!silent) {
                if (result.errorMessage.isNotBlank()) postMessage(result.errorMessage)
                else if (result.statusMessage.isNotBlank()) postMessage(result.statusMessage)
            }
        }
    }

    fun downloadAndInstallAppUpdate(onSeamlessDesktopExit: (() -> Unit)? = null) {
        val cur = _appUpdateState.value
        if (cur.isDownloading || !cur.hasUpdate) return

        val existingFile = cur.downloadedFilePath?.let(::File)?.takeIf { it.isFile && it.length() > 0L }
        if (existingFile != null) {
            launchUpdateFile(existingFile, onSeamlessDesktopExit)
            return
        }

        _appUpdateState.update {
            it.copy(isDownloading = true, downloadProgress = 0f, downloadSpeedBytesPerSec = 0L, errorMessage = "")
        }
        viewModelScope.launch {
            appUpdater.downloadUpdate(cur) { progress, speed ->
                _appUpdateState.update {
                    it.copy(downloadProgress = progress, downloadSpeedBytesPerSec = speed)
                }
            }.onSuccess { file ->
                _appUpdateState.update {
                    it.copy(
                        isDownloading = false,
                        downloadProgress = 1f,
                        downloadedFilePath = file.absolutePath,
                        statusMessage = "Пакет ${file.name} скачан, запускаю установку…",
                    )
                }
                launchUpdateFile(file, onSeamlessDesktopExit)
            }.onFailure { err ->
                val msg = err.message ?: "Ошибка скачивания обновления"
                _appUpdateState.update { it.copy(isDownloading = false, errorMessage = msg) }
                postMessage(msg)
            }
        }
    }

    fun installDownloadedAppUpdate(onSeamlessDesktopExit: (() -> Unit)? = null) {
        val path = _appUpdateState.value.downloadedFilePath ?: return
        val file = File(path)
        if (!file.isFile) {
            postMessage("Скачанный файл обновления не найден, запустите скачивание заново")
            return
        }
        launchUpdateFile(file, onSeamlessDesktopExit)
    }

    private fun launchUpdateFile(file: File, onSeamlessDesktopExit: (() -> Unit)?) {
        when (val res = appUpdater.launchInstaller(file, onSeamlessDesktopExit)) {
            is AppInstallLaunchResult.Launched -> Unit
            is AppInstallLaunchResult.NeedsInstallPermission -> {
                postMessage("Разрешите установку из этого источника и нажмите «Установить скачанный пакет»")
            }
            is AppInstallLaunchResult.Failed -> {
                postMessage(res.message)
            }
        }
    }

    // --- Custom Remote Colored Button Bindings ---

    fun setCustomRemoteColorBinding(color: RemoteColorKey, binding: RemoteKeyBinding) {
        viewModelScope.launch {
            settingsRepo.update { cur ->
                cur.copy(remoteColorBindings = cur.remoteColorBindings.withBinding(color, binding))
            }
            if (binding.isConfigured) {
                postMessage("${color.titleRu} → назначена кнопка ${binding.displaySummaryRu}")
            } else {
                postMessage("${color.titleRu} → сброшена по умолчанию")
            }
        }
    }

    fun resetCustomRemoteColorBindings() {
        viewModelScope.launch {
            settingsRepo.update { it.copy(remoteColorBindings = CustomRemoteColorBindings()) }
            postMessage("Цветные кнопки пульта сброшены по умолчанию")
        }
    }
}
