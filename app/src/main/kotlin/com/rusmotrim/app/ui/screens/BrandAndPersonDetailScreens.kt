package com.rusmotrim.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.ImageLoader
import com.rusmotrim.app.data.model.EpisodeSortOrder
import com.rusmotrim.app.data.model.LocalDownloadRecord
import com.rusmotrim.app.data.model.LocalDownloadStatus
import com.rusmotrim.app.data.model.PersonFilmographyTab
import com.rusmotrim.app.data.model.SmotrimBrandCard
import com.rusmotrim.app.data.model.SmotrimEpisodeCard
import com.rusmotrim.app.data.model.SmotrimPersonCard
import com.rusmotrim.app.data.model.WatchProgressRecord
import com.rusmotrim.app.data.model.normalizeCountryNameRu
import com.rusmotrim.app.ui.BrandDetailUiState
import com.rusmotrim.app.ui.PersonDetailUiState
import com.rusmotrim.app.ui.components.DownloadActionChip
import com.rusmotrim.app.ui.components.SmotrimAsyncImage
import com.rusmotrim.app.ui.components.SmotrimBrandCardView
import com.rusmotrim.app.ui.components.SmotrimEpisodeRowCard
import com.rusmotrim.app.ui.components.SmotrimPersonChipCard
import com.rusmotrim.app.ui.components.SmotrimPersonPortraitImage
import com.rusmotrim.app.ui.theme.LocalIsDesktopApp
import com.rusmotrim.app.ui.theme.LocalIsTvInterface
import com.rusmotrim.app.ui.theme.SmotrimBgDark
import com.rusmotrim.app.ui.theme.SmotrimCyan
import com.rusmotrim.app.ui.theme.SmotrimGold
import com.rusmotrim.app.ui.theme.SmotrimImdbYellow
import com.rusmotrim.app.ui.theme.SmotrimKpOrange
import com.rusmotrim.app.ui.theme.SmotrimSurfaceDark
import com.rusmotrim.app.ui.theme.SmotrimSurfaceVariant
import com.rusmotrim.app.ui.theme.TvSafeSearchField
import com.rusmotrim.app.ui.theme.tvFocusHighlight
import com.rusmotrim.app.ui.theme.tvNoSelfFocus
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BrandDetailOverlayScreen(
    state: BrandDetailUiState,
    favoriteKeys: Set<String>,
    watchlistIds: Set<String>,
    watchHistoryById: Map<String, WatchProgressRecord>,
    downloadsByWorkId: Map<String, LocalDownloadRecord>,
    imageLoader: ImageLoader,
    onBack: () -> Unit,
    onToggleFavorite: (SmotrimBrandCard) -> Unit,
    onSelectSeason: (Int?) -> Unit,
    onEpisodeSearchChange: (String) -> Unit,
    onToggleEpisodeSortOrder: () -> Unit = {},
    onDownloadAllAudioChapters: () -> Unit = {},
    onLoadMoreEpisodes: () -> Unit,
    onPlayEpisode: (SmotrimEpisodeCard) -> Unit,
    onDownloadEpisode: (SmotrimEpisodeCard) -> Unit,
    onToggleWatchlistEpisode: (SmotrimEpisodeCard) -> Unit,
    onOpenPerson: (SmotrimPersonCard) -> Unit,
    onOpenSimilarBrand: (SmotrimBrandCard) -> Unit,
    onSearchOnPlatform: ((String) -> Unit)? = null,
) {
    BackHandler(onBack = onBack)

    val isTv = LocalIsTvInterface.current
    val isDesktop = LocalIsDesktopApp.current
    val card = state.detail?.card ?: state.fallbackCard
    val isFav = card != null && ("brand:${card.brandId}" in favoriteKeys)
    val playableEpisodes = remember(state.episodes) { state.episodes.filter { it.hasPlayableMedia } }
    val audioOnlyEpisodes = remember(state.episodes) { state.episodes.filter { !it.hasVideoVod && it.hasAudioVod } }
    // Smart resume target: if user already started or finished earlier chapters, jump to the first uncompleted chapter (or chapter with progress)!
    val resumeTargetEpisode = remember(playableEpisodes, watchHistoryById) {
        val inProgress = playableEpisodes.firstOrNull { ep ->
            val rec = ep.watchWorkId?.let(watchHistoryById::get)
            rec != null && !rec.isCompleted && rec.positionMs > 3_000L
        }
        if (inProgress != null) {
            inProgress
        } else {
            val anyWatched = playableEpisodes.any { ep -> ep.watchWorkId?.let(watchHistoryById::get) != null }
            if (anyWatched) {
                playableEpisodes.firstOrNull { ep -> ep.watchWorkId?.let(watchHistoryById::get)?.isCompleted != true }
                    ?: playableEpisodes.firstOrNull()
            } else {
                playableEpisodes.firstOrNull()
            }
        }
    }
    val firstPlayable = resumeTargetEpisode ?: playableEpisodes.firstOrNull()
    val savedAudioChaptersCount = remember(audioOnlyEpisodes, downloadsByWorkId) {
        audioOnlyEpisodes.count { ep ->
            ep.watchWorkId?.let(downloadsByWorkId::get)?.status == LocalDownloadStatus.COMPLETED
        }
    }
    val detailListState = rememberLazyListState()
    var isSimilarExpanded by rememberSaveable(state.brandId) { mutableStateOf(false) }
    var isPersonsExpanded by rememberSaveable(state.brandId) { mutableStateOf(false) }

    val backFocusRequester = remember { FocusRequester() }
    val heroPlayFocusRequester = remember { FocusRequester() }
    var autoFocusedPlayForBrandId by remember { mutableStateOf(-1) }

    // Immediate D-Pad focus when entering the Brand Detail screen so cursor is ALWAYS active and movable!
    LaunchedEffect(state.brandId) {
        delay(45L)
        if (firstPlayable != null) {
            autoFocusedPlayForBrandId = state.brandId
            runCatching { heroPlayFocusRequester.requestFocus() }
                .onFailure { runCatching { backFocusRequester.requestFocus() } }
        } else {
            runCatching { backFocusRequester.requestFocus() }
        }
    }
    LaunchedEffect(state.brandId, firstPlayable?.episodeId) {
        if (firstPlayable != null && autoFocusedPlayForBrandId != state.brandId) {
            autoFocusedPlayForBrandId = state.brandId
            delay(45L)
            runCatching { heroPlayFocusRequester.requestFocus() }
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(SmotrimBgDark),
    ) {
        val viewportWidth = maxWidth
        val isCompactPhone = viewportWidth < 600.dp
        val isShortTvViewport = isTv || maxHeight < 660.dp
        val pad = if (isCompactPhone) 12.dp else 18.dp

        Column(modifier = Modifier.fillMaxSize()) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SmotrimSurfaceDark)
                    .padding(horizontal = 10.dp, vertical = if (isShortTvViewport) 5.dp else 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .focusRequester(backFocusRequester)
                        .focusProperties {
                            if (firstPlayable != null) {
                                down = heroPlayFocusRequester
                            }
                        }
                        .tvFocusHighlight(CircleShape),
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад")
                }
                Text(
                    text = card?.title ?: "Проект Смотрим",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (card != null) {
                    IconButton(
                        onClick = { onToggleFavorite(card) },
                        modifier = Modifier.tvFocusHighlight(CircleShape),
                    ) {
                        Icon(
                            imageVector = if (isFav) Icons.Filled.Star else Icons.Outlined.StarBorder,
                            contentDescription = "В Избранное",
                            tint = if (isFav) SmotrimGold else Color(0xFFB3C0D6),
                        )
                    }
                }
            }

            LazyColumn(
                state = detailListState,
                modifier = Modifier.fillMaxSize().tvNoSelfFocus(),
                contentPadding = PaddingValues(horizontal = pad, vertical = if (isShortTvViewport) 10.dp else 14.dp),
                verticalArrangement = Arrangement.spacedBy(if (isShortTvViewport) 10.dp else 14.dp),
            ) {
                // Hero Metadata Block
                if (card != null) {
                    item(key = "hero_info") {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            if (isCompactPhone) {
                                SmotrimAsyncImage(
                                    url = card.imageUrl ?: card.posterUrl,
                                    imageLoader = imageLoader,
                                    contentDescription = card.title,
                                    fallbackTitle = card.title,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(16f / 9f)
                                        .clip(RoundedCornerShape(12.dp)),
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                verticalAlignment = Alignment.Top,
                            ) {
                                if (!isCompactPhone) {
                                    SmotrimAsyncImage(
                                        url = card.imageUrl ?: card.posterUrl,
                                        imageLoader = imageLoader,
                                        contentDescription = card.title,
                                        fallbackTitle = card.title,
                                        modifier = Modifier
                                            .width(if (isShortTvViewport) 216.dp else 260.dp)
                                            .aspectRatio(16f / 10f)
                                            .clip(RoundedCornerShape(12.dp)),
                                    )
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        if (card.typeName.isNotBlank()) {
                                            Surface(color = Color(0xFF0A3958), shape = RoundedCornerShape(6.dp)) {
                                                Text(
                                                    card.typeName,
                                                    color = SmotrimCyan,
                                                    fontSize = 11.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                                )
                                            }
                                        }
                                        card.ratingKp?.let { kp ->
                                            Text(String.format("КП %.1f", kp), color = SmotrimKpOrange, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                        }
                                        card.ratingImdb?.let { im ->
                                            Text(String.format("IMDb %.1f", im), color = SmotrimImdbYellow, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                        }
                                        if (card.ageRestriction.isNotBlank()) {
                                            Text(card.ageRestriction, color = Color(0xFF9EB1CE), fontSize = 12.sp)
                                        }
                                    }

                                    if (card.narratorLabel.isNotBlank()) {
                                        Text(
                                            text = "🎙 Чтец / Исполнитель: ${card.narratorLabel}",
                                            color = SmotrimGold,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 13.sp,
                                        )
                                    }

                                    val metaLine = buildList {
                                        if (card.yearLabel.isNotBlank()) add(card.yearLabel)
                                        state.detail?.countries?.map(::normalizeCountryNameRu)?.filter { it.isNotBlank() }?.distinct()
                                            ?.takeIf { it.isNotEmpty() }?.let { add(it.joinToString(", ")) }
                                        state.detail?.genres?.takeIf { it.isNotEmpty() }?.let { add(it.joinToString(", ")) }
                                        card.channels.firstOrNull()?.title?.takeIf { it.isNotBlank() }?.let(::add)
                                    }.joinToString(" • ")
                                    if (metaLine.isNotBlank()) {
                                        Text(metaLine, color = Color(0xFF9EB1CE), fontSize = 12.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }

                                    if (card.description.isNotBlank()) {
                                        Text(
                                            text = card.description,
                                            color = Color(0xFFD5E1F2),
                                            fontSize = 13.sp,
                                            lineHeight = 18.sp,
                                            maxLines = if (isShortTvViewport) 3 else 5,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }

                                    if (firstPlayable != null) {
                                        Spacer(Modifier.height(2.dp))
                                        val firstWId = firstPlayable.watchWorkId
                                        val firstProg = firstWId?.let(watchHistoryById::get)
                                        val resumeIdx = playableEpisodes.indexOfFirst { it.episodeId == firstPlayable.episodeId }
                                        val playBtnLabel = when {
                                            card.isAudioProject && playableEpisodes.size == 1 -> "Слушать"
                                            card.isAudioBookOrPlay && (firstProg != null || resumeIdx > 0) ->
                                                "Продолжить (гл. ${resumeIdx + 1})"
                                            card.isAudioBookOrPlay -> "Слушать с 1-й главы"
                                            card.isAudioProject -> "Слушать выпуск"
                                            state.episodes.size == 1 -> "Архив"
                                            else -> "Смотреть выпуск"
                                        }
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Button(
                                                onClick = { onPlayEpisode(firstPlayable) },
                                                modifier = Modifier
                                                    .focusRequester(heroPlayFocusRequester)
                                                    .tvFocusHighlight(RoundedCornerShape(20.dp)),
                                            ) {
                                                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text(playBtnLabel)
                                            }
                                            if (audioOnlyEpisodes.size >= 2) {
                                                val allSaved = savedAudioChaptersCount >= audioOnlyEpisodes.size
                                                OutlinedButton(
                                                    onClick = onDownloadAllAudioChapters,
                                                    enabled = !state.isBatchDownloadingAll && !allSaved,
                                                    modifier = Modifier.tvFocusHighlight(RoundedCornerShape(20.dp)),
                                                ) {
                                                    Icon(
                                                        Icons.Filled.Download,
                                                        contentDescription = null,
                                                        tint = SmotrimCyan,
                                                        modifier = Modifier.size(17.dp),
                                                    )
                                                    Spacer(Modifier.width(5.dp))
                                                    Text(
                                                        text = when {
                                                            allSaved -> "Все главы сохранены (${audioOnlyEpisodes.size})"
                                                            state.isBatchDownloadingAll -> "Добавляю главы…"
                                                            savedAudioChaptersCount > 0 ->
                                                                "Скачать все в MP3 ($savedAudioChaptersCount/${state.totalEpisodes.coerceAtLeast(audioOnlyEpisodes.size)})"
                                                            else ->
                                                                "Скачать все главы в MP3 (${state.totalEpisodes.coerceAtLeast(audioOnlyEpisodes.size)})"
                                                        },
                                                        fontSize = 12.5.sp,
                                                    )
                                                }
                                            } else {
                                                DownloadActionChip(
                                                    downloadRecord = firstWId?.let(downloadsByWorkId::get),
                                                    onClick = { onDownloadEpisode(firstPlayable) },
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Seasons selector (for multi-season series & shows)
                val seasons = state.detail?.seasons.orEmpty()
                if (seasons.size > 1) {
                    item(key = "seasons_strip") {
                        LazyRow(
                            modifier = Modifier.fillMaxWidth().tvNoSelfFocus(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            item(key = "season_all") {
                                FilterChip(
                                    selected = state.selectedSeasonId == null,
                                    onClick = { onSelectSeason(null) },
                                    label = { Text("Все сезоны") },
                                    modifier = Modifier.tvFocusHighlight(RoundedCornerShape(10.dp)),
                                )
                            }
                            items(seasons, key = { it.seasonId }) { season ->
                                FilterChip(
                                    selected = state.selectedSeasonId == season.seasonId,
                                    onClick = { onSelectSeason(season.seasonId) },
                                    label = { Text(season.displayTitle) },
                                    modifier = Modifier.tvFocusHighlight(RoundedCornerShape(10.dp)),
                                )
                            }
                        }
                    }
                }

                // Cast / Hosts strip (clickable header to expand all + Desktop scroll arrows)
                val persons = state.detail?.persons.orEmpty()
                if (persons.isNotEmpty()) {
                    item(key = "persons_strip") {
                        val personsRowState = rememberLazyListState()
                        val scope = rememberCoroutineScope()
                        val canScrollLeft by remember { derivedStateOf { personsRowState.firstVisibleItemIndex > 0 || personsRowState.firstVisibleItemScrollOffset > 0 } }
                        val canScrollRight by remember { derivedStateOf { personsRowState.canScrollForward } }

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .tvFocusHighlight(RoundedCornerShape(10.dp))
                                        .clickable { isPersonsExpanded = !isPersonsExpanded }
                                        .padding(horizontal = 6.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        text = if (isCompactPhone) {
                                            "Участники и актёры (${persons.size})"
                                        } else {
                                            "Участники, ведущие и актёры (${persons.size})"
                                        },
                                        fontWeight = FontWeight.Bold,
                                        fontSize = if (isCompactPhone) 15.sp else 15.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    if (!isPersonsExpanded && isDesktop && !isTv && (canScrollLeft || canScrollRight)) {
                                        IconButton(
                                            onClick = {
                                                scope.launch {
                                                    personsRowState.animateScrollToItem((personsRowState.firstVisibleItemIndex - 4).coerceAtLeast(0))
                                                }
                                            },
                                            enabled = canScrollLeft,
                                            modifier = Modifier.size(30.dp),
                                        ) {
                                            Icon(
                                                Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                                contentDescription = "Влево",
                                                tint = if (canScrollLeft) SmotrimCyan else Color(0xFF44536B),
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                scope.launch {
                                                    personsRowState.animateScrollToItem(
                                                        (personsRowState.firstVisibleItemIndex + 4).coerceAtMost((persons.size - 1).coerceAtLeast(0)),
                                                    )
                                                }
                                            },
                                            enabled = canScrollRight,
                                            modifier = Modifier.size(30.dp),
                                        ) {
                                            Icon(
                                                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                                contentDescription = "Вправо",
                                                tint = if (canScrollRight) SmotrimCyan else Color(0xFF44536B),
                                            )
                                        }
                                    }
                                    if (persons.size > 3) {
                                        Surface(
                                            modifier = Modifier
                                                .tvFocusHighlight(RoundedCornerShape(10.dp))
                                                .clickable { isPersonsExpanded = !isPersonsExpanded },
                                            shape = RoundedCornerShape(10.dp),
                                            color = SmotrimSurfaceDark,
                                            border = BorderStroke(1.dp, Color(0xFF2A3954)),
                                        ) {
                                            Text(
                                                text = when {
                                                    isPersonsExpanded -> "Свернуть"
                                                    isCompactPhone -> "Все ›"
                                                    else -> "Все (${persons.size}) ›"
                                                },
                                                color = SmotrimCyan,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                softWrap = false,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                            )
                                        }
                                    }
                                }
                            }

                            if (isPersonsExpanded) {
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    persons.forEach { per ->
                                        SmotrimPersonChipCard(
                                            person = per,
                                            imageLoader = imageLoader,
                                            onClick = { onOpenPerson(per) },
                                        )
                                    }
                                }
                            } else {
                                LazyRow(
                                    state = personsRowState,
                                    modifier = Modifier.fillMaxWidth().tvNoSelfFocus(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    items(persons, key = { it.personId }) { per ->
                                        SmotrimPersonChipCard(
                                            person = per,
                                            imageLoader = imageLoader,
                                            onClick = { onOpenPerson(per) },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Episodes Header + Sort Order Toggle (С 1-й главы ↑ / Новые ↓) + Inline Episode Search
                item(key = "episodes_header") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            val sectionHeader = if (card?.isAudioBookOrPlay == true) "Главы и части" else "Выпуски и серии"
                            Text(
                                text = sectionHeader + if (state.totalEpisodes > 0) " (${state.totalEpisodes})" else "",
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                modifier = Modifier.weight(1f),
                            )
                            if (state.totalEpisodes > 1 || state.episodes.size > 1) {
                                Surface(
                                    modifier = Modifier
                                        .tvFocusHighlight(RoundedCornerShape(10.dp))
                                        .clickable(onClick = onToggleEpisodeSortOrder),
                                    shape = RoundedCornerShape(10.dp),
                                    color = SmotrimSurfaceDark,
                                    border = BorderStroke(1.dp, Color(0xFF2A3954)),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    ) {
                                        Icon(
                                            Icons.AutoMirrored.Filled.Sort,
                                            contentDescription = null,
                                            tint = SmotrimGold,
                                            modifier = Modifier.size(15.dp),
                                        )
                                        Text(
                                            text = state.episodeSortOrder.shortRu,
                                            color = SmotrimCyan,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            softWrap = false,
                                        )
                                    }
                                }
                            }
                        }
                        if (state.totalEpisodes > 6 || state.episodeSearchQuery.isNotEmpty()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                TvSafeSearchField(
                                    value = state.episodeSearchQuery,
                                    onValueChange = onEpisodeSearchChange,
                                    onSubmit = {},
                                    placeholder = "Поиск выпуска внутри «${card?.title.orEmpty()}»…",
                                    modifier = Modifier.weight(1f),
                                )
                                if (state.episodeSearchQuery.isNotEmpty()) {
                                    IconButton(onClick = { onEpisodeSearchChange("") }) {
                                        Icon(Icons.Filled.Clear, contentDescription = "Очистить")
                                    }
                                }
                            }
                        }
                    }
                }

                if (state.isLoadingEpisodes && state.episodes.isEmpty()) {
                    item(key = "ep_loading") {
                        Box(modifier = Modifier.fillMaxWidth().padding(28.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = SmotrimCyan)
                        }
                    }
                } else if (state.episodes.isEmpty()) {
                    item(key = "ep_empty_archive") {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = SmotrimSurfaceDark,
                            border = BorderStroke(1.dp, Color(0xFF2A3954)),
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text(
                                    text = if (state.episodeSearchQuery.isNotBlank()) {
                                        "По фильтру «${state.episodeSearchQuery}» внутри проекта выпуски не найдены."
                                    } else {
                                        "В открытом архиве платформы «Смотрим» у этого проекта сейчас нет доступных для воспроизведения файлов (истёк срок прав на онлайн-показ или страница опубликована как анонс)."
                                    },
                                    color = Color(0xFFB3C0D6),
                                    fontSize = 13.sp,
                                    lineHeight = 18.sp,
                                )
                                if (state.episodeSearchQuery.isNotBlank()) {
                                    OutlinedButton(
                                        onClick = { onEpisodeSearchChange("") },
                                        modifier = Modifier.tvFocusHighlight(RoundedCornerShape(12.dp)),
                                    ) {
                                        Text("Сбросить фильтр выпусков")
                                    }
                                } else if (onSearchOnPlatform != null && !card?.title.isNullOrBlank()) {
                                    OutlinedButton(
                                        onClick = { onSearchOnPlatform(card!!.title) },
                                        modifier = Modifier.tvFocusHighlight(RoundedCornerShape(12.dp)),
                                    ) {
                                        Icon(Icons.Filled.Search, contentDescription = null, tint = SmotrimCyan, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Поискать записи по названию на всей платформе", fontSize = 12.5.sp)
                                    }
                                }
                            }
                        }
                    }
                } else {
                    val isMultiPart = state.totalEpisodes > 1 || state.episodes.size > 1
                    val isAudioBookOrPlay = card?.isAudioBookOrPlay == true
                    val parentTitle = card?.title.orEmpty()

                    itemsIndexed(state.episodes, key = { _, ep -> ep.episodeId }) { idx, ep ->
                        if (idx >= state.episodes.size - 6 && state.hasMoreEpisodes && !state.isLoadingEpisodes) {
                            LaunchedEffect(state.episodes.size) { onLoadMoreEpisodes() }
                        }
                        val resolvedPartNum = remember(ep.title, ep.number, idx, state.totalEpisodes, state.episodeSortOrder, isMultiPart) {
                            if (!isMultiPart) {
                                null
                            } else {
                                ep.extractTitleSequenceNumber()
                                    ?: when (state.episodeSortOrder) {
                                        EpisodeSortOrder.CHRONOLOGICAL_ASC -> idx + 1
                                        EpisodeSortOrder.NEWEST_FIRST ->
                                            if (state.totalEpisodes >= state.episodes.size && state.totalEpisodes > 0) {
                                                (state.totalEpisodes - idx).takeIf { it > 0 }
                                            } else {
                                                ep.number.takeIf { it > 0 }
                                            }
                                    }
                            }
                        }
                        val badgeLabel = remember(resolvedPartNum, isMultiPart, isAudioBookOrPlay, card?.isMovieOrSeries) {
                            when {
                                !isMultiPart || resolvedPartNum == null || resolvedPartNum <= 0 -> null
                                isAudioBookOrPlay -> "Часть $resolvedPartNum"
                                card?.isMovieOrSeries == true -> "Серия $resolvedPartNum"
                                else -> "№ $resolvedPartNum"
                            }
                        }
                        val cleanRowTitle = remember(ep.title, parentTitle, isMultiPart, isAudioBookOrPlay, resolvedPartNum) {
                            ep.formatInsideBrandTitle(
                                parentBrandTitle = parentTitle,
                                isMultiPartBrand = isMultiPart,
                                isAudioBookOrPlay = isAudioBookOrPlay,
                                resolvedPartNumber = resolvedPartNum,
                            )
                        }
                        val wId = ep.watchWorkId
                        SmotrimEpisodeRowCard(
                            episode = ep.copy(
                                imageUrl = ep.imageUrl ?: card?.bestImageUrl,
                            ),
                            imageLoader = imageLoader,
                            watchProgress = wId?.let(watchHistoryById::get),
                            downloadRecord = wId?.let(downloadsByWorkId::get),
                            isInWatchlist = wId != null && wId in watchlistIds,
                            onPlay = { onPlayEpisode(ep) },
                            onDownload = { onDownloadEpisode(ep) },
                            onToggleWatchlist = { onToggleWatchlistEpisode(ep) },
                            compactMobile = isCompactPhone,
                            titleOverride = cleanRowTitle,
                            partBadgeLabel = badgeLabel,
                            showBrandEyebrow = false,
                        )
                    }
                }

                // Similar Projects (clickable heading expands full multi-column grid + Desktop ‹/› scroll buttons)
                val similar = state.detail?.similarBrands.orEmpty()
                if (similar.isNotEmpty()) {
                    item(key = "similar_brands") {
                        val similarRowState = rememberLazyListState()
                        val scope = rememberCoroutineScope()
                        val canScrollLeft by remember { derivedStateOf { similarRowState.firstVisibleItemIndex > 0 || similarRowState.firstVisibleItemScrollOffset > 0 } }
                        val canScrollRight by remember { derivedStateOf { similarRowState.canScrollForward } }
                        val gridCols = when {
                            isCompactPhone -> 2
                            viewportWidth < 960.dp -> 3
                            else -> 4
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Spacer(Modifier.height(4.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .tvFocusHighlight(RoundedCornerShape(10.dp))
                                        .clickable { isSimilarExpanded = !isSimilarExpanded }
                                        .padding(horizontal = 6.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        text = if (isCompactPhone) {
                                            "Похожие проекты (${similar.size})"
                                        } else {
                                            "Похожие проекты на «Смотрим» (${similar.size})"
                                        },
                                        fontWeight = FontWeight.Bold,
                                        fontSize = if (isCompactPhone) 15.sp else 16.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    if (!isSimilarExpanded && isDesktop && !isTv && (canScrollLeft || canScrollRight)) {
                                        IconButton(
                                            onClick = {
                                                scope.launch {
                                                    similarRowState.animateScrollToItem((similarRowState.firstVisibleItemIndex - 3).coerceAtLeast(0))
                                                }
                                            },
                                            enabled = canScrollLeft,
                                            modifier = Modifier.size(30.dp),
                                        ) {
                                            Icon(
                                                Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                                contentDescription = "Листать влево",
                                                tint = if (canScrollLeft) SmotrimCyan else Color(0xFF44536B),
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                scope.launch {
                                                    similarRowState.animateScrollToItem(
                                                        (similarRowState.firstVisibleItemIndex + 3).coerceAtMost((similar.size - 1).coerceAtLeast(0)),
                                                    )
                                                }
                                            },
                                            enabled = canScrollRight,
                                            modifier = Modifier.size(30.dp),
                                        ) {
                                            Icon(
                                                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                                contentDescription = "Листать вправо",
                                                tint = if (canScrollRight) SmotrimCyan else Color(0xFF44536B),
                                            )
                                        }
                                    }
                                    Surface(
                                        modifier = Modifier
                                            .tvFocusHighlight(RoundedCornerShape(10.dp))
                                            .clickable { isSimilarExpanded = !isSimilarExpanded },
                                        shape = RoundedCornerShape(10.dp),
                                        color = SmotrimSurfaceDark,
                                        border = BorderStroke(1.dp, Color(0xFF2A3954)),
                                    ) {
                                        Text(
                                            text = when {
                                                isSimilarExpanded -> "Свернуть"
                                                isCompactPhone -> "Все ›"
                                                else -> "Раскрыть (${similar.size}) ›"
                                            },
                                            color = SmotrimCyan,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            softWrap = false,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        )
                                    }
                                }
                            }

                            if (isSimilarExpanded) {
                                similar.chunked(gridCols).forEach { rowBrands ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        rowBrands.forEach { sim ->
                                            SmotrimBrandCardView(
                                                brand = sim,
                                                imageLoader = imageLoader,
                                                isFavorite = "brand:${sim.brandId}" in favoriteKeys,
                                                onClick = { onOpenSimilarBrand(sim) },
                                                onLongClick = { onToggleFavorite(sim) },
                                                modifier = Modifier.weight(1f),
                                            )
                                        }
                                        repeat(gridCols - rowBrands.size) {
                                            Spacer(Modifier.weight(1f))
                                        }
                                    }
                                }
                            } else {
                                LazyRow(
                                    state = similarRowState,
                                    modifier = Modifier.fillMaxWidth().tvNoSelfFocus(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    items(similar, key = { it.brandId }) { sim ->
                                        SmotrimBrandCardView(
                                            brand = sim,
                                            imageLoader = imageLoader,
                                            isFavorite = "brand:${sim.brandId}" in favoriteKeys,
                                            onClick = { onOpenSimilarBrand(sim) },
                                            onLongClick = { onToggleFavorite(sim) },
                                            modifier = Modifier.width(if (isCompactPhone) 200.dp else 240.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PersonDetailOverlayScreen(
    state: PersonDetailUiState,
    favoriteKeys: Set<String>,
    imageLoader: ImageLoader,
    onBack: () -> Unit,
    onToggleFavorite: (SmotrimPersonCard) -> Unit,
    onOpenBrand: (SmotrimBrandCard) -> Unit,
) {
    BackHandler(onBack = onBack)
    val person = state.person
    val isFav = person != null && ("person:${person.personId}" in favoriteKeys)
    val personBackFocusRequester = remember { FocusRequester() }
    LaunchedEffect(person?.personId) {
        delay(45L)
        runCatching { personBackFocusRequester.requestFocus() }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SmotrimBgDark),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(SmotrimSurfaceDark)
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .focusRequester(personBackFocusRequester)
                    .tvFocusHighlight(CircleShape),
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад")
            }
            Text(
                text = person?.fullName ?: "Персона",
                fontWeight = FontWeight.Bold,
                fontSize = 16.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (person != null) {
                IconButton(onClick = { onToggleFavorite(person) }, modifier = Modifier.tvFocusHighlight(CircleShape)) {
                    Icon(
                        if (isFav) Icons.Filled.Star else Icons.Outlined.StarBorder,
                        contentDescription = "В Избранное",
                        tint = if (isFav) SmotrimGold else Color(0xFFB3C0D6),
                    )
                }
            }
        }

        if (state.isLoading && person == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = SmotrimCyan)
            }
        } else if (person != null) {
            LazyColumn(
                modifier = Modifier.fillMaxSize().tvNoSelfFocus(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                item(key = "person_bio") {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        SmotrimPersonPortraitImage(
                            fullName = person.fullName,
                            remoteAvatarUrl = person.avatarUrl,
                            imageLoader = imageLoader,
                            iconSizeDp = 44,
                            modifier = Modifier.size(96.dp).clip(CircleShape),
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(person.fullName, fontWeight = FontWeight.Bold, fontSize = 19.sp)
                            if (person.activity.isNotBlank()) {
                                Text(person.activity, color = SmotrimCyan, fontSize = 13.sp)
                            }
                            if (person.bio.isNotBlank()) {
                                Text(person.bio, color = Color(0xFFD5E1F2), fontSize = 13.5.sp, lineHeight = 19.sp)
                            }
                        }
                    }
                }

                if (person.brands.isNotEmpty()) {
                    item(key = "person_brands") {
                        var selectedFilmographyTab by remember(person.personId) { mutableStateOf(PersonFilmographyTab.ALL) }
                        val moviesAndSeries = remember(person.brands) {
                            person.brands.filter { (it.isMovieOrSeries || it.isCartoon) && !it.isSpectacle && !it.isDocumentary && !it.isAudioProject }
                        }
                        val spectacles = remember(person.brands) {
                            person.brands.filter { it.isSpectacle && !it.isAudioProject }
                        }
                        val phonotekaWorks = remember(person.brands) {
                            person.brands.filter { it.isAudioProject || it.isAudioBookOrPlay }
                        }
                        val docsAndPrograms = remember(person.brands) {
                            person.brands.filter {
                                !it.isAudioProject && !it.isAudioBookOrPlay &&
                                    (it.isDocumentary || (!it.isMovieOrSeries && !it.isSpectacle && !it.isCartoon))
                            }
                        }
                        val activeList = when (selectedFilmographyTab) {
                            PersonFilmographyTab.ALL -> person.brands
                            PersonFilmographyTab.MOVIES_AND_SERIES -> moviesAndSeries
                            PersonFilmographyTab.SPECTACLES -> spectacles
                            PersonFilmographyTab.PHONOTEKA -> phonotekaWorks
                            PersonFilmographyTab.DOCS_AND_PROGRAMS -> docsAndPrograms
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "Фильмография, фонотека и передачи (${person.brands.size})",
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                            )
                            LazyRow(
                                modifier = Modifier.fillMaxWidth().tvNoSelfFocus(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                item(key = "pft_all") {
                                    FilterChip(
                                        selected = selectedFilmographyTab == PersonFilmographyTab.ALL,
                                        onClick = { selectedFilmographyTab = PersonFilmographyTab.ALL },
                                        label = { Text("Все (${person.brands.size})") },
                                        modifier = Modifier.tvFocusHighlight(RoundedCornerShape(10.dp)),
                                    )
                                }
                                if (moviesAndSeries.isNotEmpty()) {
                                    item(key = "pft_movies") {
                                        FilterChip(
                                            selected = selectedFilmographyTab == PersonFilmographyTab.MOVIES_AND_SERIES,
                                            onClick = { selectedFilmographyTab = PersonFilmographyTab.MOVIES_AND_SERIES },
                                            label = { Text("Фильмы и сериалы (${moviesAndSeries.size})") },
                                            modifier = Modifier.tvFocusHighlight(RoundedCornerShape(10.dp)),
                                        )
                                    }
                                }
                                if (spectacles.isNotEmpty()) {
                                    item(key = "pft_spectacles") {
                                        FilterChip(
                                            selected = selectedFilmographyTab == PersonFilmographyTab.SPECTACLES,
                                            onClick = { selectedFilmographyTab = PersonFilmographyTab.SPECTACLES },
                                            label = { Text("Спектакли (${spectacles.size})") },
                                            modifier = Modifier.tvFocusHighlight(RoundedCornerShape(10.dp)),
                                        )
                                    }
                                }
                                if (phonotekaWorks.isNotEmpty()) {
                                    item(key = "pft_phonoteka") {
                                        FilterChip(
                                            selected = selectedFilmographyTab == PersonFilmographyTab.PHONOTEKA,
                                            onClick = { selectedFilmographyTab = PersonFilmographyTab.PHONOTEKA },
                                            label = { Text("Фонотека (${phonotekaWorks.size})") },
                                            modifier = Modifier.tvFocusHighlight(RoundedCornerShape(10.dp)),
                                        )
                                    }
                                }
                                if (docsAndPrograms.isNotEmpty()) {
                                    item(key = "pft_programs") {
                                        FilterChip(
                                            selected = selectedFilmographyTab == PersonFilmographyTab.DOCS_AND_PROGRAMS,
                                            onClick = { selectedFilmographyTab = PersonFilmographyTab.DOCS_AND_PROGRAMS },
                                            label = { Text("Документальное и передачи (${docsAndPrograms.size})") },
                                            modifier = Modifier.tvFocusHighlight(RoundedCornerShape(10.dp)),
                                        )
                                    }
                                }
                            }

                            val rows = activeList.chunked(3)
                            rows.forEach { rowBrands ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    rowBrands.forEach { b ->
                                        SmotrimBrandCardView(
                                            brand = b,
                                            imageLoader = imageLoader,
                                            isFavorite = "brand:${b.brandId}" in favoriteKeys,
                                            onClick = { onOpenBrand(b) },
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                    repeat(3 - rowBrands.size) {
                                        Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
