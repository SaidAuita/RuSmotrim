package com.rusmotrim.app.ui.screens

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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import com.rusmotrim.app.data.model.SmotrimBrandCard
import com.rusmotrim.app.data.model.SmotrimBrandCategory
import com.rusmotrim.app.data.model.SmotrimChannelCard
import com.rusmotrim.app.data.model.WatchProgressRecord
import com.rusmotrim.app.ui.CatalogUiState
import com.rusmotrim.app.ui.HomeUiState
import com.rusmotrim.app.ui.components.SmotrimAsyncImage
import com.rusmotrim.app.ui.components.SmotrimBrandCardView
import com.rusmotrim.app.ui.theme.LocalIsDesktopApp
import com.rusmotrim.app.ui.theme.LocalIsTvInterface
import com.rusmotrim.app.ui.theme.SmotrimCardBorder
import com.rusmotrim.app.ui.theme.SmotrimCyan
import com.rusmotrim.app.ui.theme.SmotrimGold
import com.rusmotrim.app.ui.theme.SmotrimSurfaceDark
import com.rusmotrim.app.ui.theme.tvCardFocus
import com.rusmotrim.app.ui.theme.tvFocusHighlight
import com.rusmotrim.app.ui.theme.tvNoSelfFocus
import kotlinx.coroutines.launch

