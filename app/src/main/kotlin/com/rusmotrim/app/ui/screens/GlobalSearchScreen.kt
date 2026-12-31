package com.rusmotrim.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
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
import com.rusmotrim.app.data.model.SmotrimEpisodeCard
import com.rusmotrim.app.data.model.SmotrimPersonCard
import com.rusmotrim.app.data.model.SmotrimPlotCard
import com.rusmotrim.app.data.model.SmotrimSearchSectionFilter
import com.rusmotrim.app.data.model.WatchProgressRecord
import com.rusmotrim.app.data.model.buildSmotrimVideoWorkId
import com.rusmotrim.app.ui.GlobalSearchUiState
import com.rusmotrim.app.ui.components.SmotrimBrandCardView
import com.rusmotrim.app.ui.components.SmotrimEpisodeRowCard
import com.rusmotrim.app.ui.components.SmotrimPersonChipCard
import com.rusmotrim.app.ui.components.SmotrimPlotRowCard
import com.rusmotrim.app.ui.theme.LocalIsTvInterface
import com.rusmotrim.app.ui.theme.SmotrimCardBorder
import com.rusmotrim.app.ui.theme.SmotrimCyan
import com.rusmotrim.app.ui.theme.SmotrimGold
import com.rusmotrim.app.ui.theme.SmotrimSurfaceDark
import com.rusmotrim.app.ui.theme.TvSafeSearchField
import com.rusmotrim.app.ui.theme.tvFocusHighlight
import com.rusmotrim.app.ui.theme.tvNoSelfFocus

