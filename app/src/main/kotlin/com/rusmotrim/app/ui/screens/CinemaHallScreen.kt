package com.rusmotrim.app.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed as listItemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.AlertDialog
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.ImageLoader
import com.rusmotrim.app.data.model.CinemaCuratedShelf
import com.rusmotrim.app.data.model.CinemaEpisodesFormatFilter
import com.rusmotrim.app.data.model.CinemaEraPreset
import com.rusmotrim.app.data.model.CinemaFacetGroup
import com.rusmotrim.app.data.model.CinemaFacetOption
import com.rusmotrim.app.data.model.CinemaFormatTab
import com.rusmotrim.app.data.model.CinemaRatingFilter
import com.rusmotrim.app.data.model.CinemaSortMode
import com.rusmotrim.app.data.model.CinemaViewMode
import com.rusmotrim.app.data.model.SmotrimBrandCard
import com.rusmotrim.app.ui.CinemaUiState
import com.rusmotrim.app.ui.components.SmotrimAsyncImage
import com.rusmotrim.app.ui.components.SmotrimBrandCardView
import com.rusmotrim.app.ui.theme.LocalIsTvInterface
import com.rusmotrim.app.ui.theme.SmotrimArchiveGreen
import com.rusmotrim.app.ui.theme.SmotrimCardBorder
import com.rusmotrim.app.ui.theme.SmotrimCyan
import com.rusmotrim.app.ui.theme.SmotrimGold
import com.rusmotrim.app.ui.theme.SmotrimImdbYellow
import com.rusmotrim.app.ui.theme.SmotrimKpOrange
import com.rusmotrim.app.ui.theme.SmotrimSurfaceDark
import com.rusmotrim.app.ui.theme.SmotrimSurfaceVariant
import com.rusmotrim.app.ui.theme.TvSafeSearchField
import com.rusmotrim.app.ui.theme.tvFocusHighlight
import com.rusmotrim.app.ui.theme.tvNoSelfFocus
import com.rusmotrim.app.ui.theme.tvRowContainerHighlight

private val STUDIO_QUICK_TAGS = listOf(
    "Мосфильм" to "Мосфильм",
    "Горького" to "Киностудия им. Горького",
    "Ленфильм" to "Ленфильм",
    "Союзмультфильм" to "Союзмультфильм",
    "Одесская" to "Одесская к/ст",
    "Беларусьфильм" to "Беларусьфильм",
)