@Composable
fun HomeShowcaseScreen(
    state: HomeUiState,
    watchHistory: List<WatchProgressRecord>,
    favoriteKeys: Set<String>,
    imageLoader: ImageLoader,
    onRefresh: () -> Unit,
    onOpenGlobalSearch: () -> Unit,
    onOpenChannel: (SmotrimChannelCard) -> Unit,
    onOpenBrand: (SmotrimBrandCard) -> Unit,
    onToggleFavoriteBrand: (SmotrimBrandCard) -> Unit,
    onOpenCategoryInCatalog: (SmotrimBrandCategory) -> Unit,
    onResumeHistory: (WatchProgressRecord) -> Unit,
) {
    val isTv = LocalIsTvInterface.current
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isCompactPhone = maxWidth < 600.dp
        val isCompactTvViewport = isTv || (maxWidth >= 720.dp && maxHeight < 660.dp)
        val cardWidth = when {
            isCompactPhone -> 210.dp
            isCompactTvViewport -> 214.dp
            else -> 252.dp
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize().tvNoSelfFocus(),
            contentPadding = PaddingValues(
                horizontal = if (isCompactPhone) 12.dp else 16.dp,
                vertical = if (isCompactTvViewport) 8.dp else 12.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(if (isCompactTvViewport) 14.dp else 18.dp),
        ) {
            // Hero Quick Bar: Search across all Smotrim + Quick Live Channels
            item(key = "hero_quick_bar") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .tvFocusHighlight(RoundedCornerShape(12.dp))
                                .clickable(onClick = onOpenGlobalSearch),
                            shape = RoundedCornerShape(12.dp),
                            color = SmotrimSurfaceDark,
                            border = BorderStroke(1.dp, SmotrimCardBorder),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(Icons.Filled.Search, contentDescription = null, tint = SmotrimCyan)
                                Text(
                                    text = "Поиск по всей платформе «Смотрим»…",
                                    color = Color(0xFF9AB0CF),
                                    fontSize = 13.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        IconButton(
                            onClick = onRefresh,
                            modifier = Modifier.tvFocusHighlight(RoundedCornerShape(10.dp)),
                        ) {
                            Icon(Icons.Filled.Refresh, contentDescription = "Обновить")
                        }
                    }

                    // Quick Live Channels strip (Россия К, Россия 1, Россия 24, Смотрим 100% Классика, Радио Культура, Маяк)
                    LazyRow(
                        modifier = Modifier.fillMaxWidth().tvNoSelfFocus(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        val quickChannels = SmotrimPlatformRepository.BUILTIN_CHANNELS.take(12)
                        items(quickChannels, key = { "qch_${it.channelId}" }) { ch ->
                            Surface(
                                modifier = Modifier
                                    .tvFocusHighlight(RoundedCornerShape(10.dp))
                                    .clickable { onOpenChannel(ch) },
                                shape = RoundedCornerShape(10.dp),
                                color = SmotrimSurfaceDark,
                                border = BorderStroke(1.dp, SmotrimCardBorder),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        imageVector = if (ch.isRadio) Icons.Filled.Radio else Icons.Filled.LiveTv,
                                        contentDescription = null,
                                        tint = if (ch.isRadio) SmotrimGold else SmotrimCyan,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(ch.title, fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp)
                                }
                            }
                        }
                    }
                }
            }

            // Continue Watching shelf
            if (watchHistory.isNotEmpty()) {
                item(key = "continue_watching_shelf") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Продолжить просмотр и прослушивание", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        LazyRow(
                            modifier = Modifier.fillMaxWidth().tvNoSelfFocus(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(watchHistory.take(16), key = { "wh_${it.workId}" }) { rec ->
                                Surface(
                                    modifier = Modifier
                                        .width(220.dp)
                                        .tvCardFocus(RoundedCornerShape(12.dp))
                                        .clickable { onResumeHistory(rec) },
                                    shape = RoundedCornerShape(12.dp),
                                    color = SmotrimSurfaceDark,
                                    border = BorderStroke(1.dp, SmotrimCardBorder),
                                ) {
                                    Column {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .aspectRatio(16f / 9f),
                                        ) {
                                            SmotrimAsyncImage(
                                                url = rec.posterUrl,
                                                imageLoader = imageLoader,
                                                contentDescription = rec.title,
                                                fallbackTitle = rec.title,
                                                modifier = Modifier.fillMaxSize(),
                                            )
                                            Surface(
                                                color = Color(0xAA000000),
                                                shape = RoundedCornerShape(20.dp),
                                                modifier = Modifier.align(Alignment.Center),
                                            ) {
                                                Icon(
                                                    Icons.Filled.PlayArrow,
                                                    contentDescription = null,
                                                    tint = Color.White,
                                                    modifier = Modifier.padding(6.dp).size(22.dp),
                                                )
                                            }
                                            if (rec.progressFraction > 0.01f) {
                                                LinearProgressIndicator(
                                                    progress = { rec.progressFraction },
                                                    color = SmotrimGold,
                                                    trackColor = Color(0x66000000),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(3.5.dp)
                                                        .align(Alignment.BottomCenter),
                                                )
                                            }
                                        }
                                        Column(modifier = Modifier.padding(8.dp)) {
                                            Text(
                                                text = rec.title,
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 12.5.sp,
                                                maxLines = 2,
                                                minLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (state.isLoading && state.shelves.isEmpty()) {
                item(key = "loading_home") {
                    Box(modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = SmotrimCyan)
                    }
                }
            } else if (state.errorMessage.isNotBlank() && state.shelves.isEmpty()) {
                item(key = "err_home") {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(state.errorMessage, color = Color(0xFFFF8A80))
                        Button(onClick = onRefresh) { Text("Повторить загрузку") }
                    }
                }
            }

            // Platform Shelves
            items(state.shelves, key = { it.id }) { shelf ->
                val isDesktop = LocalIsDesktopApp.current
                val rowState = rememberLazyListState()
                val scope = rememberCoroutineScope()
                val canScrollLeft by remember { derivedStateOf { rowState.firstVisibleItemIndex > 0 || rowState.firstVisibleItemScrollOffset > 0 } }
                val canScrollRight by remember { derivedStateOf { rowState.canScrollForward } }
                val canExpand = shelf.category != SmotrimBrandCategory.ALL

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .then(
                                    if (canExpand) {
                                        Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .tvFocusHighlight(RoundedCornerShape(10.dp))
                                            .clickable { onOpenCategoryInCatalog(shelf.category) }
                                            .padding(horizontal = 6.dp, vertical = 3.dp)
                                    } else {
                                        Modifier
                                    },
                                ),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(shelf.title, fontWeight = FontWeight.Bold, fontSize = 16.5.sp)
                                if (canExpand) {
                                    Text("›", fontWeight = FontWeight.ExtraBold, fontSize = 19.sp, color = SmotrimCyan)
                                }
                            }
                            if (shelf.subtitle.isNotBlank()) {
                                Text(shelf.subtitle, color = Color(0xFF8EA0BC), fontSize = 11.5.sp)
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            if (isDesktop && !isTv) {
                                IconButton(
                                    onClick = {
                                        scope.launch {
                                            rowState.animateScrollToItem((rowState.firstVisibleItemIndex - 3).coerceAtLeast(0))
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
                                            rowState.animateScrollToItem(
                                                (rowState.firstVisibleItemIndex + 3).coerceAtMost((shelf.brands.size - 1).coerceAtLeast(0)),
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
                            if (canExpand) {
                                TextButton(
                                    onClick = { onOpenCategoryInCatalog(shelf.category) },
                                    modifier = Modifier.tvFocusHighlight(RoundedCornerShape(10.dp)),
                                ) {
                                    Text("Все ›", color = SmotrimCyan)
                                }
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
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CatalogRubricsScreen(
    state: CatalogUiState,
    favoriteKeys: Set<String>,
    imageLoader: ImageLoader,
    onSelectCategory: (SmotrimBrandCategory) -> Unit,
    onLoadMore: () -> Unit,
    onOpenBrand: (SmotrimBrandCard) -> Unit,
    onToggleFavoriteBrand: (SmotrimBrandCard) -> Unit,
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isCompactPhone = maxWidth < 600.dp
        val gridCols = when {
            maxWidth < 600.dp -> 2
            maxWidth < 900.dp -> 3
            else -> 4
        }
        val pad = if (isCompactPhone) 12.dp else 16.dp

        LazyVerticalGrid(
            columns = GridCells.Fixed(gridCols),
            modifier = Modifier.fillMaxSize().tvNoSelfFocus(),
            contentPadding = PaddingValues(
                start = pad,
                end = pad,
                top = 8.dp,
                bottom = 24.dp,
            ),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(key = "catalog_rubric_chips", span = { GridItemSpan(maxLineSpan) }) {
                if (isCompactPhone) {
                    LazyRow(
                        modifier = Modifier.fillMaxWidth().tvNoSelfFocus(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(SmotrimBrandCategory.entries, key = { it.name }) { cat ->
                            FilterChip(
                                selected = state.selectedCategory == cat,
                                onClick = { onSelectCategory(cat) },
                                label = { Text(cat.shortRu, fontSize = 12.5.sp) },
                                modifier = Modifier.tvFocusHighlight(RoundedCornerShape(10.dp)),
                            )
                        }
                    }
                } else {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        SmotrimBrandCategory.entries.forEach { cat ->
                            FilterChip(
                                selected = state.selectedCategory == cat,
                                onClick = { onSelectCategory(cat) },
                                label = { Text(cat.shortRu, fontSize = 12.5.sp) },
                                modifier = Modifier.tvFocusHighlight(RoundedCornerShape(10.dp)),
                            )
                        }
                    }
                }
            }

            item(key = "catalog_rubric_header", span = { GridItemSpan(maxLineSpan) }) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = state.selectedCategory.titleRu,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                    )
                    if (state.totalCount > 0) {
                        Text(
                            text = "Проектов: ${state.totalCount}",
                            fontSize = 12.sp,
                            color = Color(0xFF8EA0BC),
                        )
                    }
                }
            }

            when {
                state.isLoading && state.brands.isEmpty() -> {
                    item(key = "catalog_loading", span = { GridItemSpan(maxLineSpan) }) {
                        Box(modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = SmotrimCyan)
                        }
                    }
                }
                state.errorMessage.isNotBlank() && state.brands.isEmpty() -> {
                    item(key = "catalog_error", span = { GridItemSpan(maxLineSpan) }) {
                        Box(modifier = Modifier.fillMaxWidth().padding(vertical = 36.dp), contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(state.errorMessage, color = Color(0xFFFF8A80))
                                OutlinedButton(onClick = { onSelectCategory(state.selectedCategory) }) {
                                    Text("Повторить")
                                }
                            }
                        }
                    }
                }
                else -> {
                    itemsIndexed(state.brands, key = { _, b -> b.brandId }) { idx, brand ->
                        if (idx >= state.brands.size - 8 && state.hasMorePages && !state.isLoadingMore) {
                            LaunchedEffect(state.brands.size) { onLoadMore() }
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
                        item(key = "catalog_loading_more", span = { GridItemSpan(maxLineSpan) }) {
                            Box(modifier = Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(modifier = Modifier.size(28.dp), color = SmotrimCyan)
                            }
                        }
                    }
                }
            }
        }
    }
}
