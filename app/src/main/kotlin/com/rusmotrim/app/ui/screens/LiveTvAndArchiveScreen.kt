package com.rusmotrim.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.ImageLoader
import com.rusmotrim.app.data.api.SmotrimPlatformRepository
import com.rusmotrim.app.data.model.LocalDownloadRecord
import com.rusmotrim.app.data.model.SmotrimBrandCard
import com.rusmotrim.app.data.model.SmotrimChannelCard
import com.rusmotrim.app.data.model.SmotrimChannelGroup
import com.rusmotrim.app.data.model.SmotrimEpgDay
import com.rusmotrim.app.data.model.SmotrimEpgProgram
import com.rusmotrim.app.data.model.SmotrimEpisodeCard
import com.rusmotrim.app.data.model.WatchProgressRecord
import com.rusmotrim.app.ui.ChannelContentSubMode
import com.rusmotrim.app.ui.LiveTvAndEpgUiState
import com.rusmotrim.app.ui.components.DownloadActionChip
import com.rusmotrim.app.ui.components.SmotrimAsyncImage
import com.rusmotrim.app.ui.components.SmotrimEpisodeRowCard
import com.rusmotrim.app.ui.theme.SmotrimArchiveGreen
import com.rusmotrim.app.ui.theme.SmotrimBgDark
import com.rusmotrim.app.ui.theme.SmotrimCardBorder
import com.rusmotrim.app.ui.theme.SmotrimCyan
import com.rusmotrim.app.ui.theme.SmotrimGold
import com.rusmotrim.app.ui.theme.SmotrimLiveRed
import com.rusmotrim.app.ui.theme.SmotrimSurfaceDark
import com.rusmotrim.app.ui.theme.TvSafeSearchField
import com.rusmotrim.app.ui.theme.tvFocusHighlight
import com.rusmotrim.app.ui.theme.tvNoSelfFocus
import kotlinx.coroutines.delay

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LiveTvAndArchiveScreen(
    state: LiveTvAndEpgUiState,
    hideRegionalContent: Boolean,
    favoriteKeys: Set<String>,
    watchlistIds: Set<String> = emptySet(),
    watchHistoryById: Map<String, WatchProgressRecord>,
    downloadsByWorkId: Map<String, LocalDownloadRecord>,
    imageLoader: ImageLoader,
    onSelectGroup: (SmotrimChannelGroup) -> Unit,
    onSelectChannel: (Int) -> Unit,
    onSelectSubMode: (ChannelContentSubMode) -> Unit,
    onRefreshChannel: () -> Unit,
    onSelectDate: (String) -> Unit,
    onEpgFilterChange: (String) -> Unit,
    onPlayLive: (forceExternal: Boolean) -> Unit,
    onPlayArchiveVod: (publicId: Long, title: String, subtitle: String, posterUrl: String?, brandId: Int?, forceRestart: Boolean) -> Unit,
    onPlayArchiveAudio: (publicId: Long, directUrl: String, title: String, subtitle: String, posterUrl: String?, brandId: Int?) -> Unit,
    onDownloadArchiveVod: (publicId: Long, title: String, posterUrl: String?) -> Unit,
    onDownloadArchiveAudio: (publicId: Long, directUrl: String, brandId: Int?, brandTitle: String, title: String, posterUrl: String?) -> Unit,
    onPlayEpisodeCard: (SmotrimEpisodeCard) -> Unit,
    onDownloadEpisodeCard: (SmotrimEpisodeCard) -> Unit,
    onToggleWatchlistEpisode: (SmotrimEpisodeCard) -> Unit,
    onOpenBrand: (SmotrimBrandCard) -> Unit,
    onSearchProgramOnPlatform: (String) -> Unit,
    onToggleFavoriteChannel: (SmotrimChannelCard) -> Unit,
) {
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(15_000L)
            nowMs = System.currentTimeMillis()
        }
    }

    val visibleGroups = remember(hideRegionalContent) {
        SmotrimChannelGroup.entries.filter { !hideRegionalContent || it != SmotrimChannelGroup.REGIONAL }
    }
    val visibleChannels = remember(state.channels, state.channelGroup, hideRegionalContent) {
        state.channels
            .filter { !hideRegionalContent || !it.isRegional }
            .filter { state.channelGroup == SmotrimChannelGroup.ALL || it.group == state.channelGroup }
    }
    val selectedChannel = remember(state.channels, state.selectedChannelId) {
        state.channels.firstOrNull { it.channelId == state.selectedChannelId }
            ?: SmotrimPlatformRepository.BUILTIN_CHANNELS.firstOrNull { it.channelId == state.selectedChannelId }
    }

    val selectedDay: SmotrimEpgDay? = remember(state.epgDays, state.selectedDateIso) {
        state.epgDays.firstOrNull { it.dateIso == state.selectedDateIso } ?: state.epgDays.firstOrNull()
    }
    val currentLiveSlot: SmotrimEpgProgram? = remember(state.epgDays, nowMs) {
        state.epgDays.asSequence()
            .flatMap { it.programs.asSequence() }
            .firstOrNull { it.isLiveAt(nowMs) }
    }
    val filteredScheduleHits = remember(state.epgDays, state.epgFilterQuery) {
        if (state.epgFilterQuery.trim().isEmpty()) emptyList()
        else SmotrimPlatformRepository.filterEpgSchedule(state.epgDays, state.epgFilterQuery)
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isCompactPhone = maxWidth < 600.dp

        if (isCompactPhone) {
            PhoneLiveTvAndArchiveLayout(
                state = state,
                visibleGroups = visibleGroups,
                visibleChannels = visibleChannels,
                selectedChannel = selectedChannel,
                selectedDay = selectedDay,
                currentLiveSlot = currentLiveSlot,
                filteredScheduleHits = filteredScheduleHits,
                nowMs = nowMs,
                favoriteKeys = favoriteKeys,
                watchlistIds = watchlistIds,
                watchHistoryById = watchHistoryById,
                downloadsByWorkId = downloadsByWorkId,
                imageLoader = imageLoader,
                onSelectGroup = onSelectGroup,
                onSelectChannel = onSelectChannel,
                onSelectSubMode = onSelectSubMode,
                onRefreshChannel = onRefreshChannel,
                onSelectDate = onSelectDate,
                onEpgFilterChange = onEpgFilterChange,
                onPlayLive = onPlayLive,
                onPlayArchiveVod = onPlayArchiveVod,
                onPlayArchiveAudio = onPlayArchiveAudio,
                onDownloadArchiveVod = onDownloadArchiveVod,
                onDownloadArchiveAudio = onDownloadArchiveAudio,
                onPlayEpisodeCard = onPlayEpisodeCard,
                onDownloadEpisodeCard = onDownloadEpisodeCard,
                onToggleWatchlistEpisode = onToggleWatchlistEpisode,
                onOpenBrand = onOpenBrand,
                onSearchProgramOnPlatform = onSearchProgramOnPlatform,
                onToggleFavoriteChannel = onToggleFavoriteChannel,
            )
            return@BoxWithConstraints
        }

        // Wide Tablet / Android TV / Windows 11 Desktop Layout
        val scheduleListState = rememberLazyListState()
        LaunchedEffect(selectedDay?.dateIso, selectedDay?.programs?.size, state.subMode) {
            if (state.subMode == ChannelContentSubMode.SCHEDULE &&
                selectedDay != null &&
                selectedDay.isToday &&
                state.epgFilterQuery.isBlank()
            ) {
                val liveIdx = selectedDay.programs.indexOfFirst { it.isLiveAt(nowMs) }
                if (liveIdx > 1) {
                    runCatching { scheduleListState.scrollToItem((liveIdx - 1).coerceAtLeast(0)) }
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ChannelGroupsRow(
                visibleGroups = visibleGroups,
                selectedGroup = state.channelGroup,
                onSelectGroup = onSelectGroup,
            )

            ChannelsStripRow(
                visibleChannels = visibleChannels,
                selectedChannelId = state.selectedChannelId,
                favoriteKeys = favoriteKeys,
                onSelectChannel = onSelectChannel,
            )

            LiveChannelBannerCard(
                selectedChannel = selectedChannel,
                liveStreamTitle = state.liveStream?.title,
                liveStreamProgram = state.liveStream?.currentProgramName,
                currentLiveSlot = currentLiveSlot,
                nowMs = nowMs,
                isCompactPhone = false,
                favoriteKeys = favoriteKeys,
                onToggleFavoriteChannel = onToggleFavoriteChannel,
                onRefreshChannel = onRefreshChannel,
                onPlayLive = onPlayLive,
                onPlayArchiveVod = onPlayArchiveVod,
                onOpenBrand = onOpenBrand,
            )

            if (state.epgDays.isNotEmpty() && state.latestEpisodes.isNotEmpty()) {
                SubModeChipsRow(
                    subMode = state.subMode,
                    isRadio = selectedChannel?.isRadio == true,
                    latestCount = state.latestEpisodes.size,
                    onSelectSubMode = onSelectSubMode,
                )
            }

            if (state.isLoadingEpg) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = SmotrimCyan)
                }
            } else if (state.subMode == ChannelContentSubMode.LATEST_RECORDINGS && state.latestEpisodes.isNotEmpty()) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().tvNoSelfFocus(),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(state.latestEpisodes, key = { "lat_${it.episodeId}" }) { ep ->
                        val wId = ep.watchWorkId
                        SmotrimEpisodeRowCard(
                            episode = ep,
                            imageLoader = imageLoader,
                            watchProgress = wId?.let(watchHistoryById::get),
                            downloadRecord = wId?.let(downloadsByWorkId::get),
                            isInWatchlist = wId != null && wId in watchlistIds,
                            onPlay = { onPlayEpisodeCard(ep) },
                            onDownload = { onDownloadEpisodeCard(ep) },
                            onToggleWatchlist = { onToggleWatchlistEpisode(ep) },
                            onOpenBrand = ep.brandId?.let { bid ->
                                {
                                    onOpenBrand(
                                        SmotrimBrandCard(
                                            brandId = bid,
                                            title = ep.brandTitle.ifBlank { ep.title },
                                            imageUrl = ep.imageUrl,
                                        ),
                                    )
                                }
                            },
                            compactMobile = false,
                        )
                    }
                }
            } else if (state.epgDays.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TvSafeSearchField(
                        value = state.epgFilterQuery,
                        onValueChange = onEpgFilterChange,
                        onSubmit = {},
                        placeholder = "Быстрый поиск по 12-дневной программе канала…",
                        modifier = Modifier.weight(1f),
                    )
                    if (state.epgFilterQuery.isNotEmpty()) {
                        IconButton(onClick = { onEpgFilterChange("") }) {
                            Icon(Icons.Filled.Clear, contentDescription = "Сброс")
                        }
                    }
                }

                if (state.epgFilterQuery.isBlank()) {
                    EpgDateChipsRow(
                        epgDays = state.epgDays,
                        selectedDateIso = selectedDay?.dateIso,
                        onSelectDate = onSelectDate,
                    )
                }

                val slotsToRender: List<Pair<SmotrimEpgDay, SmotrimEpgProgram>> = if (state.epgFilterQuery.isNotBlank()) {
                    filteredScheduleHits
                } else {
                    selectedDay?.programs?.map { selectedDay to it }.orEmpty()
                }

                LazyColumn(
                    state = scheduleListState,
                    modifier = Modifier.fillMaxSize().tvNoSelfFocus(),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    itemsIndexed(slotsToRender, key = { _, pair -> "${pair.first.dateIso}_${pair.second.programId}" }) { _, (day, prog) ->
                        RenderEpgSlotItem(
                            day = day,
                            prog = prog,
                            showDayInBadge = state.epgFilterQuery.isNotBlank(),
                            selectedChannel = selectedChannel,
                            nowMs = nowMs,
                            isCompactPhone = false,
                            watchHistoryById = watchHistoryById,
                            downloadsByWorkId = downloadsByWorkId,
                            imageLoader = imageLoader,
                            onPlayLive = onPlayLive,
                            onPlayArchiveVod = onPlayArchiveVod,
                            onPlayArchiveAudio = onPlayArchiveAudio,
                            onDownloadArchiveVod = onDownloadArchiveVod,
                            onDownloadArchiveAudio = onDownloadArchiveAudio,
                            onOpenBrand = onOpenBrand,
                            onSearchProgramOnPlatform = onSearchProgramOnPlatform,
                        )
                    }
                }
            } else {
                EmptyChannelScheduleNotice()
            }
        }
    }
}

