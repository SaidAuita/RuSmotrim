package com.rusmotrim.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed as listItemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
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
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import com.rusmotrim.app.ui.theme.LocalIsDesktopApp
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
import kotlinx.coroutines.launch

private val STUDIO_QUICK_TAGS = listOf(
    "" to "Все киностудии",
    "Мосфильм" to "Мосфильм",
    "Горького" to "Киностудия им. М. Горького",
    "Ленфильм" to "Ленфильм",
    "Союзмультфильм" to "Союзмультфильм",
    "Одесская" to "Одесская киностудия",
    "Беларусьфильм" to "Беларусьфильм",
)

private enum class CinemaQuickPickerKind {
    ERA_AND_YEAR,
    RATING_KP,
    EPISODES_FORMAT,
    STUDIO,
}

@Composable
fun CinemaHallScreen(
    state: CinemaUiState,
    favoriteKeys: Set<String>,
    imageLoader: ImageLoader,
    inlineSearchFocusTrigger: Int = 0,
    onSelectTab: (CinemaFormatTab) -> Unit,
    onOpenCuratedShelf: (CinemaCuratedShelf) -> Unit,
    onCloseOpenedShelf: () -> Unit = { onSelectTab(CinemaFormatTab.COLLECTIONS) },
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
    BackHandler(enabled = state.openedCuratedShelf != null) {
        onCloseOpenedShelf()
    }

    val isTv = LocalIsTvInterface.current
    val isDesktop = LocalIsDesktopApp.current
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
        state.activeFilterUrl,
        state.selectedTab,
    ) {
        state.displayedBrands()
    }

    var activeFacetDialogGroup by remember { mutableStateOf<CinemaFacetGroup?>(null) }
    var activeQuickPicker by remember { mutableStateOf<CinemaQuickPickerKind?>(null) }
    var showSortPickerDialog by remember { mutableStateOf(false) }
    var showSearchBar by remember(state.selectedTab, state.openedCuratedShelf?.id) {
        mutableStateOf(state.inlineQuery.isNotBlank())
    }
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
            else -> 246.dp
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
                                CinemaCompactTopBar(
                                    state = state,
                                    displayedCount = 0,
                                    showSearchBar = showSearchBar,
                                    searchFocusRequester = searchFocusRequester,
                                    isCompactPhone = isCompactPhone,
                                    onSelectTab = onSelectTab,
                                    onCloseOpenedShelf = onCloseOpenedShelf,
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
                                    CinemaCuratedShelfSection(
                                        shelf = shelf,
                                        favoriteKeys = favoriteKeys,
                                        imageLoader = imageLoader,
                                        cardWidth = shelfCardWidth,
                                        showDesktopScrollArrows = isDesktop && !isTv,
                                        onExpandShelf = { onOpenCuratedShelf(shelf) },
                                        onOpenBrand = onOpenBrand,
                                        onToggleFavoriteBrand = onToggleFavoriteBrand,
                                    )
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
                                CinemaCompactTopBar(
                                    state = state,
                                    displayedCount = displayedBrands.size,
                                    showSearchBar = showSearchBar,
                                    searchFocusRequester = searchFocusRequester,
                                    isCompactPhone = isCompactPhone,
                                    onSelectTab = onSelectTab,
                                    onCloseOpenedShelf = onCloseOpenedShelf,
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
                                    CinemaCompactWrappedFilterPanel(
                                        state = state,
                                        onOpenEraAndYearPicker = { activeQuickPicker = CinemaQuickPickerKind.ERA_AND_YEAR },
                                        onOpenRatingPicker = { activeQuickPicker = CinemaQuickPickerKind.RATING_KP },
                                        onOpenEpisodesFormatPicker = { activeQuickPicker = CinemaQuickPickerKind.EPISODES_FORMAT },
                                        onOpenStudioPicker = { activeQuickPicker = CinemaQuickPickerKind.STUDIO },
                                        onOpenFacetPickerDialog = { activeFacetDialogGroup = it },
                                        onSetFreeOnly = onSetFreeOnly,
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
                                CinemaCompactTopBar(
                                    state = state,
                                    displayedCount = displayedBrands.size,
                                    showSearchBar = showSearchBar,
                                    searchFocusRequester = searchFocusRequester,
                                    isCompactPhone = isCompactPhone,
                                    onSelectTab = onSelectTab,
                                    onCloseOpenedShelf = onCloseOpenedShelf,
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
                                    CinemaCompactWrappedFilterPanel(
                                        state = state,
                                        onOpenEraAndYearPicker = { activeQuickPicker = CinemaQuickPickerKind.ERA_AND_YEAR },
                                        onOpenRatingPicker = { activeQuickPicker = CinemaQuickPickerKind.RATING_KP },
                                        onOpenEpisodesFormatPicker = { activeQuickPicker = CinemaQuickPickerKind.EPISODES_FORMAT },
                                        onOpenStudioPicker = { activeQuickPicker = CinemaQuickPickerKind.STUDIO },
                                        onOpenFacetPickerDialog = { activeFacetDialogGroup = it },
                                        onSetFreeOnly = onSetFreeOnly,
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

            // Bottom Dune HD / TV Remote Colored Buttons Legend Bar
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

    // 1. Multi-Column Facet Grid Picker Dialog (Жанры • Поджанры • Страна • Формат)
    activeFacetDialogGroup?.let { group ->
        CinemaFacetOptionGridDialog(
            group = group,
            isSpectaclesTab = state.selectedTab == CinemaFormatTab.SPECTACLES,
            spectacleGenre = state.spectacleGenreFilter,
            spectacleCountry = state.spectacleCountryFilter,
            onSelect = { opt ->
                activeFacetDialogGroup = null
                onSelectFacetOption(group.key, opt)
            },
            onDismiss = { activeFacetDialogGroup = null },
        )
    }

    // 2. Quick Pickers (Эпоха и точный год • Рейтинг КП • Серийность • Киностудия)
    activeQuickPicker?.let { kind ->
        when (kind) {
            CinemaQuickPickerKind.ERA_AND_YEAR -> {
                val yearFacet = state.facets.firstOrNull { it.key == "year" }
                CinemaEraAndYearGridDialog(
                    currentEra = state.eraPreset,
                    yearGroup = yearFacet,
                    onSelectEra = { era ->
                        activeQuickPicker = null
                        onSelectEraPreset(era)
                    },
                    onSelectExactYear = { yearOpt ->
                        activeQuickPicker = null
                        onSelectFacetOption("year", yearOpt)
                    },
                    onDismiss = { activeQuickPicker = null },
                )
            }
            CinemaQuickPickerKind.RATING_KP -> {
                CinemaSimpleOptionDialog(
                    title = "Рейтинг Кинопоиска / IMDb",
                    options = CinemaRatingFilter.entries.map { it.labelRu to (state.ratingFilter == it) },
                    onSelectIndex = { idx ->
                        activeQuickPicker = null
                        onSelectRatingFilter(CinemaRatingFilter.entries[idx])
                    },
                    onDismiss = { activeQuickPicker = null },
                )
            }
            CinemaQuickPickerKind.EPISODES_FORMAT -> {
                CinemaSimpleOptionDialog(
                    title = "Хронометраж и серийность",
                    options = CinemaEpisodesFormatFilter.entries.map { it.labelRu to (state.episodesFormatFilter == it) },
                    onSelectIndex = { idx ->
                        activeQuickPicker = null
                        onSelectEpisodesFormatFilter(CinemaEpisodesFormatFilter.entries[idx])
                    },
                    onDismiss = { activeQuickPicker = null },
                )
            }
            CinemaQuickPickerKind.STUDIO -> {
                CinemaSimpleOptionDialog(
                    title = "Киностудия",
                    options = STUDIO_QUICK_TAGS.map { (tag, label) ->
                        label to (if (tag.isEmpty()) state.studioQueryFilter.isBlank() else state.studioQueryFilter.equals(tag, true))
                    },
                    onSelectIndex = { idx ->
                        activeQuickPicker = null
                        val chosenTag = STUDIO_QUICK_TAGS[idx].first
                        if (chosenTag.isEmpty()) {
                            if (state.studioQueryFilter.isNotBlank()) onSelectStudioFilter(state.studioQueryFilter)
                        } else {
                            onSelectStudioFilter(chosenTag)
                        }
                    },
                    onDismiss = { activeQuickPicker = null },
                )
            }
        }
    }

    // 3. Sort Mode Picker Dialog
    if (showSortPickerDialog) {
        CinemaSimpleOptionDialog(
            title = "Сортировка в Кинозале",
            options = CinemaSortMode.entries.map { it.labelRu to (state.sortMode == it) },
            onSelectIndex = { idx ->
                showSortPickerDialog = false
                onSelectSortMode(CinemaSortMode.entries[idx])
            },
            onDismiss = { showSortPickerDialog = false },
        )
    }
}

/**
 * Curated shelf section in «Подборки»:
 * - Clickable title & subtitle (`Золотой фонд советского кино ›`) opens the full multi-column grid of that collection!
 * - Desktop `‹` / `›` buttons scroll the horizontal shelf smoothly by mouse click!
 */
@Composable
private fun CinemaCuratedShelfSection(
    shelf: CinemaCuratedShelf,
    favoriteKeys: Set<String>,
    imageLoader: ImageLoader,
    cardWidth: androidx.compose.ui.unit.Dp,
    showDesktopScrollArrows: Boolean,
    onExpandShelf: () -> Unit,
    onOpenBrand: (SmotrimBrandCard) -> Unit,
    onToggleFavoriteBrand: (SmotrimBrandCard) -> Unit,
) {
    val rowState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val canScrollLeft by remember { derivedStateOf { rowState.firstVisibleItemIndex > 0 || rowState.firstVisibleItemScrollOffset > 0 } }
    val canScrollRight by remember { derivedStateOf { rowState.canScrollForward } }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Entire title + subtitle block is clickable to expand the curated shelf!
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .tvFocusHighlight(RoundedCornerShape(10.dp))
                    .clickable(onClick = onExpandShelf)
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Column(modifier = Modifier.weight(1f, fill = false)) {
                    Text(
                        text = shelf.title,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (shelf.subtitle.isNotBlank()) {
                        Text(
                            text = shelf.subtitle,
                            color = Color(0xFF93A6C4),
                            fontSize = 11.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (showDesktopScrollArrows) {
                    IconButton(
                        onClick = {
                            scope.launch {
                                val target = (rowState.firstVisibleItemIndex - 3).coerceAtLeast(0)
                                rowState.animateScrollToItem(target)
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
                                val target = (rowState.firstVisibleItemIndex + 3).coerceAtMost((shelf.brands.size - 1).coerceAtLeast(0))
                                rowState.animateScrollToItem(target)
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
                        .clickable(onClick = onExpandShelf),
                    shape = RoundedCornerShape(10.dp),
                    color = SmotrimSurfaceDark,
                    border = BorderStroke(1.dp, SmotrimCardBorder),
                ) {
                    Text(
                        text = "Раскрыть ›",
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

        LazyRow(
            state = rowState,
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
                    modifier = Modifier.width(cardWidth),
                )
            }
        }
    }
}

/**
 * Compact 1-line top bar for «Кинозал» (replaces the old 3-tier tall header so posters get maximum screen height).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CinemaCompactTopBar(
    state: CinemaUiState,
    displayedCount: Int,
    showSearchBar: Boolean,
    searchFocusRequester: FocusRequester,
    isCompactPhone: Boolean,
    onSelectTab: (CinemaFormatTab) -> Unit,
    onCloseOpenedShelf: () -> Unit,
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
        val openedShelf = state.openedCuratedShelf
        if (openedShelf != null) {
            if (isCompactPhone) {
                // 2-row compact mobile header so the full curated shelf title is clearly readable
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            modifier = Modifier
                                .tvFocusHighlight(RoundedCornerShape(10.dp))
                                .clickable(onClick = onCloseOpenedShelf),
                            shape = RoundedCornerShape(10.dp),
                            color = SmotrimSurfaceDark,
                            border = BorderStroke(1.dp, SmotrimCyan),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, tint = SmotrimCyan, modifier = Modifier.size(15.dp))
                                Text("Подборки", color = SmotrimCyan, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, maxLines = 1, softWrap = false)
                            }
                        }

                        Text(
                            text = openedShelf.title,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.5.sp,
                            lineHeight = 18.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (displayedCount > 0) "Показано: $displayedCount" else openedShelf.subtitle,
                            color = Color(0xFF8EA0BC),
                            fontSize = 11.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        CinemaRightToolbarButtons(
                            state = state,
                            displayedCount = displayedCount,
                            showSearchBar = showSearchBar,
                            isCompactPhone = true,
                            onToggleFiltersPanel = onToggleFiltersPanel,
                            onOpenSortDialog = onOpenSortDialog,
                            onCycleViewMode = onCycleViewMode,
                            onToggleSearchBar = onToggleSearchBar,
                            onRefreshCollections = onRefreshCollections,
                        )
                    }
                }
            } else {
                // Dedicated Expanded Curated Shelf Header: [← Подборки] + Title + Right Controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        modifier = Modifier
                            .tvFocusHighlight(RoundedCornerShape(10.dp))
                            .clickable(onClick = onCloseOpenedShelf),
                        shape = RoundedCornerShape(10.dp),
                        color = SmotrimSurfaceDark,
                        border = BorderStroke(1.dp, SmotrimCyan),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, tint = SmotrimCyan, modifier = Modifier.size(16.dp))
                            Text("Подборки", color = SmotrimCyan, fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp)
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = openedShelf.title,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (openedShelf.subtitle.isNotBlank()) {
                            Text(
                                text = openedShelf.subtitle,
                                color = Color(0xFF8EA0BC),
                                fontSize = 11.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    CinemaRightToolbarButtons(
                        state = state,
                        displayedCount = displayedCount,
                        showSearchBar = showSearchBar,
                        isCompactPhone = false,
                        onToggleFiltersPanel = onToggleFiltersPanel,
                        onOpenSortDialog = onOpenSortDialog,
                        onCycleViewMode = onCycleViewMode,
                        onToggleSearchBar = onToggleSearchBar,
                        onRefreshCollections = onRefreshCollections,
                    )
                }
            }
        } else {
            // Single compact row: Format Tabs on left + Filter / Sort / View / Search controls on right
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (isCompactPhone) {
                    LazyRow(
                        modifier = Modifier.weight(1f).tvNoSelfFocus(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        items(CinemaFormatTab.entries, key = { it.name }) { tab ->
                            FilterChip(
                                selected = state.selectedTab == tab,
                                onClick = { onSelectTab(tab) },
                                label = { Text(tab.titleRu, fontSize = 12.5.sp) },
                                modifier = Modifier.tvFocusHighlight(RoundedCornerShape(10.dp)),
                            )
                        }
                    }
                } else {
                    FlowRow(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        CinemaFormatTab.entries.forEach { tab ->
                            FilterChip(
                                selected = state.selectedTab == tab,
                                onClick = { onSelectTab(tab) },
                                label = {
                                    Text(
                                        text = tab.titleRu,
                                        fontWeight = if (state.selectedTab == tab) FontWeight.Bold else FontWeight.Medium,
                                        fontSize = 12.5.sp,
                                    )
                                },
                                modifier = Modifier.tvFocusHighlight(RoundedCornerShape(10.dp)),
                            )
                        }
                    }
                }

                CinemaRightToolbarButtons(
                    state = state,
                    displayedCount = displayedCount,
                    showSearchBar = showSearchBar,
                    isCompactPhone = isCompactPhone,
                    onToggleFiltersPanel = onToggleFiltersPanel,
                    onOpenSortDialog = onOpenSortDialog,
                    onCycleViewMode = onCycleViewMode,
                    onToggleSearchBar = onToggleSearchBar,
                    onRefreshCollections = onRefreshCollections,
                )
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

        // Compact single-line active filter summary ONLY when Filters panel is closed and user has active filters
        if (!state.isFiltersExpanded && state.selectedTab != CinemaFormatTab.COLLECTIONS && state.activeFiltersCount > 0) {
            val activeSummary = buildActiveFilterLabels(state)
            if (activeSummary.isNotEmpty()) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    activeSummary.forEach { badge ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xFF102A42),
                            border = BorderStroke(1.dp, SmotrimCardBorder),
                        ) {
                            Text(
                                text = badge,
                                color = SmotrimCyan,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    }
                    Surface(
                        modifier = Modifier
                            .tvFocusHighlight(RoundedCornerShape(8.dp))
                            .clickable(onClick = onResetFilters),
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0xFF331B1B),
                        border = BorderStroke(1.dp, Color(0xFF8D4949)),
                    ) {
                        Text(
                            text = "✕ Сбросить",
                            color = Color(0xFFFFAB91),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CinemaRightToolbarButtons(
    state: CinemaUiState,
    displayedCount: Int,
    showSearchBar: Boolean,
    isCompactPhone: Boolean,
    onToggleFiltersPanel: () -> Unit,
    onOpenSortDialog: () -> Unit,
    onCycleViewMode: () -> Unit,
    onToggleSearchBar: () -> Unit,
    onRefreshCollections: () -> Unit,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (state.selectedTab != CinemaFormatTab.COLLECTIONS && !isCompactPhone) {
            val countLabel = when {
                state.totalServerCount > displayedCount && state.activeFiltersCount == 0 -> "${state.totalServerCount}"
                displayedCount > 0 -> "$displayedCount"
                else -> ""
            }
            if (countLabel.isNotBlank()) {
                Text(
                    text = countLabel,
                    fontSize = 12.sp,
                    color = Color(0xFF8EA0BC),
                    modifier = Modifier.padding(end = 2.dp),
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

        if (state.selectedTab == CinemaFormatTab.COLLECTIONS) {
            IconButton(
                onClick = onRefreshCollections,
                modifier = Modifier.size(34.dp).tvFocusHighlight(CircleShape),
            ) {
                Icon(Icons.Filled.Refresh, contentDescription = "Обновить подборки")
            }
        } else {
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
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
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
                modifier = Modifier.size(34.dp).tvFocusHighlight(RoundedCornerShape(10.dp)),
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

            // Search toggle (Blue D)
            IconButton(
                onClick = onToggleSearchBar,
                modifier = Modifier.size(34.dp).tvFocusHighlight(RoundedCornerShape(10.dp)),
            ) {
                Icon(
                    Icons.Filled.Search,
                    contentDescription = "Поиск в Кинозале",
                    tint = if (showSearchBar || state.inlineQuery.isNotBlank()) SmotrimGold else SmotrimCyan,
                )
            }
        }
    }
}

private fun buildActiveFilterLabels(state: CinemaUiState): List<String> = buildList {
    val defaultEra = state.openedCuratedShelf?.targetEra ?: CinemaEraPreset.ALL
    if (state.eraPreset != defaultEra) add(state.eraPreset.labelRu)
    state.facets.forEach { grp ->
        if (grp.key != "subscription") {
            val idx = grp.options.indexOfFirst { it.isSelected }
            val opt = grp.options.getOrNull(idx)
            if (idx > 0 && opt != null && !state.isBaseTabDefaultOption(grp.key, opt)) {
                if (!(grp.key == "country" && opt.name.equals("СССР", true) && state.eraPreset.preferUssrSlug)) {
                    add(opt.name)
                }
            }
        }
    }
    if (state.spectacleGenreFilter.isNotBlank()) add(state.spectacleGenreFilter)
    if (state.spectacleCountryFilter.isNotBlank()) add(state.spectacleCountryFilter)
    if (state.ratingFilter != CinemaRatingFilter.ANY) add(state.ratingFilter.labelRu)
    if (state.episodesFormatFilter != CinemaEpisodesFormatFilter.ALL) add(state.episodesFormatFilter.labelRu)
    if (state.studioQueryFilter.isNotBlank()) {
        val label = STUDIO_QUICK_TAGS.firstOrNull { it.first.equals(state.studioQueryFilter, true) }?.second ?: state.studioQueryFilter
        add(label)
    }
    if (!state.freeOnly) add("Включая подписку")
}

/**
 * Compact, zero-clipping wrapped `FlowRow` filter bar:
 * All filter dimensions wrap naturally within the window width (no horizontal cut-off on the right!)
 * and open fast multi-column grid dialogs on click / D-Pad OK.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CinemaCompactWrappedFilterPanel(
    state: CinemaUiState,
    onOpenEraAndYearPicker: () -> Unit,
    onOpenRatingPicker: () -> Unit,
    onOpenEpisodesFormatPicker: () -> Unit,
    onOpenStudioPicker: () -> Unit,
    onOpenFacetPickerDialog: (CinemaFacetGroup) -> Unit,
    onSetFreeOnly: (Boolean) -> Unit,
    onResetFilters: () -> Unit,
) {
    val exactSelectedYear = state.facets
        .firstOrNull { it.key == "year" }
        ?.options
        ?.drop(1)
        ?.firstOrNull { it.isSelected }
        ?.name

    val eraButtonValue = when {
        !exactSelectedYear.isNullOrBlank() -> exactSelectedYear
        state.eraPreset != CinemaEraPreset.ALL -> state.eraPreset.labelRu
        else -> "Все годы"
    }
    val isEraActive = !exactSelectedYear.isNullOrBlank() ||
        state.eraPreset != (state.openedCuratedShelf?.targetEra ?: CinemaEraPreset.ALL)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = SmotrimSurfaceDark,
        border = BorderStroke(1.dp, SmotrimCardBorder),
    ) {
        FlowRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            // 1. Era & Exact Year selector
            CompactDropdownFilterPill(
                prefix = "Годы",
                value = eraButtonValue,
                isHighlighted = isEraActive,
                onClick = onOpenEraAndYearPicker,
            )

            // 2. Server Facets (Жанр • Поджанр • Страна • Формат анимации)
            val facetGroups = state.facets.filter {
                it.key != "subscription" && it.key != "year" && it.options.size > 1
            }
            facetGroups.forEach { grp ->
                val selectedOpt = when {
                    state.selectedTab == CinemaFormatTab.SPECTACLES && grp.key == "genres" ->
                        grp.options.firstOrNull { it.name.equals(state.spectacleGenreFilter, true) }
                    state.selectedTab == CinemaFormatTab.SPECTACLES && grp.key == "country" ->
                        grp.options.firstOrNull { it.name.equals(state.spectacleCountryFilter, true) }
                    else -> grp.options.drop(1).firstOrNull { it.isSelected }
                }
                val prefixRu = when (grp.key) {
                    "genres" -> "Жанр"
                    "sub-genres" -> "Поджанр"
                    "country" -> "Страна"
                    "type" -> "Тип"
                    else -> grp.placeholder.ifBlank { grp.key }
                }
                val isHighlighted = selectedOpt != null && !state.isBaseTabDefaultOption(grp.key, selectedOpt)
                CompactDropdownFilterPill(
                    prefix = prefixRu,
                    value = selectedOpt?.name ?: "Все",
                    isHighlighted = isHighlighted,
                    onClick = { onOpenFacetPickerDialog(grp) },
                )
            }

            // 3. Rating KP
            CompactDropdownFilterPill(
                prefix = "Рейтинг",
                value = if (state.ratingFilter == CinemaRatingFilter.ANY) "Любой" else state.ratingFilter.labelRu,
                isHighlighted = state.ratingFilter != CinemaRatingFilter.ANY,
                onClick = onOpenRatingPicker,
            )

            // 4. Episode Count / Duration Format
            CompactDropdownFilterPill(
                prefix = "Серии",
                value = when (state.episodesFormatFilter) {
                    CinemaEpisodesFormatFilter.ALL -> "Любые"
                    CinemaEpisodesFormatFilter.SINGLE -> "1 сер."
                    CinemaEpisodesFormatFilter.MINI_SERIES -> "2–4 сер."
                    CinemaEpisodesFormatFilter.MULTI_SERIES -> "5+ сер."
                },
                isHighlighted = state.episodesFormatFilter != CinemaEpisodesFormatFilter.ALL,
                onClick = onOpenEpisodesFormatPicker,
            )

            // 5. Film Studio
            val studioLabel = STUDIO_QUICK_TAGS
                .firstOrNull { it.first.isNotEmpty() && it.first.equals(state.studioQueryFilter, true) }
                ?.second
                ?.replace("Киностудия им. М. ", "Им. ")
                ?: if (state.studioQueryFilter.isNotBlank()) state.studioQueryFilter else "Все"
            CompactDropdownFilterPill(
                prefix = "Студия",
                value = studioLabel,
                isHighlighted = state.studioQueryFilter.isNotBlank(),
                onClick = onOpenStudioPicker,
            )

            // 6. Free Content Toggle
            Surface(
                modifier = Modifier
                    .tvFocusHighlight(RoundedCornerShape(9.dp))
                    .clickable { onSetFreeOnly(!state.freeOnly) },
                shape = RoundedCornerShape(9.dp),
                color = if (state.freeOnly) Color(0xFF133322) else SmotrimSurfaceVariant,
                border = BorderStroke(1.dp, if (state.freeOnly) SmotrimArchiveGreen else SmotrimCardBorder),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    if (state.freeOnly) {
                        Icon(Icons.Filled.Check, contentDescription = null, tint = SmotrimArchiveGreen, modifier = Modifier.size(14.dp))
                    }
                    Text(
                        text = "Бесплатно",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (state.freeOnly) Color(0xFFA5D6A7) else Color(0xFFB3C0D6),
                    )
                }
            }

            // 7. Reset All Filters button (inline right inside FlowRow)
            if (state.activeFiltersCount > 0) {
                Surface(
                    modifier = Modifier
                        .tvFocusHighlight(RoundedCornerShape(9.dp))
                        .clickable(onClick = onResetFilters),
                    shape = RoundedCornerShape(9.dp),
                    color = Color(0xFF331B1B),
                    border = BorderStroke(1.dp, Color(0xFF8D4949)),
                ) {
                    Text(
                        text = "✕ Сбросить всё",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFFFFAB91),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun CompactDropdownFilterPill(
    prefix: String,
    value: String,
    isHighlighted: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .tvFocusHighlight(RoundedCornerShape(9.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(9.dp),
        color = if (isHighlighted) Color(0xFF0E3958) else SmotrimSurfaceVariant,
        border = BorderStroke(1.dp, if (isHighlighted) SmotrimGold else SmotrimCardBorder),
    ) {
        Row(
            modifier = Modifier.padding(start = 10.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = "$prefix:",
                fontSize = 11.5.sp,
                color = Color(0xFF9AB0CF),
            )
            Text(
                text = value,
                fontSize = 12.sp,
                fontWeight = if (isHighlighted) FontWeight.Bold else FontWeight.SemiBold,
                color = if (isHighlighted) SmotrimGold else Color.White,
                maxLines = 1,
            )
            Icon(
                Icons.Filled.ArrowDropDown,
                contentDescription = null,
                tint = if (isHighlighted) SmotrimGold else Color(0xFF9AB0CF),
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

/**
 * Combined Era Presets + Exact Year multi-column grid dialog.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CinemaEraAndYearGridDialog(
    currentEra: CinemaEraPreset,
    yearGroup: CinemaFacetGroup?,
    onSelectEra: (CinemaEraPreset) -> Unit,
    onSelectExactYear: (CinemaFacetOption) -> Unit,
    onDismiss: () -> Unit,
) {
    val exactYears = remember(yearGroup) { yearGroup?.options?.drop(1).orEmpty() }
    val hasExactYearSelected = remember(exactYears) { exactYears.any { it.isSelected } }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Эпоха и год выпуска", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().height(400.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("Быстрый выбор эпохи / десятилетия:", fontSize = 12.sp, color = Color(0xFF9AB0CF), fontWeight = FontWeight.SemiBold)
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    CinemaEraPreset.entries.forEach { era ->
                        val selected = !hasExactYearSelected && currentEra == era
                        Surface(
                            modifier = Modifier
                                .tvFocusHighlight(RoundedCornerShape(9.dp))
                                .clickable { onSelectEra(era) },
                            shape = RoundedCornerShape(9.dp),
                            color = if (selected) Color(0xFF0E3C5C) else SmotrimSurfaceVariant,
                            border = BorderStroke(1.dp, if (selected) SmotrimCyan else SmotrimCardBorder),
                        ) {
                            Text(
                                text = era.labelRu,
                                fontSize = 12.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) Color.White else Color(0xFFD5E1F2),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            )
                        }
                    }
                }

                if (exactYears.isNotEmpty()) {
                    Text("Или выберите точный год (${exactYears.size}):", fontSize = 12.sp, color = Color(0xFF9AB0CF), fontWeight = FontWeight.SemiBold)
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(4),
                        modifier = Modifier.fillMaxSize().tvNoSelfFocus(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        items(exactYears, key = { "yr_${it.name}_${it.url}" }) { opt ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .tvFocusHighlight(RoundedCornerShape(8.dp))
                                    .clickable { onSelectExactYear(opt) },
                                shape = RoundedCornerShape(8.dp),
                                color = if (opt.isSelected) Color(0xFF0E3C5C) else SmotrimSurfaceVariant,
                                border = BorderStroke(1.dp, if (opt.isSelected) SmotrimGold else SmotrimCardBorder),
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(vertical = 7.dp, horizontal = 4.dp),
                                ) {
                                    Text(
                                        text = opt.name,
                                        fontSize = 12.5.sp,
                                        fontWeight = if (opt.isSelected) FontWeight.Bold else FontWeight.Normal,
                                        color = if (opt.isSelected) SmotrimGold else Color(0xFFD5E1F2),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.tvFocusHighlight(RoundedCornerShape(12.dp))) {
                Text("Закрыть")
            }
        },
    )
}

/**
 * Multi-column grid dialog for Genres, Sub-genres, and Countries (pins СССР & Россия right at the top for Countries!).
 */
@Composable
private fun CinemaFacetOptionGridDialog(
    group: CinemaFacetGroup,
    isSpectaclesTab: Boolean,
    spectacleGenre: String,
    spectacleCountry: String,
    onSelect: (CinemaFacetOption) -> Unit,
    onDismiss: () -> Unit,
) {
    var filterText by remember(group.key) { mutableStateOf("") }
    val orderedOptions = remember(group.key, group.options) {
        if (group.key == "country" && group.options.size > 3) {
            val firstAll = group.options.take(1)
            val rest = group.options.drop(1)
            val pinned = rest.filter { it.name.equals("СССР", true) || it.name.equals("Россия", true) }
                .sortedBy { if (it.name.equals("СССР", true)) 0 else 1 }
            val others = rest.filterNot { it.name.equals("СССР", true) || it.name.equals("Россия", true) }
            firstAll + pinned + others
        } else {
            group.options
        }
    }
    val filteredOptions = remember(orderedOptions, filterText) {
        val q = filterText.trim().lowercase()
        if (q.isEmpty()) orderedOptions else orderedOptions.filter { it.name.lowercase().contains(q) }
    }
    val titleRu = when (group.key) {
        "genres" -> "Выбор жанра"
        "sub-genres" -> "Выбор поджанра"
        "country" -> "Страна производства"
        "type" -> "Формат"
        else -> group.placeholder.ifBlank { "Выбор фильтра" }
    }
    val cols = if (group.key == "sub-genres") 2 else 2

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(titleRu, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().height(390.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (group.options.size > 10) {
                    TvSafeSearchField(
                        value = filterText,
                        onValueChange = { filterText = it },
                        onSubmit = {},
                        placeholder = "Быстрый фильтр по списку (${group.options.size - 1})…",
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                LazyVerticalGrid(
                    columns = GridCells.Fixed(cols),
                    modifier = Modifier.fillMaxSize().tvNoSelfFocus(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    items(filteredOptions, key = { "${it.name}_${it.url}" }) { opt ->
                        val isSelected = when {
                            isSpectaclesTab && group.key == "genres" ->
                                (opt.url == "all" && spectacleGenre.isBlank()) || opt.name.equals(spectacleGenre, true)
                            isSpectaclesTab && group.key == "country" ->
                                (opt.url == "all" && spectacleCountry.isBlank()) || opt.name.equals(spectacleCountry, true)
                            else -> opt.isSelected
                        }
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .tvFocusHighlight(RoundedCornerShape(9.dp))
                                .clickable { onSelect(opt) },
                            shape = RoundedCornerShape(9.dp),
                            color = if (isSelected) Color(0xFF0E3C5C) else SmotrimSurfaceVariant,
                            border = BorderStroke(1.dp, if (isSelected) SmotrimCyan else SmotrimCardBorder),
                        ) {
                            Text(
                                text = opt.name,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                color = if (isSelected) Color.White else Color(0xFFD5E1F2),
                                fontSize = 12.5.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.tvFocusHighlight(RoundedCornerShape(12.dp))) {
                Text("Закрыть")
            }
        },
    )
}

@Composable
private fun CinemaSimpleOptionDialog(
    title: String,
    options: List<Pair<String, Boolean>>,
    onSelectIndex: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                options.forEachIndexed { idx, (label, selected) ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .tvFocusHighlight(RoundedCornerShape(10.dp))
                            .clickable { onSelectIndex(idx) },
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) Color(0xFF0E3C5C) else SmotrimSurfaceVariant,
                        border = BorderStroke(1.dp, if (selected) SmotrimCyan else SmotrimCardBorder),
                    ) {
                        Text(
                            text = label,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) Color.White else Color(0xFFD5E1F2),
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.tvFocusHighlight(RoundedCornerShape(12.dp))) {
                Text("Закрыть")
            }
        },
    )
}

/**
 * Detailed horizontal card for `CinemaViewMode.DETAILED_LIST`:
 * Strictly follows `tvRowContainerHighlight` (non-focusable outer container) with horizontal sibling focus targets.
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
