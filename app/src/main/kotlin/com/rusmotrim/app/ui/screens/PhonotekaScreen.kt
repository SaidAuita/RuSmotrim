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
import androidx.compose.material.icons.filled.Headphones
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.ImageLoader
import com.rusmotrim.app.data.model.CinemaFacetGroup
import com.rusmotrim.app.data.model.CinemaFacetOption
import com.rusmotrim.app.data.model.CinemaViewMode
import com.rusmotrim.app.data.model.PhonotekaChaptersFilter
import com.rusmotrim.app.data.model.PhonotekaCuratedShelf
import com.rusmotrim.app.data.model.PhonotekaEraPreset
import com.rusmotrim.app.data.model.PhonotekaFormatTab
import com.rusmotrim.app.data.model.PhonotekaSortMode
import com.rusmotrim.app.data.model.PhonotekaStationFilter
import com.rusmotrim.app.data.model.SmotrimBrandCard
import com.rusmotrim.app.ui.PhonotekaUiState
import com.rusmotrim.app.ui.components.SmotrimAsyncImage
import com.rusmotrim.app.ui.components.SmotrimBrandCardView
import com.rusmotrim.app.ui.theme.LocalIsDesktopApp
import com.rusmotrim.app.ui.theme.LocalIsTvInterface
import com.rusmotrim.app.ui.theme.SmotrimArchiveGreen
import com.rusmotrim.app.ui.theme.SmotrimCardBorder
import com.rusmotrim.app.ui.theme.SmotrimCyan
import com.rusmotrim.app.ui.theme.SmotrimGold
import com.rusmotrim.app.ui.theme.SmotrimSurfaceDark
import com.rusmotrim.app.ui.theme.SmotrimSurfaceVariant
import com.rusmotrim.app.ui.theme.TvSafeSearchField
import com.rusmotrim.app.ui.theme.tvFocusHighlight
import com.rusmotrim.app.ui.theme.tvNoSelfFocus
import com.rusmotrim.app.ui.theme.tvRowContainerHighlight
import kotlinx.coroutines.launch

internal val NARRATOR_QUICK_TAGS = listOf(
    "" to "Все чтецы и исполнители",
    "Литвинов" to "Николай Литвинов",
    "Смоктуновский" to "Иннокентий Смоктуновский",
    "Соломин" to "Юрий Соломин",
    "Олег Ефремов" to "Олег Ефремов",
    "Гафт" to "Валентин Гафт",
    "Филатов" to "Леонид Филатов",
    "Пускепалис" to "Сергей Пускепалис",
    "Никита Ефремов" to "Никита Ефремов",
    "Смоляков" to "Андрей Смоляков",
    "Суханов" to "Максим Суханов",
    "Горевой" to "Михаил Горевой",
)

private enum class PhonotekaQuickPickerKind {
    ERA_AND_YEAR,
    STATION_SOURCE,
    CHAPTERS_FORMAT,
    NARRATOR,
}