private val QUICK_DISCOVERY_QUERIES = listOf(
    "Тихий Дон",
    "Мастер и Маргарита",
    "Пешком",
    "Белая студия",
    "Линия жизни",
    "Энигма",
    "Агора",
    "Тайны следствия",
    "Аудиокнига",
    "Радиоспектакль",
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GlobalSearchScreen(
    state: GlobalSearchUiState,
    hideRegionalContent: Boolean,
    recentQueries: List<String>,
    favoriteKeys: Set<String>,
    watchlistIds: Set<String>,
    watchHistoryById: Map<String, WatchProgressRecord>,
    downloadsByWorkId: Map<String, LocalDownloadRecord>,
    imageLoader: ImageLoader,
    focusSearchTrigger: Int = 0,
    returnBackLabel: String? = null,
    onNavigateBack: (() -> Unit)? = null,
    onQueryChange: (String) -> Unit,
    onSubmitSearch: (String?) -> Unit,
    onClearRecentQueries: () -> Unit,
    onSelectSection: (SmotrimSearchSectionFilter) -> Unit,
    onSelectChannelFilter: (Int?) -> Unit,
    onOpenBrand: (SmotrimBrandCard) -> Unit,
    onToggleFavoriteBrand: (SmotrimBrandCard) -> Unit,
    onPlayEpisode: (SmotrimEpisodeCard) -> Unit,
    onDownloadEpisode: (SmotrimEpisodeCard) -> Unit,
    onToggleWatchlistEpisode: (SmotrimEpisodeCard) -> Unit,
    onPlayPlot: (SmotrimPlotCard) -> Unit,
    onDownloadPlot: (SmotrimPlotCard) -> Unit,
    onOpenPerson: (SmotrimPersonCard) -> Unit,
    onOpenChannel: (SmotrimChannelCard) -> Unit,
) {
    if (onNavigateBack != null) {
        BackHandler(onBack = onNavigateBack)
    }
    val searchFocusRequester = remember { FocusRequester() }
    LaunchedEffect(focusSearchTrigger) {
        if (focusSearchTrigger > 0) {
            runCatching { searchFocusRequester.requestFocus() }
        }
    }

    val filtered = remember(state.rawResult, hideRegionalContent, state.channelIdFilter) {
        state.rawResult?.filtered(
            hideRegional = hideRegionalContent,
            channelIdFilter = state.channelIdFilter,
        )
    }

    val isTv = LocalIsTvInterface.current
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isCompactPhone = maxWidth < 600.dp
        val isCompactTvViewport = isTv || (maxWidth >= 720.dp && maxHeight < 660.dp)
        val pad = if (isCompactPhone) 12.dp else 16.dp
        val sec = state.sectionFilter

        LazyColumn(
            modifier = Modifier.fillMaxSize().tvNoSelfFocus(),
            contentPadding = PaddingValues(
                start = pad,
                end = pad,
                top = 8.dp,
                bottom = 24.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Search Input Bar + Contextual Return Button (← Назад в Эфир и Архив / Кинозал / Главную)
            item(key = "search_input_bar") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(if (isCompactPhone) 6.dp else 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (onNavigateBack != null) {
                        Surface(
                            modifier = Modifier
                                .tvFocusHighlight(RoundedCornerShape(12.dp))
                                .clickable(onClick = onNavigateBack),
                            shape = RoundedCornerShape(12.dp),
                            color = SmotrimSurfaceDark,
                            border = BorderStroke(1.dp, SmotrimCyan),
                        ) {
                            if (isCompactPhone) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 13.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = "Назад",
                                        tint = SmotrimCyan,
                                        modifier = Modifier.size(19.dp),
                                    )
                                }
                            } else {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = "Назад",
                                        tint = SmotrimCyan,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text(
                                        text = if (!returnBackLabel.isNullOrBlank()) returnBackLabel else "Назад",
                                        color = SmotrimCyan,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.sp,
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                }
                            }
                        }
                    }
                    TvSafeSearchField(
                        value = state.query,
                        onValueChange = onQueryChange,
                        onSubmit = { onSubmitSearch(null) },
                        placeholder = if (isCompactPhone) {
                            "Фильмы, сериалы, передачи, персоны…"
                        } else {
                            "Фильмы, сериалы, передачи, выпуски, персоны, подкасты…"
                        },
                        focusRequester = searchFocusRequester,
                        showInlineClear = !isTv,
                        modifier = Modifier.weight(1f),
                    )
                    if (isTv && state.query.isNotEmpty()) {
                        IconButton(
                            onClick = { onQueryChange("") },
                            modifier = Modifier.tvFocusHighlight(RoundedCornerShape(10.dp)),
                        ) {
                            Icon(Icons.Filled.Clear, contentDescription = "Очистить")
                        }
                    }
                    Button(
                        onClick = { onSubmitSearch(null) },
                        contentPadding = if (isCompactPhone) {
                            PaddingValues(horizontal = 12.dp, vertical = 13.dp)
                        } else {
                            PaddingValues(horizontal = 16.dp, vertical = 12.dp)
                        },
                        modifier = Modifier.tvFocusHighlight(RoundedCornerShape(12.dp)),
                    ) {
                        Icon(Icons.Filled.Search, contentDescription = "Найти", modifier = Modifier.size(18.dp))
                        if (!isCompactPhone) {
                            Spacer(Modifier.width(6.dp))
                            Text("Найти", maxLines = 1, softWrap = false)
                        }
                    }
                }
            }

            // Channel Filter Chips
            item(key = "search_channel_chips") {
                LazyRow(
                    modifier = Modifier.fillMaxWidth().tvNoSelfFocus(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val channelFilters = listOf(
                        null to "Вся платформа",
                        SmotrimPlatformRepository.KULTURA_CHANNEL_ID to "Россия К",
                        SmotrimPlatformRepository.ROSSIYA_1_CHANNEL_ID to "Россия 1",
                        SmotrimPlatformRepository.ROSSIYA_24_CHANNEL_ID to "Россия 24",
                    )
                    items(channelFilters, key = { "ch_${it.first ?: 0}" }) { (cid, label) ->
                        FilterChip(
                            selected = state.channelIdFilter == cid,
                            onClick = { onSelectChannelFilter(cid) },
                            label = { Text(label, fontSize = 12.sp) },
                            modifier = Modifier.tvFocusHighlight(RoundedCornerShape(10.dp)),
                        )
                    }
                    if (hideRegionalContent) {
                        item(key = "regional_hidden_badge") {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color(0xFF15263B),
                                border = BorderStroke(1.dp, SmotrimCardBorder),
                                modifier = Modifier.padding(vertical = 4.dp),
                            ) {
                                Text(
                                    text = "Без регионов ГТРК",
                                    color = Color(0xFF8FB8E8),
                                    fontSize = 11.sp,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                )
                            }
                        }
                    }
                }
            }

            // Section Filter Chips
            if (filtered != null) {
                item(key = "search_section_chips") {
                    LazyRow(
                        modifier = Modifier.fillMaxWidth().tvNoSelfFocus(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        val sectionsWithCounts = listOf(
                            SmotrimSearchSectionFilter.ALL to filtered.totalCount,
                            SmotrimSearchSectionFilter.MOVIES_SERIES to filtered.moviesAndSeries.size,
                            SmotrimSearchSectionFilter.PROGRAMS to filtered.programs.size,
                            SmotrimSearchSectionFilter.EPISODES to filtered.episodes.size,
                            SmotrimSearchSectionFilter.PLOTS to filtered.plots.size,
                            SmotrimSearchSectionFilter.AUDIO to filtered.audioBrands.size,
                            SmotrimSearchSectionFilter.PERSONS to filtered.persons.size,
                            SmotrimSearchSectionFilter.CHANNELS to filtered.channels.size,
                        ).filter { it.first == SmotrimSearchSectionFilter.ALL || it.second > 0 }

                        items(sectionsWithCounts, key = { it.first.name }) { (sFilter, count) ->
                            FilterChip(
                                selected = state.sectionFilter == sFilter,
                                onClick = { onSelectSection(sFilter) },
                                label = { Text("${sFilter.titleRu} ($count)", fontSize = 12.sp) },
                                modifier = Modifier.tvFocusHighlight(RoundedCornerShape(10.dp)),
                            )
                        }
                    }
                }
            }

            // Body items inside unified LazyColumn
            when {
                state.isLoading -> {
                    item(key = "search_loading") {
                        Box(modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = SmotrimCyan)
                        }
                    }
                }
                state.errorMessage.isNotBlank() -> {
                    item(key = "search_error") {
                        Box(modifier = Modifier.fillMaxWidth().padding(vertical = 36.dp), contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(state.errorMessage, color = Color(0xFFFF8A80))
                                Button(onClick = { onSubmitSearch(null) }) { Text("Повторить") }
                            }
                        }
                    }
                }
                filtered == null -> {
                    if (recentQueries.isNotEmpty()) {
                        item(key = "recent_header") {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text("Недавние запросы", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                    TextButton(onClick = onClearRecentQueries) {
                                        Text("Очистить", fontSize = 12.sp)
                                    }
                                }
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    recentQueries.forEach { rq ->
                                        AssistChip(
                                            onClick = { onSubmitSearch(rq) },
                                            leadingIcon = { Icon(Icons.Filled.History, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                            label = { Text(rq) },
                                            modifier = Modifier.tvFocusHighlight(RoundedCornerShape(10.dp)),
                                        )
                                    }
                                }
                            }
                        }
                    }
                    item(key = "popular_queries") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Быстрый поиск по «Смотрим»", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                QUICK_DISCOVERY_QUERIES.forEach { q ->
                                    AssistChip(
                                        onClick = { onSubmitSearch(q) },
                                        label = { Text(q) },
                                        modifier = Modifier.tvFocusHighlight(RoundedCornerShape(10.dp)),
                                    )
                                }
                            }
                        }
                    }
                }
                filtered.totalCount == 0 -> {
                    item(key = "search_empty") {
                        Box(modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp), contentAlignment = Alignment.Center) {
                            Text(
                                text = "По запросу «${state.query}» ничего не найдено",
                                color = Color(0xFF9EB1CE),
                            )
                        }
                    }
                }
                else -> {
                    if (filtered.suggestedTags.isNotEmpty() && sec == SmotrimSearchSectionFilter.ALL) {
                        item(key = "suggested_tags") {
                            LazyRow(
                                modifier = Modifier.fillMaxWidth().tvNoSelfFocus(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                items(filtered.suggestedTags, key = { it.title }) { tag ->
                                    AssistChip(
                                        onClick = { onSubmitSearch(tag.title) },
                                        label = { Text(tag.title, fontSize = 12.sp) },
                                        modifier = Modifier.tvFocusHighlight(RoundedCornerShape(10.dp)),
                                    )
                                }
                            }
                        }
                    }

                    // 1. Channels
                    if ((sec == SmotrimSearchSectionFilter.ALL || sec == SmotrimSearchSectionFilter.CHANNELS) &&
                        filtered.channels.isNotEmpty()
                    ) {
                        item(key = "sec_channels") {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                SectionHeader("ТВ и радиоканалы", filtered.channels.size)
                                LazyRow(
                                    modifier = Modifier.fillMaxWidth().tvNoSelfFocus(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    items(filtered.channels, key = { "ch_${it.channelId}" }) { ch ->
                                        Surface(
                                            modifier = Modifier
                                                .tvFocusHighlight(RoundedCornerShape(12.dp))
                                                .clickable { onOpenChannel(ch) },
                                            shape = RoundedCornerShape(12.dp),
                                            color = SmotrimSurfaceDark,
                                            border = BorderStroke(1.dp, SmotrimCardBorder),
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            ) {
                                                Icon(
                                                    imageVector = if (ch.isRadio) Icons.Filled.Radio else Icons.Filled.LiveTv,
                                                    contentDescription = null,
                                                    tint = if (ch.isRadio) SmotrimGold else SmotrimCyan,
                                                )
                                                Text(ch.title, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 2. Persons
                    if ((sec == SmotrimSearchSectionFilter.ALL || sec == SmotrimSearchSectionFilter.PERSONS) &&
                        filtered.persons.isNotEmpty()
                    ) {
                        item(key = "sec_persons") {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                SectionHeader("Персоны", filtered.persons.size)
                                LazyRow(
                                    modifier = Modifier.fillMaxWidth().tvNoSelfFocus(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    items(filtered.persons, key = { "per_${it.personId}" }) { per ->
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

                    // 3. Movies & Series
                    if ((sec == SmotrimSearchSectionFilter.ALL || sec == SmotrimSearchSectionFilter.MOVIES_SERIES) &&
                        filtered.moviesAndSeries.isNotEmpty()
                    ) {
                        item(key = "sec_movies") {
                            BrandHorizontalOrGridSection(
                                title = "Фильмы, сериалы и спектакли",
                                brands = filtered.moviesAndSeries,
                                expandedGrid = sec == SmotrimSearchSectionFilter.MOVIES_SERIES,
                                isCompactPhone = isCompactPhone,
                                isCompactTvViewport = isCompactTvViewport,
                                favoriteKeys = favoriteKeys,
                                imageLoader = imageLoader,
                                onOpenBrand = onOpenBrand,
                                onToggleFavorite = onToggleFavoriteBrand,
                            )
                        }
                    }

                    // 4. TV Programs & Cycles
                    if ((sec == SmotrimSearchSectionFilter.ALL || sec == SmotrimSearchSectionFilter.PROGRAMS) &&
                        filtered.programs.isNotEmpty()
                    ) {
                        item(key = "sec_programs") {
                            BrandHorizontalOrGridSection(
                                title = "Передачи и документальные циклы",
                                brands = filtered.programs,
                                expandedGrid = sec == SmotrimSearchSectionFilter.PROGRAMS,
                                isCompactPhone = isCompactPhone,
                                isCompactTvViewport = isCompactTvViewport,
                                favoriteKeys = favoriteKeys,
                                imageLoader = imageLoader,
                                onOpenBrand = onOpenBrand,
                                onToggleFavorite = onToggleFavoriteBrand,
                            )
                        }
                    }

                    // 5. Audio / Podcasts / Audiobooks
                    if ((sec == SmotrimSearchSectionFilter.ALL || sec == SmotrimSearchSectionFilter.AUDIO) &&
                        filtered.audioBrands.isNotEmpty()
                    ) {
                        item(key = "sec_audio") {
                            BrandHorizontalOrGridSection(
                                title = "Аудиокниги, радиоспектакли и подкасты",
                                brands = filtered.audioBrands,
                                expandedGrid = sec == SmotrimSearchSectionFilter.AUDIO,
                                isCompactPhone = isCompactPhone,
                                isCompactTvViewport = isCompactTvViewport,
                                favoriteKeys = favoriteKeys,
                                imageLoader = imageLoader,
                                onOpenBrand = onOpenBrand,
                                onToggleFavorite = onToggleFavoriteBrand,
                            )
                        }
                    }

                    // 6. Episodes
                    if ((sec == SmotrimSearchSectionFilter.ALL || sec == SmotrimSearchSectionFilter.EPISODES) &&
                        filtered.episodes.isNotEmpty()
                    ) {
                        item(key = "sec_episodes_hdr") {
                            SectionHeader("Выпуски и серии", filtered.episodes.size)
                        }
                        items(filtered.episodes, key = { "ep_${it.episodeId}" }) { ep ->
                            val wId = ep.watchWorkId
                            SmotrimEpisodeRowCard(
                                episode = ep,
                                imageLoader = imageLoader,
                                watchProgress = wId?.let(watchHistoryById::get),
                                downloadRecord = wId?.let(downloadsByWorkId::get),
                                isInWatchlist = wId != null && wId in watchlistIds,
                                onPlay = { onPlayEpisode(ep) },
                                onDownload = { onDownloadEpisode(ep) },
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
                                compactMobile = isCompactPhone,
                            )
                        }
                    }

                    // 7. News Plots
                    if ((sec == SmotrimSearchSectionFilter.ALL || sec == SmotrimSearchSectionFilter.PLOTS) &&
                        filtered.plots.isNotEmpty()
                    ) {
                        item(key = "sec_plots_hdr") {
                            SectionHeader("Новостные сюжеты ВГТРК", filtered.plots.size)
                        }
                        items(filtered.plots, key = { "plot_${it.plotId}" }) { plot ->
                            val wId = plot.vodPublicId?.let(::buildSmotrimVideoWorkId)
                            SmotrimPlotRowCard(
                                plot = plot,
                                imageLoader = imageLoader,
                                downloadRecord = wId?.let(downloadsByWorkId::get),
                                onPlay = { onPlayPlot(plot) },
                                onDownload = { onDownloadPlot(plot) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String, count: Int) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(title, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        Text("($count)", color = SmotrimCyan, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
    }
}

@Composable
private fun BrandHorizontalOrGridSection(
    title: String,
    brands: List<SmotrimBrandCard>,
    expandedGrid: Boolean,
    isCompactPhone: Boolean,
    isCompactTvViewport: Boolean,
    favoriteKeys: Set<String>,
    imageLoader: ImageLoader,
    onOpenBrand: (SmotrimBrandCard) -> Unit,
    onToggleFavorite: (SmotrimBrandCard) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionHeader(title, brands.size)
        if (!expandedGrid) {
            val cardWidth = when {
                isCompactPhone -> 205.dp
                isCompactTvViewport -> 214.dp
                else -> 240.dp
            }
            LazyRow(
                modifier = Modifier.fillMaxWidth().tvNoSelfFocus(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(brands, key = { "b_${it.brandId}" }) { brand ->
                    SmotrimBrandCardView(
                        brand = brand,
                        imageLoader = imageLoader,
                        isFavorite = "brand:${brand.brandId}" in favoriteKeys,
                        onClick = { onOpenBrand(brand) },
                        onLongClick = { onToggleFavorite(brand) },
                        modifier = Modifier.width(cardWidth),
                    )
                }
            }
        } else {
            val cols = if (isCompactPhone) 2 else 4
            val rows = brands.chunked(cols)
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                rows.forEach { rowBrands ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        rowBrands.forEach { brand ->
                            SmotrimBrandCardView(
                                brand = brand,
                                imageLoader = imageLoader,
                                isFavorite = "brand:${brand.brandId}" in favoriteKeys,
                                onClick = { onOpenBrand(brand) },
                                onLongClick = { onToggleFavorite(brand) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        repeat(cols - rowBrands.size) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}
