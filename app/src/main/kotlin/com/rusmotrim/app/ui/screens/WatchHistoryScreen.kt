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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import com.rusmotrim.app.data.model.LocalDownloadRecord
import com.rusmotrim.app.data.model.WatchProgressRecord
import com.rusmotrim.app.ui.components.DownloadActionChip
import com.rusmotrim.app.ui.components.SmotrimAsyncImage
import com.rusmotrim.app.ui.theme.LocalIsTvInterface
import com.rusmotrim.app.ui.theme.SmotrimArchiveGreen
import com.rusmotrim.app.ui.theme.SmotrimCardBorder
import com.rusmotrim.app.ui.theme.SmotrimCyan
import com.rusmotrim.app.ui.theme.SmotrimGold
import com.rusmotrim.app.ui.theme.SmotrimSurfaceDark
import com.rusmotrim.app.ui.theme.TvSafeSearchField
import com.rusmotrim.app.ui.theme.formatDurationSecRu
import com.rusmotrim.app.ui.theme.tvFocusHighlight
import com.rusmotrim.app.ui.theme.tvNoSelfFocus
import com.rusmotrim.app.ui.theme.tvRowContainerHighlight
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters

enum class WatchHistoryStatusFilter(val titleRu: String) {
    ALL("Все"),
    IN_PROGRESS("Не досмотрено"),
    COMPLETED("Досмотрено ✓"),
    VIDEO_ONLY("Видео"),
    AUDIO_ONLY("Аудио / Радио"),
}

sealed interface WatchHistoryPeriodChip {
    val key: String
    val labelRu: String

    data object AllTime : WatchHistoryPeriodChip {
        override val key: String = "all"
        override val labelRu: String = "Всё время"
    }

    data object Today : WatchHistoryPeriodChip {
        override val key: String = "today"
        override val labelRu: String = "Сегодня"
    }

    data object ThisWeek : WatchHistoryPeriodChip {
        override val key: String = "week"
        override val labelRu: String = "На этой неделе"
    }

    data class ThisMonth(val ym: YearMonth, override val labelRu: String) : WatchHistoryPeriodChip {
        override val key: String = "this_month"
    }

    data class LastMonth(val ym: YearMonth, override val labelRu: String) : WatchHistoryPeriodChip {
        override val key: String = "last_month"
    }

    data class ArchiveMonth(val ym: YearMonth, override val labelRu: String) : WatchHistoryPeriodChip {
        override val key: String = "ym:$ym"
    }
}

data class WatchHistorySummaryStats(
    val totalCount: Int,
    val watchedTotalMinutes: Int,
    val videoCount: Int,
    val audioCount: Int,
    val completedCount: Int,
    val inProgressCount: Int,
) {
    val formattedTotalTimeRu: String
        get() {
            if (watchedTotalMinutes <= 0) return "менее 1 мин"
            val hours = watchedTotalMinutes / 60
            val mins = watchedTotalMinutes % 60
            return when {
                hours > 0 && mins > 0 -> "$hours ч $mins мин"
                hours > 0 -> "$hours ч"
                else -> "$mins мин"
            }
        }
}

internal object WatchHistoryTimeGrouping {
    private val HM_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")
    private val DAY_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("dd")

    private val MONTH_NOMINATIVE = arrayOf(
        "Январь", "Февраль", "Март", "Апрель", "Май", "Июнь",
        "Июль", "Август", "Сентябрь", "Октябрь", "Ноябрь", "Декабрь",
    )
    private val MONTH_SHORT_GENITIVE = arrayOf(
        "янв", "фев", "мар", "апр", "мая", "июн",
        "июл", "авг", "сен", "окт", "ноя", "дек",
    )

    fun monthTitleRu(ym: YearMonth, currentYear: Int): String {
        val m = MONTH_NOMINATIVE[(ym.monthValue - 1).coerceIn(0, 11)]
        return if (ym.year == currentYear) m else "$m ${ym.year}"
    }

