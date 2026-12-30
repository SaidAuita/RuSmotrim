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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.rusmotrim.app.BuildConfig
import com.rusmotrim.app.data.download.PlatformStorageBridge
import com.rusmotrim.app.data.model.FavoriteKind
import com.rusmotrim.app.data.model.FavoriteRecord
import com.rusmotrim.app.data.model.LocalDownloadRecord
import com.rusmotrim.app.data.model.LocalDownloadStatus
import com.rusmotrim.app.data.model.PlayerPreferenceMode
import com.rusmotrim.app.data.model.PreferredQuality
import com.rusmotrim.app.data.model.SmotrimBrandCard
import com.rusmotrim.app.data.model.SmotrimPersonCard
import com.rusmotrim.app.data.model.TvUiMode
import com.rusmotrim.app.data.model.WatchProgressRecord
import com.rusmotrim.app.data.model.WatchlistRecord
import com.rusmotrim.app.data.settings.SmotrimSettings
import com.rusmotrim.app.ui.components.SmotrimAsyncImage
import com.rusmotrim.app.ui.theme.LocalIsDesktopApp
import com.rusmotrim.app.ui.theme.SmotrimArchiveGreen
import com.rusmotrim.app.ui.theme.SmotrimCardBorder
import com.rusmotrim.app.ui.theme.SmotrimCyan
import com.rusmotrim.app.ui.theme.SmotrimGold
import com.rusmotrim.app.ui.theme.SmotrimSurfaceDark
import com.rusmotrim.app.ui.theme.formatBytesRu
import com.rusmotrim.app.ui.theme.tvFocusHighlight
import com.rusmotrim.app.ui.theme.tvNoSelfFocus
import com.rusmotrim.app.ui.theme.tvRowContainerHighlight

enum class ShelfSubTab(val titleRu: String) {
    FAVORITES("Избранное"),
    WATCHLIST("Позже"),
}