/**
 * Portrait Smartphone Layout (calibrated for Google Pixel 6 with 1.3x font scale):
 * Everything scrolls inside ONE unified `LazyColumn`! As you scroll down through the TV schedule,
 * the channel selector and live banner smoothly scroll away, leaving only a sleek sticky date/search bar
 * so ~85% of the phone screen is dedicated to browsing the schedule.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PhoneLiveTvAndArchiveLayout(
    state: LiveTvAndEpgUiState,
    visibleGroups: List<SmotrimChannelGroup>,
    visibleChannels: List<SmotrimChannelCard>,
    selectedChannel: SmotrimChannelCard?,
    selectedDay: SmotrimEpgDay?,
    currentLiveSlot: SmotrimEpgProgram?,
    filteredScheduleHits: List<Pair<SmotrimEpgDay, SmotrimEpgProgram>>,
    nowMs: Long,
    favoriteKeys: Set<String>,
    watchlistIds: Set<String>,
    watchHistoryById: Map<String, WatchProgressRecord>,
    downloadsByWorkId: Map<String, LocalDownloadRecord>,
    imageLoader: ImageLoader,
    onSelectGroup: (SmotrimChannelGroup) -> Unit,
    onSelectChannel: (Int) -> Unit,
    onSelectSubMode: (ChannelContentSubMode) -> Unit,
    onRefreshChannel: () -> Unit,
    onSelectDate: (String) -> Unit,
    onEpgFilterChange: (String) -> Unit,
    onPlayLive: (forceExternal: Boolean) -> Unit,
    onPlayArchiveVod: (publicId: Long, title: String, subtitle: String, posterUrl: String?, brandId: Int?, forceRestart: Boolean) -> Unit,
    onPlayArchiveAudio: (publicId: Long, directUrl: String, title: String, subtitle: String, posterUrl: String?, brandId: Int?) -> Unit,
    onDownloadArchiveVod: (publicId: Long, title: String, posterUrl: String?) -> Unit,
    onDownloadArchiveAudio: (publicId: Long, directUrl: String, brandId: Int?, brandTitle: String, title: String, posterUrl: String?) -> Unit,
    onPlayEpisodeCard: (SmotrimEpisodeCard) -> Unit,
    onDownloadEpisodeCard: (SmotrimEpisodeCard) -> Unit,
    onToggleWatchlistEpisode: (SmotrimEpisodeCard) -> Unit,
    onOpenBrand: (SmotrimBrandCard) -> Unit,
    onSearchProgramOnPlatform: (String) -> Unit,
    onToggleFavoriteChannel: (SmotrimChannelCard) -> Unit,
) {
    var showSearchField by remember(state.epgFilterQuery.isNotEmpty()) {
        mutableStateOf(state.epgFilterQuery.isNotEmpty())
    }
    val listState = rememberLazyListState()

    // Index offset before schedule items: 0 = top header block, 1 = sticky date bar -> schedule starts at index 2
    LaunchedEffect(selectedDay?.dateIso, selectedDay?.programs?.size, state.subMode) {
        if (state.subMode == ChannelContentSubMode.SCHEDULE &&
            selectedDay != null &&
            selectedDay.isToday &&
            state.epgFilterQuery.isBlank()
        ) {
            val liveIdx = selectedDay.programs.indexOfFirst { it.isLiveAt(nowMs) }
            if (liveIdx > 1) {
                // Scroll right to the current live program (collapsing the top header so full schedule is visible!)
                runCatching { listState.scrollToItem(2 + (liveIdx - 1).coerceAtLeast(0)) }
            } else {
                runCatching { listState.scrollToItem(0) }
            }
        }
    }

    val slotsToRender: List<Pair<SmotrimEpgDay, SmotrimEpgProgram>> = if (state.epgFilterQuery.isNotBlank()) {
        filteredScheduleHits
    } else {
        selectedDay?.programs?.map { selectedDay to it }.orEmpty()
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Collapsible top controls (groups, channels, compact live banner)
        item(key = "phone_top_controls") {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                ChannelGroupsRow(
                    visibleGroups = visibleGroups,
                    selectedGroup = state.channelGroup,
                    onSelectGroup = onSelectGroup,
                )
                ChannelsStripRow(
                    visibleChannels = visibleChannels,
                    selectedChannelId = state.selectedChannelId,
                    favoriteKeys = favoriteKeys,
                    onSelectChannel = onSelectChannel,
                )
                LiveChannelBannerCard(
                    selectedChannel = selectedChannel,
                    liveStreamTitle = state.liveStream?.title,
                    liveStreamProgram = state.liveStream?.currentProgramName,
                    currentLiveSlot = currentLiveSlot,
                    nowMs = nowMs,
                    isCompactPhone = true,
                    favoriteKeys = favoriteKeys,
                    onToggleFavoriteChannel = onToggleFavoriteChannel,
                    onRefreshChannel = onRefreshChannel,
                    onPlayLive = onPlayLive,
                    onPlayArchiveVod = onPlayArchiveVod,
                    onOpenBrand = onOpenBrand,
                )
            }
        }

        // Sticky compact bar: Date chips (or Sub-mode switch + Search toggle + quick Play Live icon when scrolled)
        stickyHeader(key = "phone_sticky_bar") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SmotrimBgDark)
                    .padding(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (state.epgDays.isNotEmpty() && state.latestEpisodes.isNotEmpty()) {
                        Row(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            FilterChip(
                                selected = state.subMode == ChannelContentSubMode.SCHEDULE,
                                onClick = { onSelectSubMode(ChannelContentSubMode.SCHEDULE) },
                                label = { Text("Программа", fontSize = 11.5.sp) },
                            )
                            FilterChip(
                                selected = state.subMode == ChannelContentSubMode.LATEST_RECORDINGS,
                                onClick = { onSelectSubMode(ChannelContentSubMode.LATEST_RECORDINGS) },
                                label = { Text("Записи (${state.latestEpisodes.size})", fontSize = 11.5.sp) },
                            )
                        }
                    } else {
                        Text(
                            text = SmotrimPlatformRepository.compactSmotrimChannelTitle(selectedChannel?.title ?: "Программа"),
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = SmotrimCyan,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    // Compact quick live button right in the sticky bar so user can start live stream even when scrolled deep!
                    Surface(
                        color = SmotrimLiveRed,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.clickable { onPlayLive(false) },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                            Text("Эфир", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        }
                    }

                    if (state.subMode == ChannelContentSubMode.SCHEDULE && state.epgDays.isNotEmpty()) {
                        IconButton(
                            onClick = {
                                showSearchField = !showSearchField
                                if (!showSearchField && state.epgFilterQuery.isNotEmpty()) {
                                    onEpgFilterChange("")
                                }
                            },
                            modifier = Modifier.size(32.dp),
                        ) {
                            Icon(
                                imageVector = if (showSearchField) Icons.Filled.Clear else Icons.Filled.Search,
                                contentDescription = "Поиск по программе",
                                tint = if (showSearchField || state.epgFilterQuery.isNotEmpty()) SmotrimCyan else Color(0xFFB3C0D6),
                            )
                        }
                    }
                }

                if (showSearchField && state.subMode == ChannelContentSubMode.SCHEDULE) {
                    TvSafeSearchField(
                        value = state.epgFilterQuery,
                        onValueChange = onEpgFilterChange,
                        onSubmit = {},
                        placeholder = "Поиск передачи в программе…",
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                if (state.subMode == ChannelContentSubMode.SCHEDULE &&
                    state.epgDays.isNotEmpty() &&
                    state.epgFilterQuery.isBlank()
                ) {
                    EpgDateChipsRow(
                        epgDays = state.epgDays,
                        selectedDateIso = selectedDay?.dateIso,
                        onSelectDate = onSelectDate,
                    )
                }
            }
        }

        // Body items inside the same unified LazyColumn
        if (state.isLoadingEpg) {
            item(key = "phone_loading") {
                Box(modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = SmotrimCyan)
                }
            }
        } else if (state.subMode == ChannelContentSubMode.LATEST_RECORDINGS && state.latestEpisodes.isNotEmpty()) {
            items(state.latestEpisodes, key = { "plat_${it.episodeId}" }) { ep ->
                val wId = ep.watchWorkId
                SmotrimEpisodeRowCard(
                    episode = ep,
                    imageLoader = imageLoader,
                    watchProgress = wId?.let(watchHistoryById::get),
                    downloadRecord = wId?.let(downloadsByWorkId::get),
                    isInWatchlist = wId != null && wId in watchlistIds,
                    onPlay = { onPlayEpisodeCard(ep) },
                    onDownload = { onDownloadEpisodeCard(ep) },
                    onToggleWatchlist = { onToggleWatchlistEpisode(ep) },
                    onOpenBrand = ep.brandId?.let { bid ->
                        {
                            onOpenBrand(
                                SmotrimBrandCard(
                                    brandId = bid,
                                    title = ep.brandTitle.ifBlank { ep.title },
                                    imageUrl = ep.imageUrl,
                                ),
                            )
                        }
                    },
                    compactMobile = true,
                )
            }
        } else if (state.epgDays.isNotEmpty()) {
            itemsIndexed(slotsToRender, key = { _, pair -> "p_${pair.first.dateIso}_${pair.second.programId}" }) { _, (day, prog) ->
                RenderEpgSlotItem(
                    day = day,
                    prog = prog,
                    showDayInBadge = state.epgFilterQuery.isNotBlank(),
                    selectedChannel = selectedChannel,
                    nowMs = nowMs,
                    isCompactPhone = true,
                    watchHistoryById = watchHistoryById,
                    downloadsByWorkId = downloadsByWorkId,
                    imageLoader = imageLoader,
                    onPlayLive = onPlayLive,
                    onPlayArchiveVod = onPlayArchiveVod,
                    onPlayArchiveAudio = onPlayArchiveAudio,
                    onDownloadArchiveVod = onDownloadArchiveVod,
                    onDownloadArchiveAudio = onDownloadArchiveAudio,
                    onOpenBrand = onOpenBrand,
                    onSearchProgramOnPlatform = onSearchProgramOnPlatform,
                )
            }
        } else {
            item(key = "phone_empty_epg") {
                EmptyChannelScheduleNotice()
            }
        }
    }
}

@Composable
private fun ChannelGroupsRow(
    visibleGroups: List<SmotrimChannelGroup>,
    selectedGroup: SmotrimChannelGroup,
    onSelectGroup: (SmotrimChannelGroup) -> Unit,
) {
    LazyRow(
        modifier = Modifier.fillMaxWidth().tvNoSelfFocus(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(visibleGroups, key = { it.name }) { grp ->
            FilterChip(
                selected = selectedGroup == grp,
                onClick = { onSelectGroup(grp) },
                label = { Text(grp.titleRu, fontSize = 11.5.sp) },
                modifier = Modifier.tvFocusHighlight(RoundedCornerShape(10.dp)),
            )
        }
    }
}

@Composable
private fun ChannelsStripRow(
    visibleChannels: List<SmotrimChannelCard>,
    selectedChannelId: Int,
    favoriteKeys: Set<String>,
    onSelectChannel: (Int) -> Unit,
) {
    LazyRow(
        modifier = Modifier.fillMaxWidth().tvNoSelfFocus(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(visibleChannels, key = { it.channelId }) { ch ->
            val isSelected = ch.channelId == selectedChannelId
            val isFav = "channel:${ch.channelId}" in favoriteKeys
            val shortTitle = SmotrimPlatformRepository.compactSmotrimChannelTitle(ch.title)
            Surface(
                modifier = Modifier
                    .tvFocusHighlight(RoundedCornerShape(10.dp))
                    .clickable { onSelectChannel(ch.channelId) },
                shape = RoundedCornerShape(10.dp),
                color = if (isSelected) Color(0xFF0A3958) else SmotrimSurfaceDark,
                border = BorderStroke(1.5.dp, if (isSelected) SmotrimCyan else SmotrimCardBorder),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(
                        imageVector = if (ch.isRadio) Icons.Filled.Radio else Icons.Filled.LiveTv,
                        contentDescription = null,
                        tint = if (ch.isRadio) SmotrimGold else SmotrimCyan,
                        modifier = Modifier.size(15.dp),
                    )
                    Text(
                        text = shortTitle,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        fontSize = 12.sp,
                    )
                    if (isFav) {
                        Icon(Icons.Filled.Star, contentDescription = null, tint = SmotrimGold, modifier = Modifier.size(13.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveChannelBannerCard(
    selectedChannel: SmotrimChannelCard?,
    liveStreamTitle: String?,
    liveStreamProgram: String?,
    currentLiveSlot: SmotrimEpgProgram?,
    nowMs: Long,
    isCompactPhone: Boolean,
    favoriteKeys: Set<String>,
    onToggleFavoriteChannel: (SmotrimChannelCard) -> Unit,
    onRefreshChannel: () -> Unit,
    onPlayLive: (Boolean) -> Unit,
    onPlayArchiveVod: (Long, String, String, String?, Int?, Boolean) -> Unit,
    onOpenBrand: (SmotrimBrandCard) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = SmotrimSurfaceDark,
        border = BorderStroke(1.dp, SmotrimCardBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(if (isCompactPhone) 10.dp else 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Surface(color = SmotrimLiveRed, shape = RoundedCornerShape(6.dp)) {
                        Text(
                            text = if (selectedChannel?.isRadio == true) "● РАДИО" else "● ЭФИР",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                    Text(
                        text = SmotrimPlatformRepository.compactSmotrimChannelTitle(
                            selectedChannel?.title ?: liveStreamTitle ?: "Смотрим",
                        ),
                        fontWeight = FontWeight.Bold,
                        fontSize = if (isCompactPhone) 14.5.sp else 17.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (isCompactPhone) {
                        Button(
                            onClick = { onPlayLive(false) },
                            colors = ButtonDefaults.buttonColors(containerColor = SmotrimLiveRed, contentColor = Color.White),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
                            modifier = Modifier.height(32.dp),
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(3.dp))
                            Text(if (selectedChannel?.isRadio == true) "Слушать" else "Эфир", fontSize = 11.5.sp)
                        }
                    }
                    if (selectedChannel != null) {
                        val isFav = "channel:${selectedChannel.channelId}" in favoriteKeys
                        IconButton(
                            onClick = { onToggleFavoriteChannel(selectedChannel) },
                            modifier = Modifier.size(30.dp).tvFocusHighlight(CircleShape),
                        ) {
                            Icon(
                                if (isFav) Icons.Filled.Star else Icons.Outlined.StarBorder,
                                contentDescription = "В Избранное",
                                tint = if (isFav) SmotrimGold else Color(0xFFAAB8CF),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                    IconButton(
                        onClick = onRefreshChannel,
                        modifier = Modifier.size(30.dp).tvFocusHighlight(CircleShape),
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Обновить", modifier = Modifier.size(18.dp))
                    }
                }
            }

            val nowPlayingTitle = currentLiveSlot?.programName
                ?.takeIf { it.isNotBlank() }
                ?: liveStreamProgram?.takeIf { it.isNotBlank() }
                ?: selectedChannel?.subtitle.orEmpty()
            if (nowPlayingTitle.isNotBlank()) {
                Text(
                    text = nowPlayingTitle,
                    color = Color(0xFFD5E2F5),
                    fontSize = if (isCompactPhone) 12.5.sp else 13.5.sp,
                    maxLines = if (isCompactPhone) 1 else 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (currentLiveSlot != null) {
                LinearProgressIndicator(
                    progress = { currentLiveSlot.liveProgressAt(nowMs) },
                    color = SmotrimLiveRed,
                    trackColor = Color(0xFF26334B),
                    modifier = Modifier.fillMaxWidth().height(3.5.dp).clip(RoundedCornerShape(2.dp)),
                )
            }

            if (!isCompactPhone) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Button(
                        onClick = { onPlayLive(false) },
                        colors = ButtonDefaults.buttonColors(containerColor = SmotrimLiveRed, contentColor = Color.White),
                        modifier = Modifier.tvFocusHighlight(RoundedCornerShape(20.dp)),
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (selectedChannel?.isRadio == true) "Слушать эфир" else "Прямой эфир")
                    }
                    if (currentLiveSlot?.hasArchiveVod == true) {
                        OutlinedButton(
                            onClick = {
                                onPlayArchiveVod(
                                    currentLiveSlot.vodPublicId!!,
                                    currentLiveSlot.programName,
                                    selectedChannel?.title.orEmpty(),
                                    currentLiveSlot.imageUrl,
                                    currentLiveSlot.brandId,
                                    true,
                                )
                            },
                            modifier = Modifier.tvFocusHighlight(RoundedCornerShape(20.dp)),
                        ) {
                            Icon(Icons.Filled.Replay, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("С начала")
                        }
                    } else if (currentLiveSlot?.hasPlayableBrand == true) {
                        OutlinedButton(
                            onClick = {
                                onOpenBrand(
                                    SmotrimBrandCard(
                                        brandId = currentLiveSlot.brandId!!,
                                        title = currentLiveSlot.brandTitle.ifBlank { currentLiveSlot.programName },
                                        imageUrl = currentLiveSlot.imageUrl,
                                    ),
                                )
                            },
                            modifier = Modifier.tvFocusHighlight(RoundedCornerShape(20.dp)),
                        ) {
                            Text("Все выпуски (${currentLiveSlot.brandEpisodesCount})")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SubModeChipsRow(
    subMode: ChannelContentSubMode,
    isRadio: Boolean,
    latestCount: Int,
    onSelectSubMode: (ChannelContentSubMode) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FilterChip(
            selected = subMode == ChannelContentSubMode.SCHEDULE,
            onClick = { onSelectSubMode(ChannelContentSubMode.SCHEDULE) },
            label = {
                Text(
                    if (isRadio) "Сетка радиоэфира (12 дн.)" else "Программа (12 дн.)",
                    fontSize = 12.sp,
                )
            },
            modifier = Modifier.tvFocusHighlight(RoundedCornerShape(10.dp)),
        )
        FilterChip(
            selected = subMode == ChannelContentSubMode.LATEST_RECORDINGS,
            onClick = { onSelectSubMode(ChannelContentSubMode.LATEST_RECORDINGS) },
            label = {
                Text(
                    if (isRadio) "Записи передач ($latestCount)" else "Свежие выпуски ($latestCount)",
                    fontSize = 12.sp,
                )
            },
            modifier = Modifier.tvFocusHighlight(RoundedCornerShape(10.dp)),
        )
    }
}

@Composable
private fun EpgDateChipsRow(
    epgDays: List<SmotrimEpgDay>,
    selectedDateIso: String?,
    onSelectDate: (String) -> Unit,
) {
    val dateRowState = rememberLazyListState()
    val selectedDateIdx = remember(epgDays, selectedDateIso) {
        epgDays.indexOfFirst { it.dateIso == selectedDateIso }.coerceAtLeast(0)
    }
    LaunchedEffect(selectedDateIdx, epgDays.size) {
        runCatching { dateRowState.scrollToItem(selectedDateIdx) }
    }
    LazyRow(
        state = dateRowState,
        modifier = Modifier.fillMaxWidth().tvNoSelfFocus(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        items(epgDays, key = { it.dateIso }) { day ->
            FilterChip(
                selected = day.dateIso == selectedDateIso,
                onClick = { onSelectDate(day.dateIso) },
                label = { Text(day.displayChipLabel, fontSize = 11.5.sp) },
                modifier = Modifier.tvFocusHighlight(RoundedCornerShape(10.dp)),
            )
        }
    }
}

@Composable
private fun EmptyChannelScheduleNotice() {
    Box(modifier = Modifier.fillMaxWidth().padding(vertical = 36.dp), contentAlignment = Alignment.Center) {
        Text(
            text = "Для этой станции программа передач и архив записей на «Смотрим» отсутствуют — доступен прямой эфир.",
            color = Color(0xFF8EA0BC),
            fontSize = 13.sp,
        )
    }
}

@Composable
private fun RenderEpgSlotItem(
    day: SmotrimEpgDay,
    prog: SmotrimEpgProgram,
    showDayInBadge: Boolean,
    selectedChannel: SmotrimChannelCard?,
    nowMs: Long,
    isCompactPhone: Boolean,
    watchHistoryById: Map<String, WatchProgressRecord>,
    downloadsByWorkId: Map<String, LocalDownloadRecord>,
    imageLoader: ImageLoader,
    onPlayLive: (Boolean) -> Unit,
    onPlayArchiveVod: (Long, String, String, String?, Int?, Boolean) -> Unit,
    onPlayArchiveAudio: (Long, String, String, String, String?, Int?) -> Unit,
    onDownloadArchiveVod: (Long, String, String?) -> Unit,
    onDownloadArchiveAudio: (Long, String, Int?, String, String, String?) -> Unit,
    onOpenBrand: (SmotrimBrandCard) -> Unit,
    onSearchProgramOnPlatform: (String) -> Unit,
) {
    val wId = prog.watchWorkId
    EpgProgramSlotCard(
        dayLabel = if (showDayInBadge) day.displayChipLabel else "",
        program = prog,
        isRadioChannel = selectedChannel?.isRadio == true,
        nowMs = nowMs,
        isCompactPhone = isCompactPhone,
        watchProgress = wId?.let(watchHistoryById::get),
        downloadRecord = wId?.let(downloadsByWorkId::get),
        imageLoader = imageLoader,
        onPrimaryClick = {
            when {
                prog.hasArchiveVod -> onPlayArchiveVod(
                    prog.vodPublicId!!,
                    prog.programName,
                    "${selectedChannel?.title.orEmpty()} • ${day.displayChipLabel} ${prog.startTimeHm}",
                    prog.imageUrl,
                    prog.brandId,
                    false,
                )
                prog.hasAudioArchive -> onPlayArchiveAudio(
                    prog.audioPublicId ?: 0L,
                    prog.directAudioUrl,
                    prog.programName,
                    "${selectedChannel?.title.orEmpty()} • ${day.displayChipLabel} ${prog.startTimeHm}",
                    prog.imageUrl,
                    prog.brandId,
                )
                prog.isLiveAt(nowMs) -> onPlayLive(false)
                prog.hasPlayableBrand -> onOpenBrand(
                    SmotrimBrandCard(
                        brandId = prog.brandId!!,
                        title = prog.brandTitle.ifBlank { prog.programName },
                        imageUrl = prog.imageUrl,
                    ),
                )
                else -> onSearchProgramOnPlatform(prog.cleanedSearchTitle)
            }
        },
        onDownload = {
            if (prog.hasArchiveVod) {
                onDownloadArchiveVod(prog.vodPublicId!!, prog.programName, prog.imageUrl)
            } else if (prog.hasAudioArchive) {
                onDownloadArchiveAudio(
                    prog.audioPublicId ?: 0L,
                    prog.directAudioUrl,
                    prog.brandId,
                    prog.brandTitle,
                    prog.programName,
                    prog.imageUrl,
                )
            }
        },
        onOpenBrand = prog.brandId?.takeIf { it > 0 }?.let { bid ->
            {
                onOpenBrand(
                    SmotrimBrandCard(
                        brandId = bid,
                        title = prog.brandTitle.ifBlank { prog.programName },
                        imageUrl = prog.imageUrl,
                    ),
                )
            }
        },
        onSearchOnPlatform = { onSearchProgramOnPlatform(prog.cleanedSearchTitle) },
    )
}

@Composable
private fun EpgProgramSlotCard(
    dayLabel: String,
    program: SmotrimEpgProgram,
    isRadioChannel: Boolean,
    nowMs: Long,
    isCompactPhone: Boolean,
    watchProgress: WatchProgressRecord?,
    downloadRecord: LocalDownloadRecord?,
    imageLoader: ImageLoader,
    onPrimaryClick: () -> Unit,
    onDownload: () -> Unit,
    onOpenBrand: (() -> Unit)?,
    onSearchOnPlatform: () -> Unit,
) {
    val isLive = program.isLiveAt(nowMs)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .tvFocusHighlight(RoundedCornerShape(12.dp))
            .clickable(onClick = onPrimaryClick),
        shape = RoundedCornerShape(12.dp),
        color = if (isLive) Color(0xFF211722) else SmotrimSurfaceDark,
        border = BorderStroke(1.dp, if (isLive) SmotrimLiveRed else SmotrimCardBorder),
    ) {
        Column(modifier = Modifier.padding(if (isCompactPhone) 8.dp else 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .width(if (isCompactPhone) 104.dp else 148.dp)
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(8.dp)),
                ) {
                    SmotrimAsyncImage(
                        url = program.imageUrl,
                        imageLoader = imageLoader,
                        contentDescription = program.programName,
                        fallbackTitle = program.startTimeHm,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Surface(
                        color = if (isLive) SmotrimLiveRed else Color(0xCC000000),
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier.align(Alignment.TopStart).padding(3.dp),
                    ) {
                        Text(
                            text = if (dayLabel.isNotBlank()) "$dayLabel ${program.startTimeHm}" else program.startTimeHm,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.5.dp),
                        )
                    }
                    if (watchProgress != null && watchProgress.progressFraction > 0.02f) {
                        LinearProgressIndicator(
                            progress = { watchProgress.progressFraction },
                            color = SmotrimGold,
                            trackColor = Color(0x66000000),
                            modifier = Modifier.fillMaxWidth().height(3.dp).align(Alignment.BottomCenter),
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = program.programName,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = if (isCompactPhone) 13.sp else 15.sp,
                        lineHeight = if (isCompactPhone) 17.sp else 20.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val meta = buildList {
                        if (program.durationMinutes > 0) add("${program.durationMinutes} мин")
                        if (program.genre.isNotBlank()) add(program.genre)
                        if (program.ageRestriction.isNotBlank()) add(program.ageRestriction)
                    }.joinToString(" • ")
                    if (meta.isNotBlank()) {
                        Text(meta, color = Color(0xFF8EA0BC), fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    if (!isCompactPhone && program.description.isNotBlank()) {
                        Text(
                            text = program.description,
                            color = Color(0xFFB3C0D6),
                            fontSize = 12.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                when {
                    program.hasArchiveVod -> {
                        Button(
                            onClick = onPrimaryClick,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF193C28),
                                contentColor = SmotrimArchiveGreen,
                            ),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
                            modifier = Modifier.tvFocusHighlight(RoundedCornerShape(20.dp)),
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(3.dp))
                            val resumeMin = watchProgress?.positionMs?.let { (it / 60_000L).toInt() } ?: 0
                            Text(
                                if (resumeMin > 0) "С $resumeMin мин" else "Архив HD",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        DownloadActionChip(downloadRecord = downloadRecord, onClick = onDownload)
                    }
                    program.hasAudioArchive -> {
                        Button(
                            onClick = onPrimaryClick,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF193C28),
                                contentColor = SmotrimArchiveGreen,
                            ),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
                            modifier = Modifier.tvFocusHighlight(RoundedCornerShape(20.dp)),
                        ) {
                            Icon(Icons.Filled.GraphicEq, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(3.dp))
                            Text("Запись", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                        }
                        DownloadActionChip(downloadRecord = downloadRecord, onClick = onDownload)
                    }
                    isLive -> {
                        Button(
                            onClick = onPrimaryClick,
                            colors = ButtonDefaults.buttonColors(containerColor = SmotrimLiveRed, contentColor = Color.White),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
                            modifier = Modifier.tvFocusHighlight(RoundedCornerShape(20.dp)),
                        ) {
                            Text(if (isRadioChannel) "● Слушать эфир" else "● Смотреть эфир", fontSize = 11.5.sp)
                        }
                    }
                    program.hasPlayableBrand && onOpenBrand != null -> {
                        OutlinedButton(
                            onClick = onOpenBrand,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
                            border = BorderStroke(1.dp, SmotrimCyan),
                            modifier = Modifier.tvFocusHighlight(RoundedCornerShape(20.dp)),
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = SmotrimCyan, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(3.dp))
                            Text(
                                text = if (program.brandEpisodesCount == 1) "В каталоге" else "Выпуски (${program.brandEpisodesCount})",
                                color = SmotrimCyan,
                                fontSize = 11.5.sp,
                            )
                        }
                    }
                    else -> {
                        OutlinedButton(
                            onClick = onSearchOnPlatform,
                            contentPadding = PaddingValues(horizontal = 9.dp, vertical = 4.dp),
                            modifier = Modifier.tvFocusHighlight(RoundedCornerShape(20.dp)),
                        ) {
                            Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(3.dp))
                            Text("Найти", fontSize = 11.5.sp)
                        }
                    }
                }

                Spacer(Modifier.weight(1f))
                if (onOpenBrand != null && (program.hasArchiveVod || program.hasAudioArchive || isLive)) {
                    OutlinedButton(
                        onClick = onOpenBrand,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 5.dp),
                        modifier = Modifier.tvFocusHighlight(RoundedCornerShape(20.dp)),
                    ) {
                        Text(if (isCompactPhone) "Цикл ›" else "Все выпуски ›", fontSize = 11.sp)
                    }
                }
            }
        }
    }
}