    fun buildPeriodBounds(
        period: WatchHistoryPeriodChip,
        today: LocalDate,
        zoneId: ZoneId,
    ): Pair<Long, Long>? {
        fun startOf(d: LocalDate): Long = d.atStartOfDay(zoneId).toInstant().toEpochMilli()
        return when (period) {
            WatchHistoryPeriodChip.AllTime -> null
            WatchHistoryPeriodChip.Today -> startOf(today) to startOf(today.plusDays(1))
            WatchHistoryPeriodChip.ThisWeek -> {
                val monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                startOf(monday) to startOf(today.plusDays(1))
            }
            is WatchHistoryPeriodChip.ThisMonth ->
                startOf(period.ym.atDay(1)) to startOf(period.ym.plusMonths(1).atDay(1))
            is WatchHistoryPeriodChip.LastMonth ->
                startOf(period.ym.atDay(1)) to startOf(period.ym.plusMonths(1).atDay(1))
            is WatchHistoryPeriodChip.ArchiveMonth ->
                startOf(period.ym.atDay(1)) to startOf(period.ym.plusMonths(1).atDay(1))
        }
    }

    fun buildAvailablePeriodChips(
        records: List<WatchProgressRecord>,
        today: LocalDate,
        zoneId: ZoneId,
    ): List<Pair<WatchHistoryPeriodChip, Int>> {
        val thisYm = YearMonth.from(today)
        val lastYm = thisYm.minusMonths(1)
        val archiveMonths = records
            .map { YearMonth.from(Instant.ofEpochMilli(it.updatedAtMs).atZone(zoneId)) }
            .filter { it < lastYm }
            .distinct()
            .sortedDescending()

        val baseChips = buildList {
            add(WatchHistoryPeriodChip.AllTime)
            add(WatchHistoryPeriodChip.Today)
            add(WatchHistoryPeriodChip.ThisWeek)
            add(WatchHistoryPeriodChip.ThisMonth(thisYm, "В этом месяце (${MONTH_NOMINATIVE[thisYm.monthValue - 1]})"))
            add(WatchHistoryPeriodChip.LastMonth(lastYm, "В прошлом месяце (${MONTH_NOMINATIVE[lastYm.monthValue - 1]})"))
            for (ym in archiveMonths) {
                add(WatchHistoryPeriodChip.ArchiveMonth(ym, monthTitleRu(ym, today.year)))
            }
        }

        return baseChips.mapNotNull { chip ->
            val bounds = buildPeriodBounds(chip, today, zoneId)
            val count = if (bounds == null) {
                records.size
            } else {
                records.count { it.updatedAtMs in bounds.first until bounds.second }
            }
            // Always show AllTime, ThisMonth and LastMonth so user sees the core periods; hide empty Today/Week/Archive
            val alwaysKeep = chip is WatchHistoryPeriodChip.AllTime ||
                chip is WatchHistoryPeriodChip.ThisMonth ||
                chip is WatchHistoryPeriodChip.LastMonth
            if (count > 0 || alwaysKeep) chip to count else null
        }
    }

    fun sectionHeaderForTimestamp(
        epochMs: Long,
        today: LocalDate,
        zoneId: ZoneId,
    ): String {
        val dt = Instant.ofEpochMilli(epochMs).atZone(zoneId)
        val date = dt.toLocalDate()
        val thisYm = YearMonth.from(today)
        val lastYm = thisYm.minusMonths(1)
        val monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val ym = YearMonth.from(date)

        return when {
            date == today -> "Сегодня"
            date == today.minusDays(1) -> "Вчера"
            !date.isBefore(monday) && date.isBefore(today.minusDays(1)) -> "Ранее на этой неделе"
            ym == thisYm -> "В этом месяце • ${MONTH_NOMINATIVE[thisYm.monthValue - 1]}"
            ym == lastYm -> "В прошлом месяце • ${MONTH_NOMINATIVE[lastYm.monthValue - 1]}"
            else -> monthTitleRu(ym, today.year)
        }
    }