@Composable
fun CinemaHallScreen(
    state: CinemaUiState,
    favoriteKeys: Set<String>,
    imageLoader: ImageLoader,
    inlineSearchFocusTrigger: Int = 0,
    onSelectTab: (CinemaFormatTab) -> Unit,
    onOpenCuratedShelf: (CinemaCuratedShelf) -> Unit,
    onSelectFacetOption: (String, CinemaFacetOption) -> Unit,
    onSelectEraPreset: (CinemaEraPreset) -> Unit,
    onSelectRatingFilter: (CinemaRatingFilter) -> Unit,
    onSelectEpisodesFormatFilter: (CinemaEpisodesFormatFilter) -> Unit,
    onSelectStudioFilter: (String) -> Unit,
    onSetFreeOnly: (Boolean) -> Unit,
    onInlineQueryChange: (String) -> Unit,
    onSearchAcrossPlatform: (String) -> Unit,
    onSelectSortMode: (CinemaSortMode) -> Unit,
    onCycleSortMode: () -> Unit,
    onSelectViewMode: (CinemaViewMode) -> Unit,
    onCycleViewMode: () -> Unit,
    onToggleFiltersPanel: () -> Unit,
    onResetFilters: () -> Unit,
    onRefreshCollections: () -> Unit,
    onLoadMore: () -> Unit,
    onOpenBrand: (SmotrimBrandCard) -> Unit,
    onToggleFavoriteBrand: (SmotrimBrandCard) -> Unit,
) {
    val isTv = LocalIsTvInterface.current
    val displayedBrands = remember(
        state.rawBrands,
        state.freeOnly,
        state.eraPreset,
        state.ratingFilter,
        state.episodesFormatFilter,
        state.studioQueryFilter,
        state.spectacleGenreFilter,
        state.spectacleCountryFilter,
        state.inlineQuery,
        state.sortMode,
    ) {
        state.displayedBrands()
    }

    var activeFacetDialogGroup by remember { mutableStateOf<CinemaFacetGroup?>(null) }
    var showSortPickerDialog by remember { mutableStateOf(false) }
    var showSearchBar by remember(state.selectedTab) { mutableStateOf(state.inlineQuery.isNotBlank()) }
    val searchFocusRequester = remember { FocusRequester() }

    LaunchedEffect(inlineSearchFocusTrigger) {
        if (inlineSearchFocusTrigger > 0) {
            showSearchBar = true
            runCatching { searchFocusRequester.requestFocus() }
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isCompactPhone = maxWidth < 600.dp
        val isShortTvViewport = isTv || (maxWidth >= 720.dp && maxHeight < 660.dp)
        val pad = if (isCompactPhone) 12.dp else 16.dp
        val gridCols = when {
            maxWidth < 600.dp -> 2
            maxWidth < 900.dp -> 3
            maxWidth < 1260.dp -> 4
            else -> 5
        }
        val shelfCardWidth = when {
            isCompactPhone -> 210.dp
            isShortTvViewport -> 214.dp
            else -> 248.dp
        }

        Column(modifier = Modifier.fillMaxSize()) {
            Box(modifier = Modifier.weight(1f)) {
                when {
                    // 1. Curated Shelves Mode («Подборки»)
                    state.selectedTab == CinemaFormatTab.COLLECTIONS -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize().tvNoSelfFocus(),
                            contentPadding = PaddingValues(
                                start = pad,
                                end = pad,
                                top = if (isShortTvViewport) 6.dp else 10.dp,
                                bottom = 16.dp,
                            ),
                            verticalArrangement = Arrangement.spacedBy(if (isShortTvViewport) 12.dp else 16.dp),
                        ) {
                            item(key = "cinema_header_collections") {
                                CinemaTopNavigationHeader(
                                    state = state,
                                    displayedCount = 0,
                                    showSearchBar = showSearchBar,
                                    searchFocusRequester = searchFocusRequester,
                                    isCompactPhone = isCompactPhone,
                                    onSelectTab = onSelectTab,
                                    onSelectEraPreset = onSelectEraPreset,
                                    onToggleFiltersPanel = onToggleFiltersPanel,
                                    onOpenSortDialog = { showSortPickerDialog = true },
                                    onCycleViewMode = onCycleViewMode,
                                    onToggleSearchBar = { showSearchBar = !showSearchBar },
                                    onInlineQueryChange = onInlineQueryChange,
                                    onSearchAcrossPlatform = onSearchAcrossPlatform,
                                    onResetFilters = onResetFilters,
                                    onRefreshCollections = onRefreshCollections,
                                )
                            }

                            if (state.isLoading && state.curatedShelves.isEmpty()) {
                                item(key = "cinema_collections_loading") {
                                    Box(
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        CircularProgressIndicator(color = SmotrimCyan)
                                    }
                                }
                            } else if (state.errorMessage.isNotBlank() && state.curatedShelves.isEmpty()) {
                                item(key = "cinema_collections_error") {
                                    Column(
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 36.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Text(state.errorMessage, color = Color(0xFFFF8A80))
                                        Button(onClick = onRefreshCollections) { Text("Повторить загрузку") }
                                    }
                                }
                            } else {
                                items(state.curatedShelves, key = { it.id }) { shelf ->
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(shelf.title, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                                if (shelf.subtitle.isNotBlank()) {
                                                    Text(shelf.subtitle, color = Color(0xFF8EA0BC), fontSize = 11.5.sp)
                                                }
                                            }
                                            TextButton(
                                                onClick = { onOpenCuratedShelf(shelf) },
                                                modifier = Modifier.tvFocusHighlight(RoundedCornerShape(10.dp)),
                                            ) {
                                                Text("Все и фильтры ›", color = SmotrimCyan)
                                            }
                                        }
                                        LazyRow(
                                            modifier = Modifier.fillMaxWidth().tvNoSelfFocus(),
                                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        ) {
                                            items(shelf.brands, key = { "${shelf.id}_${it.brandId}" }) { brand ->
                                                SmotrimBrandCardView(
                                                    brand = brand,
                                                    imageLoader = imageLoader,
                                                    isFavorite = "brand:${brand.brandId}" in favoriteKeys,
                                                    onClick = { onOpenBrand(brand) },
                                                    onLongClick = { onToggleFavoriteBrand(brand) },
                                                    modifier = Modifier.width(shelfCardWidth),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 2. Detailed List Mode (`DETAILED_LIST`)
                    state.viewMode == CinemaViewMode.DETAILED_LIST -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize().tvNoSelfFocus(),
                            contentPadding = PaddingValues(
                                start = pad,
                                end = pad,
                                top = if (isShortTvViewport) 6.dp else 10.dp,
                                bottom = 16.dp,
                            ),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            item(key = "cinema_header_list") {
                                CinemaTopNavigationHeader(
                                    state = state,
                                    displayedCount = displayedBrands.size,
                                    showSearchBar = showSearchBar,
                                    searchFocusRequester = searchFocusRequester,
                                    isCompactPhone = isCompactPhone,
                                    onSelectTab = onSelectTab,
                                    onSelectEraPreset = onSelectEraPreset,
                                    onToggleFiltersPanel = onToggleFiltersPanel,
                                    onOpenSortDialog = { showSortPickerDialog = true },
                                    onCycleViewMode = onCycleViewMode,
                                    onToggleSearchBar = { showSearchBar = !showSearchBar },
                                    onInlineQueryChange = onInlineQueryChange,
                                    onSearchAcrossPlatform = onSearchAcrossPlatform,
                                    onResetFilters = onResetFilters,
                                    onRefreshCollections = onRefreshCollections,
                                )
                            }

                            if (state.isFiltersExpanded) {
                                item(key = "cinema_filters_panel_list") {
                                    CinemaMultiFacetFilterPanel(
                                        state = state,
                                        onSelectEraPreset = onSelectEraPreset,
                                        onSelectRatingFilter = onSelectRatingFilter,
                                        onSelectEpisodesFormatFilter = onSelectEpisodesFormatFilter,
                                        onSelectStudioFilter = onSelectStudioFilter,
                                        onSetFreeOnly = onSetFreeOnly,
                                        onSelectFacetOption = onSelectFacetOption,
                                        onOpenFacetPickerDialog = { activeFacetDialogGroup = it },
                                        onResetFilters = onResetFilters,
                                    )
                                }
                            }

                            when {
                                state.isLoading && displayedBrands.isEmpty() -> {
                                    item(key = "cinema_list_loading") {
                                        Box(modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp), contentAlignment = Alignment.Center) {
                                            CircularProgressIndicator(color = SmotrimCyan)
                                        }
                                    }
                                }
                                state.errorMessage.isNotBlank() && displayedBrands.isEmpty() -> {
                                    item(key = "cinema_list_error") {
                                        CinemaErrorRetryBlock(state.errorMessage) { onSelectTab(state.selectedTab) }
                                    }
                                }
                                displayedBrands.isEmpty() -> {
                                    item(key = "cinema_list_empty") {
                                        CinemaEmptyFilterBlock(
                                            hasMoreServerPages = state.hasMorePages,
                                            isLoadingMore = state.isLoadingMore,
                                            inlineQuery = state.inlineQuery,
                                            onLoadMore = onLoadMore,
                                            onSearchPlatform = { onSearchAcrossPlatform(state.inlineQuery) },
                                            onResetFilters = onResetFilters,
                                        )
                                    }
                                }
                                else -> {
                                    listItemsIndexed(displayedBrands, key = { _, b -> b.brandId }) { idx, brand ->
                                        if (idx >= displayedBrands.size - 6 && state.hasMorePages && !state.isLoadingMore) {
                                            LaunchedEffect(state.rawBrands.size) { onLoadMore() }
                                        }
                                        CinemaDetailedBrandRowCard(
                                            brand = brand,
                                            imageLoader = imageLoader,
                                            isFavorite = "brand:${brand.brandId}" in favoriteKeys,
                                            compactMobile = isCompactPhone,
                                            onOpenBrand = { onOpenBrand(brand) },
                                            onToggleFavorite = { onToggleFavoriteBrand(brand) },
                                        )
                                    }
                                    if (state.isLoadingMore) {
                                        item(key = "cinema_list_more") {
                                            Box(modifier = Modifier.fillMaxWidth().padding(14.dp), contentAlignment = Alignment.Center) {
                                                CircularProgressIndicator(modifier = Modifier.size(26.dp), color = SmotrimCyan)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 3. Poster Grid Mode (`POSTER_GRID` — 4-5 columns on TV / Desktop, 2 on Phone)
                    else -> {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(gridCols),
                            modifier = Modifier.fillMaxSize().tvNoSelfFocus(),
                            contentPadding = PaddingValues(
                                start = pad,
                                end = pad,
                                top = if (isShortTvViewport) 6.dp else 10.dp,
                                bottom = 16.dp,
                            ),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            item(key = "cinema_header_grid", span = { GridItemSpan(maxLineSpan) }) {
                                CinemaTopNavigationHeader(
                                    state = state,
                                    displayedCount = displayedBrands.size,
                                    showSearchBar = showSearchBar,
                                    searchFocusRequester = searchFocusRequester,
                                    isCompactPhone = isCompactPhone,
                                    onSelectTab = onSelectTab,
                                    onSelectEraPreset = onSelectEraPreset,
                                    onToggleFiltersPanel = onToggleFiltersPanel,
                                    onOpenSortDialog = { showSortPickerDialog = true },
                                    onCycleViewMode = onCycleViewMode,
                                    onToggleSearchBar = { showSearchBar = !showSearchBar },
                                    onInlineQueryChange = onInlineQueryChange,
                                    onSearchAcrossPlatform = onSearchAcrossPlatform,
                                    onResetFilters = onResetFilters,
                                    onRefreshCollections = onRefreshCollections,
                                )
                            }

                            if (state.isFiltersExpanded) {
                                item(key = "cinema_filters_panel_grid", span = { GridItemSpan(maxLineSpan) }) {
                                    CinemaMultiFacetFilterPanel(
                                        state = state,
                                        onSelectEraPreset = onSelectEraPreset,
                                        onSelectRatingFilter = onSelectRatingFilter,
                                        onSelectEpisodesFormatFilter = onSelectEpisodesFormatFilter,
                                        onSelectStudioFilter = onSelectStudioFilter,
                                        onSetFreeOnly = onSetFreeOnly,
                                        onSelectFacetOption = onSelectFacetOption,
                                        onOpenFacetPickerDialog = { activeFacetDialogGroup = it },
                                        onResetFilters = onResetFilters,
                                    )
                                }
                            }

                            when {
                                state.isLoading && displayedBrands.isEmpty() -> {
                                    item(key = "cinema_grid_loading", span = { GridItemSpan(maxLineSpan) }) {
                                        Box(modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp), contentAlignment = Alignment.Center) {
                                            CircularProgressIndicator(color = SmotrimCyan)
                                        }
                                    }
                                }
                                state.errorMessage.isNotBlank() && displayedBrands.isEmpty() -> {
                                    item(key = "cinema_grid_error", span = { GridItemSpan(maxLineSpan) }) {
                                        CinemaErrorRetryBlock(state.errorMessage) { onSelectTab(state.selectedTab) }
                                    }
                                }
                                displayedBrands.isEmpty() -> {
                                    item(key = "cinema_grid_empty", span = { GridItemSpan(maxLineSpan) }) {
                                        CinemaEmptyFilterBlock(
                                            hasMoreServerPages = state.hasMorePages,
                                            isLoadingMore = state.isLoadingMore,
                                            inlineQuery = state.inlineQuery,
                                            onLoadMore = onLoadMore,
                                            onSearchPlatform = { onSearchAcrossPlatform(state.inlineQuery) },
                                            onResetFilters = onResetFilters,
                                        )
                                    }
                                }
                                else -> {
                                    itemsIndexed(displayedBrands, key = { _, b -> b.brandId }) { idx, brand ->
                                        if (idx >= displayedBrands.size - 8 && state.hasMorePages && !state.isLoadingMore) {
                                            LaunchedEffect(state.rawBrands.size) { onLoadMore() }
                                        }
                                        SmotrimBrandCardView(
                                            brand = brand,
                                            imageLoader = imageLoader,
                                            isFavorite = "brand:${brand.brandId}" in favoriteKeys,
                                            onClick = { onOpenBrand(brand) },
                                            onLongClick = { onToggleFavoriteBrand(brand) },
                                        )
                                    }
                                    if (state.isLoadingMore) {
                                        item(key = "cinema_grid_more", span = { GridItemSpan(maxLineSpan) }) {
                                            Box(modifier = Modifier.fillMaxWidth().padding(14.dp), contentAlignment = Alignment.Center) {
                                                CircularProgressIndicator(modifier = Modifier.size(26.dp), color = SmotrimCyan)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Bottom Dune HD / TV Remote Colored Buttons Legend Bar (interactive on mouse/touch + driven by physical A/B/C/D keys)
            if (!isCompactPhone) {
                CinemaColorRemoteFooterBar(
                    state = state,
                    onRedAction = onCycleViewMode,
                    onGreenAction = onToggleFiltersPanel,
                    onYellowAction = onCycleSortMode,
                    onBlueAction = {
                        showSearchBar = true
                        runCatching { searchFocusRequester.requestFocus() }
                    },
                )
            }
        }
    }

    // Full Facet Picker Dialog (for 34 genres / 159 sub-genres / 60 countries / 115 exact years)
    activeFacetDialogGroup?.let { group ->
        CinemaFacetOptionPickerDialog(
            group = group,
            onSelect = { opt ->
                activeFacetDialogGroup = null
                onSelectFacetOption(group.key, opt)
            },
            onDismiss = { activeFacetDialogGroup = null },
        )
    }

    // Sort Mode Picker Dialog
    if (showSortPickerDialog) {
        AlertDialog(
            onDismissRequest = { showSortPickerDialog = false },
            title = { Text("Сортировка в Кинозале", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    CinemaSortMode.entries.forEach { mode ->
                        val selected = state.sortMode == mode
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .tvFocusHighlight(RoundedCornerShape(10.dp))
                                .clickable {
                                    showSortPickerDialog = false
                                    onSelectSortMode(mode)
                                },
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) Color(0xFF0E3C5C) else SmotrimSurfaceVariant,
                            border = BorderStroke(1.dp, if (selected) SmotrimCyan else SmotrimCardBorder),
                        ) {
                            Text(
                                text = mode.labelRu,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) Color.White else Color(0xFFD5E1F2),
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { showSortPickerDialog = false },
                    modifier = Modifier.tvFocusHighlight(RoundedCornerShape(12.dp)),
                ) {
                    Text("Закрыть")
                }
            },
        )
    }
}

@Composable
private fun CinemaTopNavigationHeader(
    state: CinemaUiState,
    displayedCount: Int,
    showSearchBar: Boolean,
    searchFocusRequester: FocusRequester,
    isCompactPhone: Boolean,
    onSelectTab: (CinemaFormatTab) -> Unit,
    onSelectEraPreset: (CinemaEraPreset) -> Unit,
    onToggleFiltersPanel: () -> Unit,
    onOpenSortDialog: () -> Unit,
    onCycleViewMode: () -> Unit,
    onToggleSearchBar: () -> Unit,
    onInlineQueryChange: (String) -> Unit,
    onSearchAcrossPlatform: (String) -> Unit,
    onResetFilters: () -> Unit,
    onRefreshCollections: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Row 1: Format Tabs (Подборки • Фильмы • Сериалы • Спектакли • Документальное • Мультфильмы) + Action Controls
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LazyRow(
                modifier = Modifier.weight(1f).tvNoSelfFocus(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(CinemaFormatTab.entries, key = { it.name }) { tab ->
                    FilterChip(
                        selected = state.selectedTab == tab,
                        onClick = { onSelectTab(tab) },
                        label = {
                            Text(
                                text = tab.titleRu,
                                fontWeight = if (state.selectedTab == tab) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 13.sp,
                            )
                        },
                        modifier = Modifier.tvFocusHighlight(RoundedCornerShape(10.dp)),
                    )
                }
            }

            if (state.selectedTab == CinemaFormatTab.COLLECTIONS) {
                IconButton(
                    onClick = onRefreshCollections,
                    modifier = Modifier.size(36.dp).tvFocusHighlight(CircleShape),
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = "Обновить подборки")
                }
            }
        }

        // Row 2: Quick Era Strip + Filter / Sort / View / Search Action Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LazyRow(
                modifier = Modifier.weight(1f).tvNoSelfFocus(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                items(CinemaEraPreset.entries, key = { it.name }) { era ->
                    FilterChip(
                        selected = state.eraPreset == era && state.selectedTab != CinemaFormatTab.COLLECTIONS,
                        onClick = { onSelectEraPreset(era) },
                        label = { Text(era.labelRu, fontSize = 12.sp) },
                        modifier = Modifier.tvFocusHighlight(RoundedCornerShape(10.dp)),
                    )
                }
            }

            // Filters button (Green B)
            val filtersCount = state.activeFiltersCount
            Surface(
                modifier = Modifier
                    .tvFocusHighlight(RoundedCornerShape(10.dp))
                    .clickable(onClick = onToggleFiltersPanel),
                shape = RoundedCornerShape(10.dp),
                color = if (state.isFiltersExpanded || filtersCount > 0) Color(0xFF153A26) else SmotrimSurfaceDark,
                border = BorderStroke(
                    1.dp,
                    if (state.isFiltersExpanded || filtersCount > 0) SmotrimArchiveGreen else SmotrimCardBorder,
                ),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(Icons.Filled.FilterList, contentDescription = null, tint = SmotrimArchiveGreen, modifier = Modifier.size(16.dp))
                    Text(
                        text = if (filtersCount > 0) "Фильтры ($filtersCount)" else "Фильтры",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }

            if (state.selectedTab != CinemaFormatTab.COLLECTIONS) {
                // Sort button (Yellow C)
                Surface(
                    modifier = Modifier
                        .tvFocusHighlight(RoundedCornerShape(10.dp))
                        .clickable(onClick = onOpenSortDialog),
                    shape = RoundedCornerShape(10.dp),
                    color = SmotrimSurfaceDark,
                    border = BorderStroke(1.dp, SmotrimCardBorder),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Sort, contentDescription = null, tint = SmotrimGold, modifier = Modifier.size(16.dp))
                        if (!isCompactPhone) {
                            Text(state.sortMode.shortRu, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                }

                // View toggle (Red A)
                IconButton(
                    onClick = onCycleViewMode,
                    modifier = Modifier.size(36.dp).tvFocusHighlight(RoundedCornerShape(10.dp)),
                ) {
                    Icon(
                        imageVector = if (state.viewMode == CinemaViewMode.POSTER_GRID) {
                            Icons.AutoMirrored.Filled.ViewList
                        } else {
                            Icons.Filled.GridView
                        },
                        contentDescription = "Переключить вид витрины",
                        tint = SmotrimCyan,
                    )
                }

                // Inline Search toggle (Blue D)
                IconButton(
                    onClick = onToggleSearchBar,
                    modifier = Modifier.size(36.dp).tvFocusHighlight(RoundedCornerShape(10.dp)),
                ) {
                    Icon(
                        Icons.Filled.Search,
                        contentDescription = "Поиск в Кинозале",
                        tint = if (showSearchBar || state.inlineQuery.isNotBlank()) SmotrimGold else SmotrimCyan,
                    )
                }
            }
        }

        // Optional Expandable Inline Search Bar
        if (showSearchBar && state.selectedTab != CinemaFormatTab.COLLECTIONS) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TvSafeSearchField(
                    value = state.inlineQuery,
                    onValueChange = onInlineQueryChange,
                    onSubmit = {
                        if (state.inlineQuery.trim().isNotEmpty()) {
                            onSearchAcrossPlatform(state.inlineQuery.trim())
                        }
                    },
                    placeholder = "Фильтр по загруженным или Enter для глобального поиска фильма / актёра…",
                    focusRequester = searchFocusRequester,
                    modifier = Modifier.weight(1f),
                )
                if (state.inlineQuery.isNotBlank()) {
                    OutlinedButton(
                        onClick = { onSearchAcrossPlatform(state.inlineQuery.trim()) },
                        modifier = Modifier.tvFocusHighlight(RoundedCornerShape(12.dp)),
                    ) {
                        Text("Найти везде", fontSize = 12.sp)
                    }
                    IconButton(
                        onClick = { onInlineQueryChange("") },
                        modifier = Modifier.tvFocusHighlight(CircleShape),
                    ) {
                        Icon(Icons.Filled.Clear, contentDescription = "Очистить")
                    }
                }
            }
        }

        // Active section summary bar (Title + active facet pills + count)
        if (state.selectedTab != CinemaFormatTab.COLLECTIONS) {
            val activeFacetSummary = buildList {
                state.facets.forEach { grp ->
                    if (grp.key != "subscription") {
                        val idx = grp.options.indexOfFirst { it.isSelected }
                        if (idx > 0) add(grp.options[idx].name)
                    }
                }
                if (state.spectacleGenreFilter.isNotBlank()) add(state.spectacleGenreFilter)
                if (state.spectacleCountryFilter.isNotBlank()) add(state.spectacleCountryFilter)
                if (state.eraPreset != CinemaEraPreset.ALL) add(state.eraPreset.labelRu)
                if (state.ratingFilter != CinemaRatingFilter.ANY) add(state.ratingFilter.labelRu)
                if (state.episodesFormatFilter != CinemaEpisodesFormatFilter.ALL) add(state.episodesFormatFilter.labelRu)
                if (state.studioQueryFilter.isNotBlank()) add(state.studioQueryFilter)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = buildString {
                        append(state.selectedTab.titleRu)
                        if (activeFacetSummary.isNotEmpty()) {
                            append(" • ")
                            append(activeFacetSummary.joinToString(" • "))
                        }
                    },
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (state.activeFiltersCount > 0) {
                        TextButton(
                            onClick = onResetFilters,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier.tvFocusHighlight(RoundedCornerShape(8.dp)),
                        ) {
                            Text("Сбросить", fontSize = 11.5.sp, color = Color(0xFFFFAB91))
                        }
                    }
                    val countText = when {
                        state.totalServerCount > displayedCount && state.activeFiltersCount == 0 ->
                            "В фонде: ${state.totalServerCount}"
                        displayedCount > 0 -> "Показано: $displayedCount"
                        else -> ""
                    }
                    if (countText.isNotBlank()) {
                        Text(countText, fontSize = 12.sp, color = Color(0xFF8EA0BC))
                    }
                }
            }
        }
    }
}

@Composable
private fun CinemaMultiFacetFilterPanel(
    state: CinemaUiState,
    onSelectEraPreset: (CinemaEraPreset) -> Unit,
    onSelectRatingFilter: (CinemaRatingFilter) -> Unit,
    onSelectEpisodesFormatFilter: (CinemaEpisodesFormatFilter) -> Unit,
    onSelectStudioFilter: (String) -> Unit,
    onSetFreeOnly: (Boolean) -> Unit,
    onSelectFacetOption: (String, CinemaFacetOption) -> Unit,
    onOpenFacetPickerDialog: (CinemaFacetGroup) -> Unit,
    onResetFilters: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = SmotrimSurfaceDark,
        border = BorderStroke(1.dp, SmotrimCardBorder),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // 1. Server Facet Selectors (Жанры • Поджанры • Страна • Точный год • Тип анимации)
            val facetGroups = state.facets.filter { it.key != "subscription" && it.options.size > 1 }
            if (facetGroups.isNotEmpty()) {
                val genresGroup = facetGroups.firstOrNull { it.key == "genres" }
                if (genresGroup != null) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Жанры:", fontSize = 12.sp, color = Color(0xFF9EB1CE), fontWeight = FontWeight.SemiBold)
                            if (genresGroup.options.size > 12) {
                                TextButton(
                                    onClick = { onOpenFacetPickerDialog(genresGroup) },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                    modifier = Modifier.tvFocusHighlight(RoundedCornerShape(8.dp)),
                                ) {
                                    Text("Все жанры (${genresGroup.options.size - 1}) ›", fontSize = 11.5.sp, color = SmotrimCyan)
                                }
                            }
                        }
                        LazyRow(
                            modifier = Modifier.fillMaxWidth().tvNoSelfFocus(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            items(genresGroup.options.take(18), key = { "g_${it.name}_${it.url}" }) { opt ->
                                val selected = if (state.selectedTab == CinemaFormatTab.SPECTACLES) {
                                    (opt.url == "all" && state.spectacleGenreFilter.isBlank()) ||
                                        opt.name.equals(state.spectacleGenreFilter, ignoreCase = true)
                                } else {
                                    opt.isSelected
                                }
                                FilterChip(
                                    selected = selected,
                                    onClick = { onSelectFacetOption("genres", opt) },
                                    label = { Text(opt.name, fontSize = 12.sp) },
                                    modifier = Modifier.tvFocusHighlight(RoundedCornerShape(10.dp)),
                                )
                            }
                        }
                    }
                }

                // Dialog triggers for Sub-genres, Country, Exact Year, Type
                val otherGroups = facetGroups.filter { it.key != "genres" }
                if (otherGroups.isNotEmpty()) {
                    LazyRow(
                        modifier = Modifier.fillMaxWidth().tvNoSelfFocus(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(otherGroups, key = { "fg_${it.key}" }) { grp ->
                            val selectedOpt = when {
                                state.selectedTab == CinemaFormatTab.SPECTACLES && grp.key == "country" ->
                                    grp.options.firstOrNull { it.name.equals(state.spectacleCountryFilter, true) }
                                else -> grp.options.drop(1).firstOrNull { it.isSelected }
                            }
                            val titleRu = when (grp.key) {
                                "sub-genres" -> "Поджанр"
                                "country" -> "Страна"
                                "year" -> "Точный год"
                                "type" -> "Формат"
                                else -> grp.placeholder.ifBlank { grp.key }
                            }
                            OutlinedButton(
                                onClick = { onOpenFacetPickerDialog(grp) },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                border = BorderStroke(1.dp, if (selectedOpt != null) SmotrimGold else SmotrimCardBorder),
                                modifier = Modifier.tvFocusHighlight(RoundedCornerShape(10.dp)),
                            ) {
                                Text(
                                    text = if (selectedOpt != null) "$titleRu: ${selectedOpt.name}" else "$titleRu: Все ▾",
                                    color = if (selectedOpt != null) SmotrimGold else Color(0xFFD5E1F2),
                                    fontSize = 12.sp,
                                )
                            }
                        }
                    }
                }
            }

            // 2. Rating KP + Availability (Free Only) + Episode Count Format
            LazyRow(
                modifier = Modifier.fillMaxWidth().tvNoSelfFocus(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                item(key = "free_only_chip") {
                    FilterChip(
                        selected = state.freeOnly,
                        onClick = { onSetFreeOnly(!state.freeOnly) },
                        label = { Text("Бесплатно (без подписки)", fontSize = 12.sp) },
                        modifier = Modifier.tvFocusHighlight(RoundedCornerShape(10.dp)),
                    )
                }
                items(CinemaRatingFilter.entries, key = { it.name }) { rf ->
                    FilterChip(
                        selected = state.ratingFilter == rf,
                        onClick = { onSelectRatingFilter(rf) },
                        label = { Text(rf.labelRu, fontSize = 12.sp) },
                        modifier = Modifier.tvFocusHighlight(RoundedCornerShape(10.dp)),
                    )
                }
                items(CinemaEpisodesFormatFilter.entries, key = { it.name }) { ef ->
                    FilterChip(
                        selected = state.episodesFormatFilter == ef,
                        onClick = { onSelectEpisodesFormatFilter(ef) },
                        label = { Text(ef.labelRu, fontSize = 12.sp) },
                        modifier = Modifier.tvFocusHighlight(RoundedCornerShape(10.dp)),
                    )
                }
            }

            // 3. Classic Soviet & Russian Film Studios Quick Tags + Reset Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LazyRow(
                    modifier = Modifier.weight(1f).tvNoSelfFocus(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    items(STUDIO_QUICK_TAGS, key = { it.first }) { (queryTag, label) ->
                        FilterChip(
                            selected = state.studioQueryFilter.equals(queryTag, ignoreCase = true),
                            onClick = { onSelectStudioFilter(queryTag) },
                            label = { Text(label, fontSize = 11.5.sp) },
                            modifier = Modifier.tvFocusHighlight(RoundedCornerShape(10.dp)),
                        )
                    }
                }
                if (state.activeFiltersCount > 0) {
                    TextButton(
                        onClick = onResetFilters,
                        modifier = Modifier.tvFocusHighlight(RoundedCornerShape(10.dp)),
                    ) {
                        Text("Сбросить всё", fontSize = 12.sp, color = Color(0xFFFFAB91))
                    }
                }
            }
        }
    }
}

/**
 * Detailed horizontal card for `CinemaViewMode.DETAILED_LIST`:
 * Strictly follows `tvRowContainerHighlight` (non-focusable outer container) with horizontal sibling focus targets
 * so D-Pad Left/Right moves freely between card info, `▶ Смотреть`, and `★ Избранное`.
 */
@Composable
private fun CinemaDetailedBrandRowCard(
    brand: SmotrimBrandCard,
    imageLoader: ImageLoader,
    isFavorite: Boolean,
    compactMobile: Boolean,
    onOpenBrand: () -> Unit,
    onToggleFavorite: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .tvRowContainerHighlight(RoundedCornerShape(12.dp)),
        shape = RoundedCornerShape(12.dp),
        color = SmotrimSurfaceDark,
        border = BorderStroke(1.dp, SmotrimCardBorder),
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .tvFocusHighlight(RoundedCornerShape(8.dp))
                    .clickable(onClick = onOpenBrand)
                    .padding(2.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Box(
                    modifier = Modifier
                        .width(if (compactMobile) 118.dp else 164.dp)
                        .aspectRatio(16f / 10f)
                        .clip(RoundedCornerShape(8.dp)),
                ) {
                    SmotrimAsyncImage(
                        url = brand.imageUrl ?: brand.posterUrl,
                        imageLoader = imageLoader,
                        contentDescription = brand.title,
                        fallbackTitle = brand.title,
                        modifier = Modifier.fillMaxSize(),
                    )
                    brand.ratingKp?.let { kp ->
                        Surface(
                            color = Color(0xDD1A1108),
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier.align(Alignment.TopStart).padding(5.dp),
                        ) {
                            Text(
                                text = String.format("КП %.1f", kp),
                                color = SmotrimKpOrange,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                            )
                        }
                    }
                    brand.ratingImdb?.takeIf { brand.ratingKp == null }?.let { imdb ->
                        Surface(
                            color = Color(0xDD1B1807),
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier.align(Alignment.TopStart).padding(5.dp),
                        ) {
                            Text(
                                text = String.format("IMDb %.1f", imdb),
                                color = SmotrimImdbYellow,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = brand.title,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val metaLine = buildList {
                        if (brand.yearLabel.isNotBlank()) add(brand.yearLabel)
                        if (brand.compactCountriesLabel.isNotBlank()) add(brand.compactCountriesLabel)
                        if (brand.genres.isNotEmpty()) add(brand.genres.take(3).joinToString(", "))
                        if (brand.primaryStudioLabel.isNotBlank()) add(brand.primaryStudioLabel)
                        if (brand.episodesCount > 1) add("${brand.episodesCount} сер.")
                        if (brand.ageRestriction.isNotBlank()) add(brand.ageRestriction)
                    }.joinToString(" • ")
                    if (metaLine.isNotBlank()) {
                        Text(
                            text = metaLine,
                            color = SmotrimCyan,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (brand.description.isNotBlank()) {
                        Text(
                            text = brand.description,
                            color = Color(0xFFC5D3E8),
                            fontSize = 12.5.sp,
                            lineHeight = 17.sp,
                            maxLines = if (compactMobile) 2 else 3,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            if (!compactMobile) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Button(
                        onClick = onOpenBrand,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        modifier = Modifier.tvFocusHighlight(RoundedCornerShape(20.dp)),
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Смотреть", fontSize = 12.5.sp)
                    }
                    IconButton(
                        onClick = onToggleFavorite,
                        modifier = Modifier.tvFocusHighlight(CircleShape),
                    ) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Filled.Star else Icons.Outlined.StarBorder,
                            contentDescription = "Избранное",
                            tint = if (isFavorite) SmotrimGold else Color(0xFFB3C0D6),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CinemaColorRemoteFooterBar(
    state: CinemaUiState,
    onRedAction: () -> Unit,
    onGreenAction: () -> Unit,
    onYellowAction: () -> Unit,
    onBlueAction: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF0E1524))
            .padding(horizontal = 16.dp, vertical = 5.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Filled.Movie, contentDescription = null, tint = SmotrimCyan, modifier = Modifier.size(15.dp))
        Text("Пульт:", color = Color(0xFF8EA0BC), fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)

        RemoteColorLegendChip(
            dotColor = Color(0xFFE53935),
            keyName = "A",
            label = if (state.selectedTab == CinemaFormatTab.COLLECTIONS) {
                "Витрина фильмов"
            } else {
                "Вид: ${state.viewMode.labelRu}"
            },
            onClick = onRedAction,
        )
        RemoteColorLegendChip(
            dotColor = Color(0xFF43A047),
            keyName = "B",
            label = if (state.activeFiltersCount > 0) "Фильтры (${state.activeFiltersCount})" else "Фильтры",
            onClick = onGreenAction,
        )
        RemoteColorLegendChip(
            dotColor = Color(0xFFFDD835),
            keyName = "C",
            label = "Сорт: ${state.sortMode.shortRu}",
            onClick = onYellowAction,
        )
        RemoteColorLegendChip(
            dotColor = Color(0xFF1E88E5),
            keyName = "D",
            label = "Поиск кино и актёров",
            onClick = onBlueAction,
        )
    }
}

@Composable
private fun RemoteColorLegendChip(
    dotColor: Color,
    keyName: String,
    label: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .tvFocusHighlight(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 7.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Box(
            modifier = Modifier
                .size(11.dp)
                .clip(CircleShape)
                .background(dotColor),
        )
        Text(
            text = "$keyName • $label",
            color = Color(0xFFD0DBF0),
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
        )
    }
}

@Composable
private fun CinemaFacetOptionPickerDialog(
    group: CinemaFacetGroup,
    onSelect: (CinemaFacetOption) -> Unit,
    onDismiss: () -> Unit,
) {
    var filterText by remember(group.key) { mutableStateOf("") }
    val filteredOptions = remember(group.options, filterText) {
        val q = filterText.trim().lowercase()
        if (q.isEmpty()) group.options else group.options.filter { it.name.lowercase().contains(q) }
    }
    val titleRu = when (group.key) {
        "genres" -> "Выбор жанра"
        "sub-genres" -> "Выбор поджанра"
        "country" -> "Выбор страны производства"
        "year" -> "Выбор года выпуска"
        "type" -> "Выбор формата"
        else -> group.placeholder.ifBlank { "Выбор фильтра" }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(titleRu, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().height(380.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (group.options.size > 12) {
                    TvSafeSearchField(
                        value = filterText,
                        onValueChange = { filterText = it },
                        onSubmit = {},
                        placeholder = "Быстрый поиск в списке (${group.options.size})…",
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                LazyColumn(
                    modifier = Modifier.fillMaxSize().tvNoSelfFocus(),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    items(filteredOptions, key = { "${it.name}_${it.url}" }) { opt ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .tvFocusHighlight(RoundedCornerShape(10.dp))
                                .clickable { onSelect(opt) },
                            shape = RoundedCornerShape(10.dp),
                            color = if (opt.isSelected) Color(0xFF0E3C5C) else SmotrimSurfaceVariant,
                            border = BorderStroke(1.dp, if (opt.isSelected) SmotrimCyan else SmotrimCardBorder),
                        ) {
                            Text(
                                text = opt.name,
                                fontWeight = if (opt.isSelected) FontWeight.Bold else FontWeight.Normal,
                                color = if (opt.isSelected) Color.White else Color(0xFFD5E1F2),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.tvFocusHighlight(RoundedCornerShape(12.dp)),
            ) {
                Text("Закрыть")
            }
        },
    )
}

@Composable
private fun CinemaErrorRetryBlock(
    message: String,
    onRetry: () -> Unit,
) {
    Box(
        modifier = Modifier.fillMaxWidth().padding(vertical = 36.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(message, color = Color(0xFFFF8A80))
            OutlinedButton(
                onClick = onRetry,
                modifier = Modifier.tvFocusHighlight(RoundedCornerShape(12.dp)),
            ) {
                Text("Повторить")
            }
        }
    }
}

@Composable
private fun CinemaEmptyFilterBlock(
    hasMoreServerPages: Boolean,
    isLoadingMore: Boolean,
    inlineQuery: String,
    onLoadMore: () -> Unit,
    onSearchPlatform: () -> Unit,
    onResetFilters: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 36.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = "По выбранному сочетанию фильтров на текущих страницах совпадений не найдено",
            color = Color(0xFFB3C0D6),
            fontSize = 13.5.sp,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (hasMoreServerPages) {
                Button(
                    onClick = onLoadMore,
                    enabled = !isLoadingMore,
                    modifier = Modifier.tvFocusHighlight(RoundedCornerShape(14.dp)),
                ) {
                    Text(if (isLoadingMore) "Догружаю страницы…" else "Догрузить ещё из фонда")
                }
            }
            if (inlineQuery.isNotBlank()) {
                Button(
                    onClick = onSearchPlatform,
                    modifier = Modifier.tvFocusHighlight(RoundedCornerShape(14.dp)),
                ) {
                    Text("Найти «$inlineQuery» по всей платформе")
                }
            }
            OutlinedButton(
                onClick = onResetFilters,
                modifier = Modifier.tvFocusHighlight(RoundedCornerShape(14.dp)),
            ) {
                Text("Сбросить фильтры")
            }
        }
    }
}