@Composable
fun LocalDownloadsScreen(
    downloads: List<LocalDownloadRecord>,
    downloadFolderLabel: String,
    imageLoader: ImageLoader,
    onPickDownloadFolder: (() -> Unit)?,
    onPlayDownload: (LocalDownloadRecord) -> Unit,
    onPauseDownload: (String) -> Unit,
    onResumeDownload: (String) -> Unit,
    onDeleteDownload: (String) -> Unit,
) {
    val isDesktop = LocalIsDesktopApp.current

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isCompactPhone = maxWidth < 600.dp
        val pad = if (isCompactPhone) 12.dp else 18.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = pad, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = SmotrimSurfaceDark,
                border = BorderStroke(1.dp, SmotrimCardBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(Icons.Filled.FolderOpen, contentDescription = null, tint = SmotrimCyan)
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Папка сохранения передач на локальном носителе", fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp)
                        Text(downloadFolderLabel, color = Color(0xFF9EB1CE), fontSize = 11.5.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                    if (onPickDownloadFolder != null) {
                        OutlinedButton(
                            onClick = onPickDownloadFolder,
                            modifier = Modifier.tvFocusHighlight(RoundedCornerShape(10.dp)),
                        ) {
                            Text("Папка…", fontSize = 12.sp)
                        }
                    }
                }
            }

            if (downloads.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = "Сохранённых передач на носителе пока нет.\nНажмите «На носитель» у любого выпуска в Поиске, Эфире, Истории или Карточке передачи.",
                        color = Color(0xFF8EA0BC),
                        fontSize = 13.5.sp,
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().tvNoSelfFocus(),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(downloads, key = { it.downloadId }) { rec ->
                        DownloadRecordCard(
                            record = rec,
                            isDesktop = isDesktop,
                            imageLoader = imageLoader,
                            onPlay = { onPlayDownload(rec) },
                            onPause = { onPauseDownload(rec.downloadId) },
                            onResume = { onResumeDownload(rec.downloadId) },
                            onDelete = { onDeleteDownload(rec.downloadId) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MyShelfFavoritesScreen(
    initialTab: ShelfSubTab = ShelfSubTab.FAVORITES,
    favorites: List<FavoriteRecord>,
    watchlist: List<WatchlistRecord>,
    imageLoader: ImageLoader,
    onOpenFavorite: (FavoriteRecord) -> Unit,
    onRemoveFavorite: (FavoriteRecord) -> Unit,
    onPlayWatchlist: (WatchlistRecord) -> Unit,
    onRemoveWatchlist: (WatchlistRecord) -> Unit,
) {
    var activeTab by remember(initialTab) { mutableStateOf(initialTab) }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isCompactPhone = maxWidth < 600.dp
        val pad = if (isCompactPhone) 12.dp else 18.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = pad, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ShelfSubTab.entries.forEach { tab ->
                    val count = when (tab) {
                        ShelfSubTab.FAVORITES -> favorites.size
                        ShelfSubTab.WATCHLIST -> watchlist.size
                    }
                    FilterChip(
                        selected = activeTab == tab,
                        onClick = { activeTab = tab },
                        label = {
                            Text(
                                text = if (count > 0) "${tab.titleRu} ($count)" else tab.titleRu,
                                fontSize = 12.5.sp,
                            )
                        },
                        modifier = Modifier.tvFocusHighlight(RoundedCornerShape(10.dp)),
                    )
                }
            }

            when (activeTab) {
                ShelfSubTab.FAVORITES -> {
                    if (favorites.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("Список избранных фильмов, передач, каналов и персон пуст", color = Color(0xFF8EA0BC))
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize().tvNoSelfFocus(),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            items(favorites, key = { it.key }) { fav ->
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
                                                .clickable { onOpenFavorite(fav) },
                                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            SmotrimAsyncImage(
                                                url = fav.imageUrl,
                                                imageLoader = imageLoader,
                                                contentDescription = fav.title,
                                                fallbackTitle = fav.title,
                                                modifier = Modifier.width(110.dp).aspectRatio(16f / 9f).clip(RoundedCornerShape(8.dp)),
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                val kindBadge = when (fav.kind) {
                                                    FavoriteKind.BRAND -> if (fav.isAudio) "Аудиопроект" else "Проект"
                                                    FavoriteKind.CHANNEL -> if (fav.isAudio) "Радио" else "Телеканал"
                                                    FavoriteKind.PERSON -> "Персона"
                                                }
                                                Text(kindBadge, color = SmotrimCyan, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                                Text(fav.title, fontWeight = FontWeight.Bold, fontSize = 14.5.sp, maxLines = 2)
                                                if (fav.subtitle.isNotBlank()) {
                                                    Text(fav.subtitle, color = Color(0xFF8EA0BC), fontSize = 12.sp)
                                                }
                                            }
                                        }
                                        IconButton(onClick = { onRemoveFavorite(fav) }, modifier = Modifier.tvFocusHighlight(RoundedCornerShape(8.dp))) {
                                            Icon(Icons.Filled.Delete, contentDescription = "Удалить", tint = Color(0xFF9EB1CE))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                ShelfSubTab.WATCHLIST -> {
                    if (watchlist.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("Список «Позже» пуст", color = Color(0xFF8EA0BC))
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize().tvNoSelfFocus(),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            items(watchlist, key = { it.workId }) { wl ->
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
                                                .clickable { onPlayWatchlist(wl) },
                                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            SmotrimAsyncImage(
                                                url = wl.imageUrl,
                                                imageLoader = imageLoader,
                                                contentDescription = wl.title,
                                                fallbackTitle = wl.title,
                                                modifier = Modifier.width(120.dp).aspectRatio(16f / 9f).clip(RoundedCornerShape(8.dp)),
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(wl.title, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, maxLines = 2)
                                                if (wl.subtitle.isNotBlank()) {
                                                    Text(wl.subtitle, color = Color(0xFF8EA0BC), fontSize = 12.sp)
                                                }
                                            }
                                        }
                                        IconButton(onClick = { onRemoveWatchlist(wl) }, modifier = Modifier.tvFocusHighlight(RoundedCornerShape(8.dp))) {
                                            Icon(Icons.Filled.Delete, contentDescription = "Убрать", tint = Color(0xFF9EB1CE))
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
}

@Composable
private fun DownloadRecordCard(
    record: LocalDownloadRecord,
    isDesktop: Boolean,
    imageLoader: ImageLoader,
    onPlay: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onDelete: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .tvRowContainerHighlight(RoundedCornerShape(12.dp)),
        shape = RoundedCornerShape(12.dp),
        color = SmotrimSurfaceDark,
        border = BorderStroke(
            1.dp,
            when (record.status) {
                LocalDownloadStatus.COMPLETED -> SmotrimArchiveGreen
                LocalDownloadStatus.DOWNLOADING -> SmotrimCyan
                LocalDownloadStatus.FAILED -> Color(0xFFE57373)
                else -> SmotrimCardBorder
            },
        ),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SmotrimAsyncImage(
                    url = record.imageUrl,
                    imageLoader = imageLoader,
                    contentDescription = record.displayTitle,
                    fallbackTitle = record.qualityLabel,
                    modifier = Modifier.width(120.dp).aspectRatio(16f / 9f).clip(RoundedCornerShape(8.dp)),
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(record.displayTitle, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    val statusColor = when (record.status) {
                        LocalDownloadStatus.COMPLETED -> SmotrimArchiveGreen
                        LocalDownloadStatus.DOWNLOADING -> SmotrimCyan
                        LocalDownloadStatus.FAILED -> Color(0xFFFF8A80)
                        else -> SmotrimGold
                    }
                    val sizeInfo = if (record.totalBytes > 0L) {
                        if (record.status == LocalDownloadStatus.COMPLETED) {
                            formatBytesRu(record.totalBytes)
                        } else {
                            "${formatBytesRu(record.downloadedBytes)} / ${formatBytesRu(record.totalBytes)}"
                        }
                    } else if (record.downloadedBytes > 0L) {
                        formatBytesRu(record.downloadedBytes)
                    } else {
                        ""
                    }
                    val speedInfo = if (record.status == LocalDownloadStatus.DOWNLOADING && record.speedBytesPerSec > 0L) {
                        " • ${formatBytesRu(record.speedBytesPerSec)}/с"
                    } else {
                        ""
                    }
                    Text(
                        text = "${record.status.labelRu} • ${record.qualityLabel}" +
                            (if (sizeInfo.isNotBlank()) " • $sizeInfo" else "") + speedInfo,
                        color = statusColor,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                    )
                    if (record.errorMessage.isNotBlank()) {
                        Text(record.errorMessage, color = Color(0xFFFF8A80), fontSize = 11.5.sp, maxLines = 1)
                    }
                }
            }

            if (record.status == LocalDownloadStatus.DOWNLOADING || record.status == LocalDownloadStatus.PAUSED || record.status == LocalDownloadStatus.QUEUED) {
                LinearProgressIndicator(
                    progress = { record.progressFraction },
                    color = if (record.status == LocalDownloadStatus.DOWNLOADING) SmotrimCyan else SmotrimGold,
                    trackColor = Color(0xFF23324A),
                    modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp)),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                when (record.status) {
                    LocalDownloadStatus.COMPLETED -> {
                        Button(onClick = onPlay, modifier = Modifier.tvFocusHighlight(RoundedCornerShape(20.dp))) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Смотреть с носителя")
                        }
                        if (isDesktop && record.filePath.isNotBlank()) {
                            OutlinedButton(
                                onClick = { PlatformStorageBridge.openContainingFolderIfSupported(record.filePath) },
                                modifier = Modifier.tvFocusHighlight(RoundedCornerShape(20.dp)),
                            ) {
                                Icon(Icons.Filled.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Показать файл")
                            }
                        }
                    }
                    LocalDownloadStatus.DOWNLOADING, LocalDownloadStatus.QUEUED -> {
                        OutlinedButton(onClick = onPause, modifier = Modifier.tvFocusHighlight(RoundedCornerShape(20.dp))) {
                            Icon(Icons.Filled.Pause, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Пауза")
                        }
                    }
                    LocalDownloadStatus.PAUSED, LocalDownloadStatus.FAILED -> {
                        Button(onClick = onResume, modifier = Modifier.tvFocusHighlight(RoundedCornerShape(20.dp))) {
                            Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Докачать")
                        }
                    }
                }
                Spacer(Modifier.weight(1f))
                IconButton(onClick = onDelete, modifier = Modifier.tvFocusHighlight(RoundedCornerShape(10.dp))) {
                    Icon(Icons.Filled.Delete, contentDescription = "Удалить с носителя", tint = Color(0xFFFF8A80))
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SmotrimSettingsScreen(
    settings: SmotrimSettings,
    downloadFolderLabel: String,
    isDiscoveringDune: Boolean,
    onToggleHideRegional: (Boolean) -> Unit,
    onSelectTvUiMode: (TvUiMode) -> Unit,
    onSelectPlayerMode: (PlayerPreferenceMode) -> Unit,
    onSelectStreamQuality: (PreferredQuality) -> Unit,
    onSelectDownloadQuality: (PreferredQuality) -> Unit,
    onToggleOrganizeDownloadsByBrand: (Boolean) -> Unit,
    onPickDownloadFolder: (() -> Unit)?,
    onSetCustomDownloadPath: (String) -> Unit,
    onResetDownloadFolder: () -> Unit,
    onDiscoverDune: () -> Unit,
    onAddManualDune: (name: String, host: String) -> Unit,
    onRemoveDune: (String) -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
) {
    var showAddDuneDialog by remember { mutableStateOf(false) }
    var showManualPathDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().tvNoSelfFocus(),
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item(key = "app_header") {
            Text(
                text = "RuSmotrim v${BuildConfig.VERSION_NAME} • Платформа «Смотрим» (ВГТРК)",
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp,
                color = SmotrimCyan,
            )
        }

        // 1. Regional Content Filter (Requested explicitly by User!)
        item(key = "regional_filter_card") {
            SettingsCard(title = "Охват поиска и фильтрация регионов ГТРК") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .tvFocusHighlight(RoundedCornerShape(10.dp))
                        .clickable { onToggleHideRegional(!settings.hideRegionalContent) }
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(
                            text = "Скрывать региональные каналы, выпуски и сюжеты ГТРК",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.5.sp,
                        )
                        Text(
                            text = "Оставляет в глобальном поиске, витринах и эфире федеральные проекты («Россия К», «Россия 1», «Россия 24», «Смотрим 100%», федеральное радио и кинофонд). При выключении открывает доступ ко всем региональным филиалам ГТРК.",
                            color = Color(0xFF9EB1CE),
                            fontSize = 12.sp,
                        )
                    }
                    Switch(
                        checked = settings.hideRegionalContent,
                        onCheckedChange = onToggleHideRegional,
                    )
                }
            }
        }

        // 2. Local Storage Downloads ("Сохранение передач на локальный носитель")
        item(key = "downloads_storage_card") {
            SettingsCard(title = "Сохранение передач на локальный носитель") {
                Text("Текущая папка сохранения:", fontSize = 12.sp, color = Color(0xFF9EB1CE))
                Text(downloadFolderLabel, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp, color = SmotrimCyan)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (onPickDownloadFolder != null) {
                        Button(
                            onClick = onPickDownloadFolder,
                            modifier = Modifier.tvFocusHighlight(RoundedCornerShape(10.dp)),
                        ) {
                            Text("Выбрать папку на носителе…")
                        }
                    }
                    OutlinedButton(
                        onClick = { showManualPathDialog = true },
                        modifier = Modifier.tvFocusHighlight(RoundedCornerShape(10.dp)),
                    ) {
                        Text("Указать путь вручную")
                    }
                    if (settings.customDownloadDirectoryPath.isNotBlank() || settings.customDownloadTreeUri.isNotBlank()) {
                        TextButton(
                            onClick = onResetDownloadFolder,
                            modifier = Modifier.tvFocusHighlight(RoundedCornerShape(10.dp)),
                        ) {
                            Text("Сбросить по умолчанию")
                        }
                    }
                }

                Spacer(Modifier.height(6.dp))
                Text("Качество сохранения по умолчанию:", fontSize = 12.5.sp, color = Color(0xFFB3C0D6))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PreferredQuality.entries.forEach { q ->
                        FilterChip(
                            selected = settings.preferredDownloadQuality == q,
                            onClick = { onSelectDownloadQuality(q) },
                            label = { Text(q.labelRu, fontSize = 12.sp) },
                            modifier = Modifier.tvFocusHighlight(RoundedCornerShape(10.dp)),
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .tvFocusHighlight(RoundedCornerShape(10.dp))
                        .clickable { onToggleOrganizeDownloadsByBrand(!settings.organizeDownloadsByBrandFolder) }
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Раскладывать файлы по подпапкам передач и сериалов", fontSize = 13.5.sp, modifier = Modifier.weight(1f))
                    Switch(
                        checked = settings.organizeDownloadsByBrandFolder,
                        onCheckedChange = onToggleOrganizeDownloadsByBrand,
                    )
                }
            }
        }

        // 3. Interface & Video Player
        item(key = "ui_and_player_card") {
            SettingsCard(title = "Интерфейс и видеоплеер") {
                Text("Режим интерфейса:", fontSize = 12.5.sp, color = Color(0xFFB3C0D6))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TvUiMode.entries.forEach { mode ->
                        FilterChip(
                            selected = settings.tvUiMode == mode,
                            onClick = { onSelectTvUiMode(mode) },
                            label = { Text(mode.labelRu, fontSize = 12.sp) },
                            modifier = Modifier.tvFocusHighlight(RoundedCornerShape(10.dp)),
                        )
                    }
                }

                Spacer(Modifier.height(6.dp))
                Text("Плеер для воспроизведения:", fontSize = 12.5.sp, color = Color(0xFFB3C0D6))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PlayerPreferenceMode.entries.forEach { pm ->
                        FilterChip(
                            selected = settings.playerMode == pm,
                            onClick = { onSelectPlayerMode(pm) },
                            label = { Text(pm.labelRu, fontSize = 12.sp) },
                            modifier = Modifier.tvFocusHighlight(RoundedCornerShape(10.dp)),
                        )
                    }
                }

                Spacer(Modifier.height(6.dp))
                Text("Предпочитаемое качество онлайн-потока:", fontSize = 12.5.sp, color = Color(0xFFB3C0D6))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PreferredQuality.entries.forEach { q ->
                        FilterChip(
                            selected = settings.preferredStreamQuality == q,
                            onClick = { onSelectStreamQuality(q) },
                            label = { Text(q.labelRu, fontSize = 12.sp) },
                            modifier = Modifier.tvFocusHighlight(RoundedCornerShape(10.dp)),
                        )
                    }
                }
            }
        }

        // 4. Dune HD Integration
        item(key = "dune_hd_card") {
            SettingsCard(title = "Медиаплееры Dune HD в локальной сети") {
                if (settings.dunePlayers.isEmpty()) {
                    Text("Приставки Dune HD ещё не добавлены.", color = Color(0xFF9EB1CE), fontSize = 12.5.sp)
                } else {
                    settings.dunePlayers.forEach { d ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("${d.name} (${d.cleanHost()})", fontWeight = FontWeight.SemiBold)
                            IconButton(onClick = { onRemoveDune(d.id) }) {
                                Icon(Icons.Filled.Delete, contentDescription = "Удалить", tint = Color(0xFFFF8A80))
                            }
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onDiscoverDune,
                        enabled = !isDiscoveringDune,
                        modifier = Modifier.tvFocusHighlight(RoundedCornerShape(10.dp)),
                    ) {
                        Text(if (isDiscoveringDune) "Поиск в сети…" else "Автопоиск Dune HD")
                    }
                    OutlinedButton(
                        onClick = { showAddDuneDialog = true },
                        modifier = Modifier.tvFocusHighlight(RoundedCornerShape(10.dp)),
                    ) {
                        Text("Добавить по IP")
                    }
                }
            }
        }

        // 5. Profile Backup
        item(key = "backup_card") {
            SettingsCard(title = "Резервная копия профиля (Избранное, История, Настройки)") {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick = onExportBackup, modifier = Modifier.tvFocusHighlight(RoundedCornerShape(10.dp))) {
                        Text("Экспорт в JSON")
                    }
                    OutlinedButton(onClick = onImportBackup, modifier = Modifier.tvFocusHighlight(RoundedCornerShape(10.dp))) {
                        Text("Импорт из JSON")
                    }
                }
            }
        }
    }

    if (showAddDuneDialog) {
        var name by remember { mutableStateOf("Dune HD") }
        var host by remember { mutableStateOf("192.168.1.") }
        AlertDialog(
            onDismissRequest = { showAddDuneDialog = false },
            title = { Text("Добавить Dune HD по IP-адресу") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Название") }, singleLine = true)
                    OutlinedTextField(value = host, onValueChange = { host = it }, label = { Text("IP-адрес (например 192.168.1.29)") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    onAddManualDune(name, host)
                    showAddDuneDialog = false
                }) { Text("Сохранить") }
            },
            dismissButton = {
                OutlinedButton(onClick = { showAddDuneDialog = false }) { Text("Отмена") }
            },
        )
    }

    if (showManualPathDialog) {
        var pathDraft by remember { mutableStateOf(settings.customDownloadDirectoryPath.ifBlank { downloadFolderLabel }) }
        AlertDialog(
            onDismissRequest = { showManualPathDialog = false },
            title = { Text("Путь к папке сохранения на носителе") },
            text = {
                OutlinedTextField(
                    value = pathDraft,
                    onValueChange = { pathDraft = it },
                    label = { Text("Путь на диске / накопителе") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(onClick = {
                    onSetCustomDownloadPath(pathDraft)
                    showManualPathDialog = false
                }) { Text("Применить") }
            },
            dismissButton = {
                OutlinedButton(onClick = { showManualPathDialog = false }) { Text("Отмена") }
            },
        )
    }
}

@Composable
private fun SettingsCard(
    title: String,
    content: @Composable () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = SmotrimSurfaceDark,
        border = BorderStroke(1.dp, SmotrimCardBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(title, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = SmotrimGold)
            content()
        }
    }
}