    fun formatWatchedAtStamp(
        epochMs: Long,
        today: LocalDate,
        zoneId: ZoneId,
    ): String {
        if (epochMs <= 0L) return ""
        val zdt = Instant.ofEpochMilli(epochMs).atZone(zoneId)
        val date = zdt.toLocalDate()
        val hm = zdt.format(HM_FMT)
        return when (date) {
            today -> "Сегодня, $hm"
            today.minusDays(1) -> "Вчера, $hm"
            else -> {
                val dayNum = zdt.format(DAY_FMT).trimStart('0').ifBlank { "1" }
                val mShort = MONTH_SHORT_GENITIVE[(date.monthValue - 1).coerceIn(0, 11)]
                if (date.year == today.year) "$dayNum $mShort, $hm" else "$dayNum $mShort ${date.year}, $hm"
            }
        }
    }

    fun computeStats(records: List<WatchProgressRecord>): WatchHistorySummaryStats {
        val totalWatchedMs = records.sumOf { it.positionMs.coerceAtLeast(0L) }
        val totalMin = ((totalWatchedMs + 30_000L) / 60_000L).toInt()
        val audioCnt = records.count { it.isAudio }
        val videoCnt = records.size - audioCnt
        val completedCnt = records.count { it.isCompleted }
        return WatchHistorySummaryStats(
            totalCount = records.size,
            watchedTotalMinutes = totalMin,
            videoCount = videoCnt,
            audioCount = audioCnt,
            completedCount = completedCnt,
            inProgressCount = records.size - completedCnt,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WatchHistoryScreen(
    watchHistory: List<WatchProgressRecord>,
    downloadsByWorkId: Map<String, LocalDownloadRecord>,
    imageLoader: ImageLoader,
    onResume: (WatchProgressRecord) -> Unit,
    onPlayFromStart: (WatchProgressRecord) -> Unit,
    onOpenBrand: (Int, String, String?) -> Unit,
    onDownloadItem: (WatchProgressRecord) -> Unit,
    onMarkCompleted: (WatchProgressRecord) -> Unit,
    onDeleteItem: (String) -> Unit,
    onDeletePeriodRange: (startMs: Long, endMs: Long, periodTitle: String) -> Unit,
    onDeleteOlderThanThreeMonths: (cutoffMs: Long) -> Unit,
    onClearAllHistory: () -> Unit,
) {
    val zoneId = remember { ZoneId.systemDefault() }
    val today = remember { LocalDate.now(zoneId) }

    var selectedPeriodKey by remember { mutableStateOf(WatchHistoryPeriodChip.AllTime.key) }
    var statusFilter by remember { mutableStateOf(WatchHistoryStatusFilter.ALL) }
    var searchQuery by remember { mutableStateOf("") }
    var showCleanupDialog by remember { mutableStateOf(false) }

    val periodChips = remember(watchHistory, today) {
        WatchHistoryTimeGrouping.buildAvailablePeriodChips(watchHistory, today, zoneId)
    }
    val activePeriod = remember(periodChips, selectedPeriodKey) {
        periodChips.firstOrNull { it.first.key == selectedPeriodKey }?.first ?: WatchHistoryPeriodChip.AllTime
    }
    val activePeriodBounds = remember(activePeriod, today) {
        WatchHistoryTimeGrouping.buildPeriodBounds(activePeriod, today, zoneId)
    }

    val periodRecords = remember(watchHistory, activePeriodBounds) {
        if (activePeriodBounds == null) {
            watchHistory
        } else {
            watchHistory.filter { it.updatedAtMs in activePeriodBounds.first until activePeriodBounds.second }
        }
    }

    val filteredRecords = remember(periodRecords, statusFilter, searchQuery) {
        val tokens = searchQuery.trim().lowercase().split(Regex("\\s+")).filter { it.isNotBlank() }
        periodRecords.filter { rec ->
            val matchStatus = when (statusFilter) {
                WatchHistoryStatusFilter.ALL -> true
                WatchHistoryStatusFilter.IN_PROGRESS -> !rec.isCompleted
                WatchHistoryStatusFilter.COMPLETED -> rec.isCompleted
                WatchHistoryStatusFilter.VIDEO_ONLY -> !rec.isAudio
                WatchHistoryStatusFilter.AUDIO_ONLY -> rec.isAudio
            }
            if (!matchStatus) return@filter false
            if (tokens.isEmpty()) return@filter true
            val hay = "${rec.title} ${rec.subtitle}".lowercase()
            tokens.all { hay.contains(it) }
        }
    }

    val summaryStats = remember(filteredRecords) {
        WatchHistoryTimeGrouping.computeStats(filteredRecords)
    }

    val groupedSections = remember(filteredRecords, today) {
        val linked = LinkedHashMap<String, MutableList<WatchProgressRecord>>()
        for (rec in filteredRecords) {
            val hdr = WatchHistoryTimeGrouping.sectionHeaderForTimestamp(rec.updatedAtMs, today, zoneId)
            linked.getOrPut(hdr) { mutableListOf() }.add(rec)
        }
        linked.entries.map { it.key to it.value.toList() }
    }

    val olderThan3MonthsCutoff = remember(today) {
        today.minusMonths(3).atStartOfDay(zoneId).toInstant().toEpochMilli()
    }
    val olderThan3MonthsCount = remember(watchHistory, olderThan3MonthsCutoff) {
        watchHistory.count { it.updatedAtMs < olderThan3MonthsCutoff }
    }

    val isTv = LocalIsTvInterface.current
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isCompactPhone = maxWidth < 600.dp
        val isCompactTvRow = (isTv && maxWidth >= 700.dp) || (maxWidth >= 720.dp && maxHeight < 660.dp)
        val pad = if (isCompactPhone) 12.dp else 16.dp

        LazyColumn(
            modifier = Modifier.fillMaxSize().tvNoSelfFocus(),
            contentPadding = PaddingValues(
                start = pad,
                end = pad,
                top = 8.dp,
                bottom = 24.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(if (isCompactTvRow) 8.dp else 10.dp),
        ) {
            // 1. Search bar inside Watch History + Cleanup Menu Button
            item(key = "history_search_bar") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TvSafeSearchField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        onSubmit = {},
                        placeholder = "Поиск по вашей истории просмотра…",
                        modifier = Modifier.weight(1f),
                    )
                    if (searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { searchQuery = "" },
                            modifier = Modifier.tvFocusHighlight(RoundedCornerShape(10.dp)),
                        ) {
                            Icon(Icons.Filled.Clear, contentDescription = "Сбросить")
                        }
                    }
                    if (watchHistory.isNotEmpty()) {
                        OutlinedButton(
                            onClick = { showCleanupDialog = true },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            modifier = Modifier.tvFocusHighlight(RoundedCornerShape(12.dp)),
                        ) {
                            Icon(Icons.Filled.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                            if (!isCompactPhone) {
                                Spacer(Modifier.width(6.dp))
                                Text("Очистка…", fontSize = 12.5.sp)
                            }
                        }
                    }
                }
            }

            // 2. Time Period Chips
            item(key = "history_period_chips") {
                LazyRow(
                    modifier = Modifier.fillMaxWidth().tvNoSelfFocus(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(periodChips, key = { it.first.key }) { (chip, count) ->
                        FilterChip(
                            selected = activePeriod.key == chip.key,
                            onClick = { selectedPeriodKey = chip.key },
                            label = {
                                Text(
                                    text = "${chip.labelRu} ($count)",
                                    fontSize = 12.sp,
                                )
                            },
                            modifier = Modifier.tvFocusHighlight(RoundedCornerShape(10.dp)),
                        )
                    }
                }
            }

            // 3. Status & Type Filter Chips
            item(key = "history_status_chips") {
                LazyRow(
                    modifier = Modifier.fillMaxWidth().tvNoSelfFocus(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(WatchHistoryStatusFilter.entries, key = { it.name }) { st ->
                        FilterChip(
                            selected = statusFilter == st,
                            onClick = { statusFilter = st },
                            label = { Text(st.titleRu, fontSize = 12.sp) },
                            modifier = Modifier.tvFocusHighlight(RoundedCornerShape(10.dp)),
                        )
                    }
                }
            }

            // 4. Monthly / Period Summary Journal Card (Variant 2Б)
            if (filteredRecords.isNotEmpty()) {
                item(key = "history_summary_card") {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFF122136),
                        border = BorderStroke(1.dp, SmotrimCardBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        FlowRow(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = "${activePeriod.labelRu}: ${summaryStats.totalCount} вып. • ${summaryStats.formattedTotalTimeRu}",
                                fontWeight = FontWeight.Bold,
                                color = SmotrimCyan,
                                fontSize = 13.sp,
                            )
                            val details = buildList {
                                if (summaryStats.videoCount > 0) add("Видео: ${summaryStats.videoCount}")
                                if (summaryStats.audioCount > 0) add("Аудио: ${summaryStats.audioCount}")
                                if (summaryStats.inProgressCount > 0) add("В процессе: ${summaryStats.inProgressCount}")
                                if (summaryStats.completedCount > 0) add("Досмотрено: ${summaryStats.completedCount}")
                            }.joinToString("  •  ")
                            if (details.isNotBlank()) {
                                Text(
                                    text = details,
                                    color = Color(0xFFAAB9D1),
                                    fontSize = 12.sp,
                                )
                            }
                        }
                    }
                }
            }

            // 5. Chronological List with Period Headers inside unified LazyColumn
            if (watchHistory.isEmpty()) {
                item(key = "history_empty_all") {
                    Box(modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp), contentAlignment = Alignment.Center) {
                        Text(
                            text = "История просмотра пока пуста.\nЗапустите любой фильм, серию, передачу или аудиовыпуск — позиция сохранится автоматически.",
                            color = Color(0xFF8EA0BC),
                            fontSize = 13.5.sp,
                        )
                    }
                }
            } else if (filteredRecords.isEmpty()) {
                item(key = "history_empty_period") {
                    Box(modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "За выбранный период «${activePeriod.labelRu}» записей не найдено",
                                color = Color(0xFF8EA0BC),
                            )
                            if (activePeriod != WatchHistoryPeriodChip.AllTime || statusFilter != WatchHistoryStatusFilter.ALL || searchQuery.isNotBlank()) {
                                OutlinedButton(
                                    onClick = {
                                        selectedPeriodKey = WatchHistoryPeriodChip.AllTime.key
                                        statusFilter = WatchHistoryStatusFilter.ALL
                                        searchQuery = ""
                                    },
                                ) {
                                    Text("Показать всю историю")
                                }
                            }
                        }
                    }
                }
            } else {
                groupedSections.forEach { (sectionTitle, itemsInSection) ->
                    item(key = "hdr_$sectionTitle") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp, bottom = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = sectionTitle,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = SmotrimGold,
                            )
                            Text(
                                text = "(${itemsInSection.size})",
                                fontSize = 12.5.sp,
                                color = Color(0xFF8EA0BC),
                            )
                        }
                    }

                    items(itemsInSection, key = { it.workId }) { rec ->
                        val dateStamp = remember(rec.updatedAtMs, today) {
                            WatchHistoryTimeGrouping.formatWatchedAtStamp(rec.updatedAtMs, today, zoneId)
                        }
                        WatchHistoryItemCard(
                            record = rec,
                            watchedAtStamp = dateStamp,
                            downloadRecord = downloadsByWorkId[rec.workId],
                            isCompactPhone = isCompactPhone,
                            isCompactTvRow = isCompactTvRow,
                            imageLoader = imageLoader,
                            onResume = { onResume(rec) },
                            onPlayFromStart = { onPlayFromStart(rec) },
                            onOpenBrand = rec.brandId?.takeIf { it > 0 }?.let { bid ->
                                { onOpenBrand(bid, rec.subtitle.ifBlank { rec.title }, rec.posterUrl) }
                            },
                            onDownload = { onDownloadItem(rec) },
                            onMarkCompleted = { onMarkCompleted(rec) },
                            onDelete = { onDeleteItem(rec.workId) },
                        )
                    }
                }
            }
        }
    }

    // Selective Cleanup Dialog (Variant 2Б)
    if (showCleanupDialog) {
        AlertDialog(
            onDismissRequest = { showCleanupDialog = false },
            title = { Text("Управление историей просмотра", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Выберите, какие записи удалить из журнала просмотра:",
                        color = Color(0xFFB3C0D6),
                        fontSize = 13.sp,
                    )
                    if (activePeriodBounds != null && periodRecords.isNotEmpty()) {
                        OutlinedButton(
                            onClick = {
                                onDeletePeriodRange(
                                    activePeriodBounds.first,
                                    activePeriodBounds.second,
                                    activePeriod.labelRu,
                                )
                                showCleanupDialog = false
                            },
                            modifier = Modifier.fillMaxWidth().tvFocusHighlight(RoundedCornerShape(10.dp)),
                        ) {
                            Text("Очистить период «${activePeriod.labelRu}» (${periodRecords.size})")
                        }
                    }
                    if (olderThan3MonthsCount > 0) {
                        OutlinedButton(
                            onClick = {
                                onDeleteOlderThanThreeMonths(olderThan3MonthsCutoff)
                                showCleanupDialog = false
                            },
                            modifier = Modifier.fillMaxWidth().tvFocusHighlight(RoundedCornerShape(10.dp)),
                        ) {
                            Text("Удалить записи старше 3 месяцев ($olderThan3MonthsCount)")
                        }
                    }
                    Button(
                        onClick = {
                            onClearAllHistory()
                            showCleanupDialog = false
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF4A1818),
                            contentColor = Color(0xFFFF8A80),
                        ),
                        modifier = Modifier.fillMaxWidth().tvFocusHighlight(RoundedCornerShape(10.dp)),
                    ) {
                        Text("Очистить всю историю целиком (${watchHistory.size})")
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showCleanupDialog = false }) {
                    Text("Отмена")
                }
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WatchHistoryItemCard(
    record: WatchProgressRecord,
    watchedAtStamp: String,
    downloadRecord: LocalDownloadRecord?,
    isCompactPhone: Boolean,
    isCompactTvRow: Boolean,
    imageLoader: ImageLoader,
    onResume: () -> Unit,
    onPlayFromStart: () -> Unit,
    onOpenBrand: (() -> Unit)?,
    onDownload: () -> Unit,
    onMarkCompleted: () -> Unit,
    onDelete: () -> Unit,
) {
    val posSec = (record.positionMs / 1000L).toInt().coerceAtLeast(0)
    val durSec = (record.durationMs / 1000L).toInt().coerceAtLeast(0)
    val exactProgressText = buildString {
        append(formatDurationSecRu(posSec).ifBlank { "0:05" })
        if (durSec > 0) {
            append(" из ")
            append(formatDurationSecRu(durSec))
            if (record.isCompleted) {
                append(" • Досмотрено ✓")
            } else if (record.remainingMinutes > 0) {
                append(" (осталось ${record.remainingMinutes} мин)")
            }
        }
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .tvRowContainerHighlight(RoundedCornerShape(12.dp)),
        shape = RoundedCornerShape(12.dp),
        color = SmotrimSurfaceDark,
        border = BorderStroke(1.dp, if (record.isCompleted) Color(0xFF284737) else SmotrimCardBorder),
    ) {
        Column(
            modifier = Modifier.padding(if (isCompactTvRow) 8.dp else 10.dp),
            verticalArrangement = Arrangement.spacedBy(if (isCompactTvRow) 6.dp else 8.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .tvFocusHighlight(RoundedCornerShape(8.dp))
                        .clickable(onClick = onResume)
                        .padding(2.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .width(
                                when {
                                    isCompactPhone -> 118.dp
                                    isCompactTvRow -> 132.dp
                                    else -> 160.dp
                                },
                            )
                            .aspectRatio(16f / 9f)
                            .clip(RoundedCornerShape(8.dp)),
                    ) {
                        SmotrimAsyncImage(
                            url = record.posterUrl,
                            imageLoader = imageLoader,
                            contentDescription = record.title,
                            fallbackTitle = record.title,
                            modifier = Modifier.fillMaxSize(),
                        )
                        if (durSec > 0) {
                            Surface(
                                color = Color(0xCC000000),
                                shape = RoundedCornerShape(4.dp),
                                modifier = Modifier.align(Alignment.BottomEnd).padding(4.dp),
                            ) {
                                Text(
                                    text = formatDurationSecRu(durSec),
                                    color = Color.White,
                                    fontSize = 10.sp,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.5.dp),
                                )
                            }
                        }
                        if (record.progressFraction > 0.01f) {
                            LinearProgressIndicator(
                                progress = { record.progressFraction },
                                color = if (record.isCompleted) SmotrimArchiveGreen else SmotrimGold,
                                trackColor = Color(0x66000000),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(3.5.dp)
                                    .align(Alignment.BottomCenter),
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            val topBadge = buildList {
                                if (record.isAudio) add("Аудио")
                                if (record.subtitle.isNotBlank() && !record.title.startsWith(record.subtitle, ignoreCase = true)) {
                                    add(record.subtitle)
                                }
                            }.joinToString(" • ")
                            if (topBadge.isNotBlank()) {
                                Text(
                                    text = topBadge,
                                    color = SmotrimCyan,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false),
                                )
                            } else {
                                Spacer(Modifier.width(1.dp))
                            }
                            if (watchedAtStamp.isNotBlank()) {
                                Text(
                                    text = watchedAtStamp,
                                    color = Color(0xFF8EA0BC),
                                    fontSize = 11.5.sp,
                                )
                            }
                        }

                        Text(
                            text = record.title,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = if (isCompactPhone) 13.5.sp else 15.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )

                        Text(
                            text = exactProgressText,
                            color = if (record.isCompleted) SmotrimArchiveGreen else SmotrimGold,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }

                if (!isCompactPhone) {
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.tvFocusHighlight(RoundedCornerShape(8.dp)),
                    ) {
                        Icon(Icons.Filled.Delete, contentDescription = "Удалить из истории", tint = Color(0xFF9EB1CE))
                    }
                }
            }

            // Action bar: Play/Continue -> С начала -> Цикл -> Иконка дискеты -> Досмотрено
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Button(
                    onClick = if (record.isCompleted) onPlayFromStart else onResume,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.tvFocusHighlight(RoundedCornerShape(20.dp)),
                ) {
                    Icon(
                        imageVector = if (record.isAudio) Icons.Filled.GraphicEq else Icons.Filled.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = when {
                            record.isCompleted -> "Смотреть снова"
                            posSec > 15 -> "Продолжить с ${formatDurationSecRu(posSec)}"
                            else -> "Продолжить"
                        },
                        fontSize = 12.sp,
                    )
                }

                if (!record.isCompleted && posSec > 15) {
                    OutlinedButton(
                        onClick = onPlayFromStart,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.tvFocusHighlight(RoundedCornerShape(20.dp)),
                    ) {
                        Icon(Icons.Filled.Replay, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("С начала", fontSize = 11.5.sp)
                    }
                }

                if (onOpenBrand != null) {
                    OutlinedButton(
                        onClick = onOpenBrand,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.tvFocusHighlight(RoundedCornerShape(20.dp)),
                    ) {
                        Text("Цикл", fontSize = 11.5.sp)
                    }
                }

                DownloadActionChip(
                    downloadRecord = downloadRecord,
                    onClick = onDownload,
                )

                if (!record.isCompleted) {
                    OutlinedButton(
                        onClick = onMarkCompleted,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.tvFocusHighlight(RoundedCornerShape(20.dp)),
                    ) {
                        Icon(Icons.Filled.Check, contentDescription = null, tint = SmotrimArchiveGreen, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Досмотрено", fontSize = 11.5.sp, color = SmotrimArchiveGreen)
                    }
                }

                if (isCompactPhone) {
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.size(32.dp),
                    ) {
                        Icon(Icons.Filled.Delete, contentDescription = "Удалить", tint = Color(0xFF9EB1CE), modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}