@Composable
fun PhonotekaScreen(
    state: PhonotekaUiState,
    favoriteKeys: Set<String>,
    imageLoader: ImageLoader,
    inlineSearchFocusTrigger: Int = 0,
    onSelectTab: (PhonotekaFormatTab) -> Unit,
    onOpenCuratedShelf: (PhonotekaCuratedShelf) -> Unit,
    onCloseOpenedShelf: () -> Unit = { onSelectTab(PhonotekaFormatTab.COLLECTIONS) },
    onSelectFacetOption: (String, CinemaFacetOption) -> Unit,
    onSelectEraPreset: (PhonotekaEraPreset) -> Unit,
    onSelectStationFilter: (PhonotekaStationFilter) -> Unit,
    onSelectChaptersFilter: (PhonotekaChaptersFilter) -> Unit,
    onSelectNarratorFilter: (String) -> Unit,
    onSetFreeOnly: (Boolean) -> Unit,
    onInlineQueryChange: (String) -> Unit,
    onSearchAcrossPlatform: (String) -> Unit,
    onSelectSortMode: (PhonotekaSortMode) -> Unit,
    onCycleSortMode: () -> Unit,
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
        state.stationFilter,
        state.chaptersFilter,
        state.narratorQueryFilter,
        state.localGenreFilter,
        state.localCountryFilter,
        state.inlineQuery,
        state.sortMode,
        state.activeFilterUrl,
        state.selectedTab,
    ) {
        state.displayedBrands()
    }

    var activeFacetDialogGroup by remember { mutableStateOf<CinemaFacetGroup?>(null) }
    var activeQuickPicker by remember { mutableStateOf<PhonotekaQuickPickerKind?>(null) }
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
                    state.selectedTab == PhonotekaFormatTab.COLLECTIONS -> {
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
                            item(key = "phono_header_collections") {
                                PhonotekaCompactTopBar(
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
                                item(key = "phono_collections_loading") {
                                    Box(
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        CircularProgressIndicator(color = SmotrimCyan)
                                    }
                                }
                            } else if (state.errorMessage.isNotBlank() && state.curatedShelves.isEmpty()) {
                                item(key = "phono_collections_error") {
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
                                    PhonotekaCuratedShelfSection(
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
                            item(key = "phono_header_list") {
                                PhonotekaCompactTopBar(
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
                                item(key = "phono_filters_panel_list") {
                                    PhonotekaCompactWrappedFilterPanel(
                                        state = state,
                                        onOpenEraAndYearPicker = { activeQuickPicker = PhonotekaQuickPickerKind.ERA_AND_YEAR },
                                        onOpenStationPicker = { activeQuickPicker = PhonotekaQuickPickerKind.STATION_SOURCE },
                                        onOpenChaptersPicker = { activeQuickPicker = PhonotekaQuickPickerKind.CHAPTERS_FORMAT },
                                        onOpenNarratorPicker = { activeQuickPicker = PhonotekaQuickPickerKind.NARRATOR },
                                        onOpenFacetPickerDialog = { activeFacetDialogGroup = it },
                                        onSetFreeOnly = onSetFreeOnly,
                                        onResetFilters = onResetFilters,
                                    )
                                }
                            }

                            when {
                                state.isLoading && displayedBrands.isEmpty() -> {
                                    item(key = "phono_list_loading") {
                                        Box(modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp), contentAlignment = Alignment.Center) {
                                            CircularProgressIndicator(color = SmotrimCyan)
                                        }
                                    }
                                }
                                state.errorMessage.isNotBlank() && displayedBrands.isEmpty() -> {
                                    item(key = "phono_list_error") {
                                        PhonotekaErrorRetryBlock(state.errorMessage) { onSelectTab(state.selectedTab) }
                                    }
                                }
                                displayedBrands.isEmpty() -> {
                                    item(key = "phono_list_empty") {
                                        PhonotekaEmptyFilterBlock(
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
                                        PhonotekaDetailedBrandRowCard(
                                            brand = brand,
                                            imageLoader = imageLoader,
                                            isFavorite = "brand:${brand.brandId}" in favoriteKeys,
                                            compactMobile = isCompactPhone,
                                            onOpenBrand = { onOpenBrand(brand) },
                                            onToggleFavorite = { onToggleFavoriteBrand(brand) },
                                        )
                                    }
                                    if (state.isLoadingMore) {
                                        item(key = "phono_list_more") {
                                            Box(modifier = Modifier.fillMaxWidth().padding(14.dp), contentAlignment = Alignment.Center) {
                                                CircularProgressIndicator(modifier = Modifier.size(26.dp), color = SmotrimCyan)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 3. Cover Grid Mode (`POSTER_GRID` — 4-5 columns on TV / Desktop, 2 on Phone)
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
                            item(key = "phono_header_grid", span = { GridItemSpan(maxLineSpan) }) {
                                PhonotekaCompactTopBar(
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
                                item(key = "phono_filters_panel_grid", span = { GridItemSpan(maxLineSpan) }) {
                                    PhonotekaCompactWrappedFilterPanel(
                                        state = state,
                                        onOpenEraAndYearPicker = { activeQuickPicker = PhonotekaQuickPickerKind.ERA_AND_YEAR },
                                        onOpenStationPicker = { activeQuickPicker = PhonotekaQuickPickerKind.STATION_SOURCE },
                                        onOpenChaptersPicker = { activeQuickPicker = PhonotekaQuickPickerKind.CHAPTERS_FORMAT },
                                        onOpenNarratorPicker = { activeQuickPicker = PhonotekaQuickPickerKind.NARRATOR },
                                        onOpenFacetPickerDialog = { activeFacetDialogGroup = it },
                                        onSetFreeOnly = onSetFreeOnly,
                                        onResetFilters = onResetFilters,
                                    )
                                }
                            }

                            when {
                                state.isLoading && displayedBrands.isEmpty() -> {
                                    item(key = "phono_grid_loading", span = { GridItemSpan(maxLineSpan) }) {
                                        Box(modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp), contentAlignment = Alignment.Center) {
                                            CircularProgressIndicator(color = SmotrimCyan)
                                        }
                                    }
                                }
                                state.errorMessage.isNotBlank() && displayedBrands.isEmpty() -> {
                                    item(key = "phono_grid_error", span = { GridItemSpan(maxLineSpan) }) {
                                        PhonotekaErrorRetryBlock(state.errorMessage) { onSelectTab(state.selectedTab) }
                                    }
                                }
                                displayedBrands.isEmpty() -> {
                                    item(key = "phono_grid_empty", span = { GridItemSpan(maxLineSpan) }) {
                                        PhonotekaEmptyFilterBlock(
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
                                        item(key = "phono_grid_more", span = { GridItemSpan(maxLineSpan) }) {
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
                PhonotekaColorRemoteFooterBar(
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

    // 1. Multi-Column Facet Grid Picker Dialog (Жанры • Страна)
    activeFacetDialogGroup?.let { group ->
        PhonotekaFacetOptionGridDialog(
            group = group,
            isLocalFacetTab = state.isLocalFacetTab,
            localGenre = state.localGenreFilter,
            localCountry = state.localCountryFilter,
            onSelect = { opt ->
                activeFacetDialogGroup = null
                onSelectFacetOption(group.key, opt)
            },
            onDismiss = { activeFacetDialogGroup = null },
        )
    }

    // 2. Quick Pickers (Фонд/Годы • Радиостанция • Объём глав • Чтец/Исполнитель)
    activeQuickPicker?.let { kind ->
        when (kind) {
            PhonotekaQuickPickerKind.ERA_AND_YEAR -> {
                val yearFacet = state.facets.firstOrNull { it.key == "year" }
                PhonotekaEraAndYearGridDialog(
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
            PhonotekaQuickPickerKind.STATION_SOURCE -> {
                PhonotekaSimpleOptionDialog(
                    title = "Радиостанция и аудиофонд",
                    options = PhonotekaStationFilter.entries.map { it.labelRu to (state.stationFilter == it) },
                    onSelectIndex = { idx ->
                        activeQuickPicker = null
                        onSelectStationFilter(PhonotekaStationFilter.entries[idx])
                    },
                    onDismiss = { activeQuickPicker = null },
                )
            }
            PhonotekaQuickPickerKind.CHAPTERS_FORMAT -> {
                PhonotekaSimpleOptionDialog(
                    title = "Формат и количество глав",
                    options = PhonotekaChaptersFilter.entries.map { it.labelRu to (state.chaptersFilter == it) },
                    onSelectIndex = { idx ->
                        activeQuickPicker = null
                        onSelectChaptersFilter(PhonotekaChaptersFilter.entries[idx])
                    },
                    onDismiss = { activeQuickPicker = null },
                )
            }
            PhonotekaQuickPickerKind.NARRATOR -> {
                PhonotekaSimpleOptionDialog(
                    title = "Чтец / Актёр исполнения",
                    options = NARRATOR_QUICK_TAGS.map { (tag, label) ->
                        label to (if (tag.isEmpty()) state.narratorQueryFilter.isBlank() else state.narratorQueryFilter.equals(tag, true))
                    },
                    onSelectIndex = { idx ->
                        activeQuickPicker = null
                        val chosenTag = NARRATOR_QUICK_TAGS[idx].first
                        if (chosenTag.isEmpty()) {
                            if (state.narratorQueryFilter.isNotBlank()) onSelectNarratorFilter(state.narratorQueryFilter)
                        } else {
                            onSelectNarratorFilter(chosenTag)
                        }
                    },
                    onDismiss = { activeQuickPicker = null },
                )
            }
        }
    }

    // 3. Sort Mode Picker Dialog
    if (showSortPickerDialog) {
        PhonotekaSimpleOptionDialog(
            title = "Сортировка в Фонотеке",
            options = PhonotekaSortMode.entries.map { it.labelRu to (state.sortMode == it) },
            onSelectIndex = { idx ->
                showSortPickerDialog = false
                onSelectSortMode(PhonotekaSortMode.entries[idx])
            },
            onDismiss = { showSortPickerDialog = false },
        )
    }
}

@Composable
private fun PhonotekaCuratedShelfSection(
    shelf: PhonotekaCuratedShelf,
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PhonotekaCompactTopBar(
    state: PhonotekaUiState,
    displayedCount: Int,
    showSearchBar: Boolean,
    searchFocusRequester: FocusRequester,
    isCompactPhone: Boolean,
    onSelectTab: (PhonotekaFormatTab) -> Unit,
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
                        PhonotekaRightToolbarButtons(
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

                    PhonotekaRightToolbarButtons(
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
                        items(PhonotekaFormatTab.entries, key = { it.name }) { tab ->
                            FilterChip(
                                selected = state.selectedTab == tab,
                                onClick = { onSelectTab(tab) },
                                label = { Text(tab.titleRu, fontSize = 12.5.sp, maxLines = 1, softWrap = false) },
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
                        PhonotekaFormatTab.entries.forEach { tab ->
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

                PhonotekaRightToolbarButtons(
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

        if (showSearchBar && state.selectedTab != PhonotekaFormatTab.COLLECTIONS) {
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
                    placeholder = if (isCompactPhone) {
                        "Книга, спектакль, автор или чтец…"
                    } else {
                        "Фильтр по загруженным или Enter для глобального поиска книги / спектакля / чтеца…"
                    },
                    focusRequester = searchFocusRequester,
                    showInlineClear = true,
                    modifier = Modifier.weight(1f),
                )
                if (state.inlineQuery.isNotBlank()) {
                    OutlinedButton(
                        onClick = { onSearchAcrossPlatform(state.inlineQuery.trim()) },
                        modifier = Modifier.tvFocusHighlight(RoundedCornerShape(12.dp)),
                    ) {
                        Text("Найти везде", fontSize = 12.sp, maxLines = 1, softWrap = false)
                    }
                }
            }
        }

        if (!state.isFiltersExpanded && state.selectedTab != PhonotekaFormatTab.COLLECTIONS && state.activeFiltersCount > 0) {
            val activeSummary = buildPhonotekaActiveFilterLabels(state)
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
private fun PhonotekaRightToolbarButtons(
    state: PhonotekaUiState,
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
        if (state.selectedTab != PhonotekaFormatTab.COLLECTIONS && !isCompactPhone) {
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
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }

        if (state.selectedTab == PhonotekaFormatTab.COLLECTIONS) {
            IconButton(
                onClick = onRefreshCollections,
                modifier = Modifier.size(34.dp).tvFocusHighlight(CircleShape),
            ) {
                Icon(Icons.Filled.Refresh, contentDescription = "Обновить подборки")
            }
        } else {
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

            IconButton(
                onClick = onToggleSearchBar,
                modifier = Modifier.size(34.dp).tvFocusHighlight(RoundedCornerShape(10.dp)),
            ) {
                Icon(
                    Icons.Filled.Search,
                    contentDescription = "Поиск в Фонотеке",
                    tint = if (showSearchBar || state.inlineQuery.isNotBlank()) SmotrimGold else SmotrimCyan,
                )
            }
        }
    }
}

private fun buildPhonotekaActiveFilterLabels(state: PhonotekaUiState): List<String> = buildList {
    val defaultEra = state.openedCuratedShelf?.targetEra ?: PhonotekaEraPreset.ALL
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
    if (state.localGenreFilter.isNotBlank()) add(state.localGenreFilter)
    if (state.localCountryFilter.isNotBlank()) add(state.localCountryFilter)
    if (state.stationFilter != PhonotekaStationFilter.ALL) add(state.stationFilter.labelRu)
    if (state.chaptersFilter != PhonotekaChaptersFilter.ALL) add(state.chaptersFilter.labelRu)
    if (state.narratorQueryFilter.isNotBlank()) {
        val label = NARRATOR_QUICK_TAGS.firstOrNull { it.first.equals(state.narratorQueryFilter, true) }?.second ?: state.narratorQueryFilter
        add("🎙 $label")
    }
    if (!state.freeOnly) add("Включая подписку")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PhonotekaCompactWrappedFilterPanel(
    state: PhonotekaUiState,
    onOpenEraAndYearPicker: () -> Unit,
    onOpenStationPicker: () -> Unit,
    onOpenChaptersPicker: () -> Unit,
    onOpenNarratorPicker: () -> Unit,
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
        state.eraPreset != PhonotekaEraPreset.ALL -> state.eraPreset.labelRu
        else -> "Все годы"
    }
    val isEraActive = !exactSelectedYear.isNullOrBlank() ||
        state.eraPreset != (state.openedCuratedShelf?.targetEra ?: PhonotekaEraPreset.ALL)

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
            // 1. Era / Gosteleradiofond & Exact Year
            PhonotekaDropdownFilterPill(
                prefix = "Годы / Фонд",
                value = eraButtonValue,
                isHighlighted = isEraActive,
                onClick = onOpenEraAndYearPicker,
            )

            // 2. Facets (Жанр • Страна)
            val facetGroups = state.facets.filter {
                it.key != "subscription" && it.key != "year" && it.options.size > 1
            }
            facetGroups.forEach { grp ->
                val selectedOpt = when {
                    state.isLocalFacetTab && grp.key == "genres" ->
                        grp.options.firstOrNull { it.name.equals(state.localGenreFilter, true) }
                    state.isLocalFacetTab && grp.key == "country" ->
                        grp.options.firstOrNull { it.name.equals(state.localCountryFilter, true) }
                    else -> grp.options.drop(1).firstOrNull { it.isSelected }
                }
                val prefixRu = when (grp.key) {
                    "genres" -> "Жанр"
                    "country" -> "Страна"
                    else -> grp.placeholder.ifBlank { grp.key }
                }
                val isHighlighted = selectedOpt != null && !state.isBaseTabDefaultOption(grp.key, selectedOpt)
                PhonotekaDropdownFilterPill(
                    prefix = prefixRu,
                    value = selectedOpt?.name ?: "Все",
                    isHighlighted = isHighlighted,
                    onClick = { onOpenFacetPickerDialog(grp) },
                )
            }

            // 3. Radio Station / Source
            PhonotekaDropdownFilterPill(
                prefix = "Источник",
                value = if (state.stationFilter == PhonotekaStationFilter.ALL) "Все" else state.stationFilter.labelRu,
                isHighlighted = state.stationFilter != PhonotekaStationFilter.ALL,
                onClick = onOpenStationPicker,
            )

            // 4. Chapters / Parts Format
            PhonotekaDropdownFilterPill(
                prefix = "Главы",
                value = when (state.chaptersFilter) {
                    PhonotekaChaptersFilter.ALL -> "Любые"
                    PhonotekaChaptersFilter.SINGLE -> "1 часть"
                    PhonotekaChaptersFilter.CHAPTERS_2_10 -> "2–10 гл."
                    PhonotekaChaptersFilter.LARGE_11_PLUS -> "11+ гл."
                },
                isHighlighted = state.chaptersFilter != PhonotekaChaptersFilter.ALL,
                onClick = onOpenChaptersPicker,
            )

            // 5. Reader / Actor
            val narratorLabel = NARRATOR_QUICK_TAGS
                .firstOrNull { it.first.isNotEmpty() && it.first.equals(state.narratorQueryFilter, true) }
                ?.second
                ?: if (state.narratorQueryFilter.isNotBlank()) state.narratorQueryFilter else "Все"
            PhonotekaDropdownFilterPill(
                prefix = "Чтец",
                value = narratorLabel,
                isHighlighted = state.narratorQueryFilter.isNotBlank(),
                onClick = onOpenNarratorPicker,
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
private fun PhonotekaDropdownFilterPill(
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
            Text(text = "$prefix:", fontSize = 11.5.sp, color = Color(0xFF9AB0CF))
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PhonotekaEraAndYearGridDialog(
    currentEra: PhonotekaEraPreset,
    yearGroup: CinemaFacetGroup?,
    onSelectEra: (PhonotekaEraPreset) -> Unit,
    onSelectExactYear: (CinemaFacetOption) -> Unit,
    onDismiss: () -> Unit,
) {
    val exactYears = remember(yearGroup) { yearGroup?.options?.drop(1).orEmpty() }
    val hasExactYearSelected = remember(exactYears) { exactYears.any { it.isSelected } }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Аудиофонд и год записи", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().height(400.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("Эпоха / радиофонд:", fontSize = 12.sp, color = Color(0xFF9AB0CF), fontWeight = FontWeight.SemiBold)
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    PhonotekaEraPreset.entries.forEach { era ->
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
                    Text("Или выберите точный год записи (${exactYears.size}):", fontSize = 12.sp, color = Color(0xFF9AB0CF), fontWeight = FontWeight.SemiBold)
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(4),
                        modifier = Modifier.fillMaxSize().tvNoSelfFocus(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        items(exactYears, key = { "pyr_${it.name}_${it.url}" }) { opt ->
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

@Composable
private fun PhonotekaFacetOptionGridDialog(
    group: CinemaFacetGroup,
    isLocalFacetTab: Boolean,
    localGenre: String,
    localCountry: String,
    onSelect: (CinemaFacetOption) -> Unit,
    onDismiss: () -> Unit,
) {
    var filterText by remember(group.key) { mutableStateOf("") }
    val orderedOptions = remember(group.key, group.options) {
        if (group.key == "country" && group.options.size > 2) {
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
        "genres" -> "Жанр и тематика Фонотеки"
        "country" -> "Страна / Аудиофонд"
        else -> group.placeholder.ifBlank { "Выбор фильтра" }
    }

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
                        showInlineClear = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier.fillMaxSize().tvNoSelfFocus(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    items(filteredOptions, key = { "${it.name}_${it.url}" }) { opt ->
                        val isSelected = when {
                            isLocalFacetTab && group.key == "genres" ->
                                (opt.url == "all" && localGenre.isBlank()) || opt.name.equals(localGenre, true)
                            isLocalFacetTab && group.key == "country" ->
                                (opt.url == "all" && localCountry.isBlank()) || opt.name.equals(localCountry, true)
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
private fun PhonotekaSimpleOptionDialog(
    title: String,
    options: List<Pair<String, Boolean>>,
    onSelectIndex: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().height(360.dp).tvNoSelfFocus(),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                listItemsIndexed(options) { idx, (label, selected) ->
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

@Composable
private fun PhonotekaDetailedBrandRowCard(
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
                    if (brand.typeName.isNotBlank()) {
                        Surface(
                            color = Color(0xCC0A1322),
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier.align(Alignment.TopStart).padding(5.dp),
                        ) {
                            Text(
                                text = brand.typeName,
                                color = SmotrimGold,
                                fontSize = 10.sp,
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
                    if (brand.narratorLabel.isNotBlank()) {
                        Text(
                            text = "🎙 Чтец / Исполнитель: ${brand.narratorLabel}",
                            color = SmotrimGold,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    val metaLine = buildList {
                        if (brand.yearLabel.isNotBlank()) add(brand.yearLabel)
                        if (brand.compactCountriesLabel.isNotBlank()) add(brand.compactCountriesLabel)
                        if (brand.genres.isNotEmpty()) add(brand.genres.take(3).joinToString(", "))
                        brand.channels.firstOrNull()?.title?.takeIf { it.isNotBlank() }?.let(::add)
                        if (brand.episodesCount > 1) add("${brand.episodesCount} гл.")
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
                        Text("Слушать", fontSize = 12.5.sp)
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
private fun PhonotekaColorRemoteFooterBar(
    state: PhonotekaUiState,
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
        Icon(Icons.Filled.Headphones, contentDescription = null, tint = SmotrimGold, modifier = Modifier.size(15.dp))
        Text("Пульт:", color = Color(0xFF8EA0BC), fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)

        PhonoRemoteColorLegendChip(
            dotColor = Color(0xFFE53935),
            keyName = "A",
            label = if (state.selectedTab == PhonotekaFormatTab.COLLECTIONS) {
                "Витрина аудиокниг"
            } else {
                "Вид: ${state.viewMode.labelRu}"
            },
            onClick = onRedAction,
        )
        PhonoRemoteColorLegendChip(
            dotColor = Color(0xFF43A047),
            keyName = "B",
            label = if (state.activeFiltersCount > 0) "Фильтры (${state.activeFiltersCount})" else "Фильтры",
            onClick = onGreenAction,
        )
        PhonoRemoteColorLegendChip(
            dotColor = Color(0xFFFDD835),
            keyName = "C",
            label = "Сорт: ${state.sortMode.shortRu}",
            onClick = onYellowAction,
        )
        PhonoRemoteColorLegendChip(
            dotColor = Color(0xFF1E88E5),
            keyName = "D",
            label = "Поиск книг, спектаклей и чтецов",
            onClick = onBlueAction,
        )
    }
}

@Composable
private fun PhonoRemoteColorLegendChip(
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
private fun PhonotekaErrorRetryBlock(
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
private fun PhonotekaEmptyFilterBlock(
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
            text = "По выбранным фильтрам в Фонотеке на текущих страницах совпадений не найдено",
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
