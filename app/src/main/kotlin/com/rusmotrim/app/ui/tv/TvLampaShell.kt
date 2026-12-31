package com.rusmotrim.app.ui.tv

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.DesktopWindows
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LiveTv
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.Radio
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rusmotrim.app.data.settings.PlaybackTargetItem
import com.rusmotrim.app.ui.components.PlaybackTargetBadgeButton
import com.rusmotrim.app.ui.theme.LocalIsDesktopApp
import com.rusmotrim.app.ui.theme.SmotrimCardBorder
import com.rusmotrim.app.ui.theme.SmotrimCyan
import com.rusmotrim.app.ui.theme.SmotrimGold
import com.rusmotrim.app.ui.theme.SmotrimSurfaceDark
import com.rusmotrim.app.ui.theme.tvFocusHighlight
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class TvLampaSection(
    val titleRu: String,
    val icon: ImageVector,
) {
    HOME("Главная", Icons.Outlined.Home),
    SEARCH("Поиск Смотрим", Icons.Outlined.Search),
    LIVE_TV("Эфир и Архив", Icons.Outlined.LiveTv),
    RADIO("Радио ВГТРК", Icons.Outlined.Radio),
    CINEMA("Кинозал", Icons.Outlined.Movie),
    PHONOTEKA("Фонотека", Icons.Outlined.Headphones),
    CATALOG("Телепроекты", Icons.Outlined.VideoLibrary),
    HISTORY("История", Icons.Outlined.History),
    FAVORITES("Избранное", Icons.Outlined.StarOutline),
    WATCHLIST("Позже", Icons.Outlined.BookmarkBorder),
    DOWNLOADS("Загрузки", Icons.Outlined.Download),
    SETTINGS("Настройки", Icons.Outlined.Settings),
}

@Composable
fun TvLampaTopBar(
    currentSection: TvLampaSection,
    activePlaybackTarget: PlaybackTargetItem,
    activeDownloadsCount: Int,
    alwaysOpenSidebar: Boolean,
    hasAppUpdate: Boolean = false,
    latestUpdateTag: String = "",
    onToggleSidebar: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenPlaybackTargets: () -> Unit,
    onOpenSettings: () -> Unit,
    onExitLampaOnDesktop: (() -> Unit)? = null,
) {
    val isDesktop = LocalIsDesktopApp.current
    var clockText by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(15_000L)
            clockText = System.currentTimeMillis()
        }
    }
    val formattedClock = remember(clockText) {
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(clockText))
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF0E1524))
            .padding(horizontal = 14.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (!alwaysOpenSidebar) {
            IconButton(
                onClick = onToggleSidebar,
                modifier = Modifier.size(38.dp).tvFocusHighlight(CircleShape),
            ) {
                Icon(Icons.Outlined.Menu, contentDescription = "Меню", tint = SmotrimCyan)
            }
        }
        Text(
            text = "RuSmotrim",
            color = SmotrimCyan,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 17.5.sp,
        )
        Text(
            text = "• ${currentSection.titleRu}",
            color = Color.White,
            fontWeight = FontWeight.SemiBold,
            fontSize = 15.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.weight(1f))

        if (hasAppUpdate) {
            Surface(
                modifier = Modifier
                    .tvFocusHighlight(RoundedCornerShape(14.dp))
                    .clickable(onClick = onOpenSettings),
                color = Color(0xFF163A24),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, Color(0xFF66BB6A)),
            ) {
                Text(
                    text = "⬇ Обновление ${latestUpdateTag.ifBlank { "" }}".trim(),
                    color = Color(0xFF81C784),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
        }

        if (activeDownloadsCount > 0) {
            Surface(
                color = Color(0xFF17314A),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, SmotrimGold),
            ) {
                Text(
                    text = "⬇ Загрузок: $activeDownloadsCount",
                    color = SmotrimGold,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
        }

        PlaybackTargetBadgeButton(
            target = activePlaybackTarget,
            onClick = onOpenPlaybackTargets,
        )

        IconButton(onClick = onOpenSearch, modifier = Modifier.size(38.dp).tvFocusHighlight(CircleShape)) {
            Icon(Icons.Outlined.Search, contentDescription = "Поиск")
        }

        if (isDesktop && onExitLampaOnDesktop != null) {
            Surface(
                modifier = Modifier
                    .tvFocusHighlight(RoundedCornerShape(16.dp))
                    .clickable(onClick = onExitLampaOnDesktop),
                shape = RoundedCornerShape(16.dp),
                color = SmotrimSurfaceDark,
                border = BorderStroke(1.dp, SmotrimCardBorder),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(Icons.Outlined.DesktopWindows, contentDescription = null, modifier = Modifier.size(15.dp), tint = SmotrimCyan)
                    Text("Десктоп", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        IconButton(onClick = onOpenSettings, modifier = Modifier.size(38.dp).tvFocusHighlight(CircleShape)) {
            Box {
                Icon(Icons.Outlined.Settings, contentDescription = "Настройки")
                if (hasAppUpdate) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF66BB6A)),
                    )
                }
            }
        }

        Text(
            text = formattedClock,
            color = Color(0xFFB3C0D6),
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp,
        )
    }
}

@Composable
fun TvLampaSidebar(
    currentSection: TvLampaSection,
    isOpen: Boolean,
    alwaysOpen: Boolean,
    hasAppUpdate: Boolean = false,
    onCloseSidebar: (() -> Unit)? = null,
    onSelectSection: (TvLampaSection) -> Unit,
) {
    if (!isOpen && !alwaysOpen) return

    val selectedFocusRequester = remember { FocusRequester() }
    LaunchedEffect(isOpen) {
        if (isOpen && !alwaysOpen) {
            delay(40L)
            runCatching { selectedFocusRequester.requestFocus() }
        }
    }

    Column(
        modifier = Modifier
            .width(210.dp)
            .fillMaxHeight()
            .background(Color(0xFF0F1727))
            .onPreviewKeyEvent { ev ->
                if (!alwaysOpen &&
                    onCloseSidebar != null &&
                    ev.type == KeyEventType.KeyDown &&
                    ev.key == Key.DirectionRight
                ) {
                    onCloseSidebar()
                    true
                } else {
                    false
                }
            }
            .verticalScroll(rememberScrollState())
            .padding(vertical = 8.dp, horizontal = 8.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        TvLampaSection.entries.forEach { sec ->
            val selected = sec == currentSection
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (selected) Modifier.focusRequester(selectedFocusRequester) else Modifier)
                    .tvFocusHighlight(RoundedCornerShape(10.dp))
                    .clickable { onSelectSection(sec) },
                shape = RoundedCornerShape(10.dp),
                color = if (selected) Color(0xFF0C3B5B) else Color.Transparent,
                border = if (selected) BorderStroke(1.dp, SmotrimCyan) else null,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = sec.icon,
                        contentDescription = null,
                        tint = if (selected) SmotrimCyan else Color(0xFFB3C0D6),
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = if (sec == TvLampaSection.SETTINGS && hasAppUpdate) "${sec.titleRu} •" else sec.titleRu,
                        color = if (sec == TvLampaSection.SETTINGS && hasAppUpdate) Color(0xFF81C784) else if (selected) Color.White else Color(0xFFD0DBF0),
                        fontWeight = if (selected || (sec == TvLampaSection.SETTINGS && hasAppUpdate)) FontWeight.Bold else FontWeight.Medium,
                        fontSize = 13.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
