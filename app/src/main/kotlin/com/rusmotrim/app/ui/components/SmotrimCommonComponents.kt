package com.rusmotrim.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.ImageLoader
import coil3.compose.AsyncImage
import coil3.compose.SubcomposeAsyncImage
import coil3.request.ImageRequest
import com.rusmotrim.app.data.actors.SmotrimPersonPhotoKey
import com.rusmotrim.app.data.dune.DuneIrKey
import com.rusmotrim.app.data.model.LocalDownloadRecord
import com.rusmotrim.app.data.model.LocalDownloadStatus
import com.rusmotrim.app.data.model.SmotrimBrandCard
import com.rusmotrim.app.data.model.SmotrimDirectMediaLink
import com.rusmotrim.app.data.model.SmotrimEpisodeCard
import com.rusmotrim.app.data.model.SmotrimPersonCard
import com.rusmotrim.app.data.model.SmotrimPlotCard
import com.rusmotrim.app.data.model.WatchProgressRecord
import com.rusmotrim.app.data.settings.PlaybackTargetItem
import com.rusmotrim.app.ui.ActiveDuneSessionState
import com.rusmotrim.app.ui.DownloadQualityDialogState
import com.rusmotrim.app.ui.theme.SmotrimArchiveGreen
import com.rusmotrim.app.ui.theme.SmotrimCardBorder
import com.rusmotrim.app.ui.theme.SmotrimCyan
import com.rusmotrim.app.ui.theme.SmotrimGold
import com.rusmotrim.app.ui.theme.SmotrimImdbYellow
import com.rusmotrim.app.ui.theme.SmotrimKpOrange
import com.rusmotrim.app.ui.theme.SmotrimSurfaceDark
import com.rusmotrim.app.ui.theme.SmotrimSurfaceVariant
import com.rusmotrim.app.ui.theme.formatDurationSecRu
import com.rusmotrim.app.ui.theme.tvCardFocus
import com.rusmotrim.app.ui.theme.tvFocusHighlight
import com.rusmotrim.app.ui.theme.tvNoSelfFocus
import com.rusmotrim.app.ui.theme.tvRowContainerHighlight
import kotlinx.coroutines.delay

@Composable
fun SmotrimAsyncImage(
    url: String?,
    imageLoader: ImageLoader,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    fallbackTitle: String = "",
) {
    val ctx = LocalContext.current
    if (!url.isNullOrBlank()) {
        AsyncImage(
            model = ImageRequest.Builder(ctx).data(url).build(),
            imageLoader = imageLoader,
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = modifier,
        )
    } else {
        Box(
            modifier = modifier.background(
                Brush.linearGradient(
                    listOf(Color(0xFF17233A), Color(0xFF0E1729)),
                ),
            ),
            contentAlignment = Alignment.Center,
        ) {
            if (fallbackTitle.isNotBlank()) {
                Text(
                    text = fallbackTitle.take(36),
                    color = Color(0xFF9EB1CE),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(8.dp),
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SmotrimBrandCardView(
    brand: SmotrimBrandCard,
    imageLoader: ImageLoader,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val clickMod = if (onLongClick != null) {
        Modifier.combinedClickable(onClick = onClick, onLongClick = onLongClick)
    } else {
        Modifier.clickable(onClick = onClick)
    }
    Surface(
        modifier = modifier
            .tvCardFocus(RoundedCornerShape(12.dp))
            .then(clickMod),
        shape = RoundedCornerShape(12.dp),
        color = SmotrimSurfaceDark,
        border = BorderStroke(1.dp, SmotrimCardBorder),
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 10f),
            ) {
                SmotrimAsyncImage(
                    url = brand.imageUrl ?: brand.posterUrl,
                    imageLoader = imageLoader,
                    contentDescription = brand.title,
                    fallbackTitle = brand.title,
                    modifier = Modifier.fillMaxSize(),
                )
                // Top badges: Type & Ratings
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    val badgeText = brand.typeName.ifBlank {
                        when {
                            brand.isAudioProject -> "Аудио"
                            brand.isMovieOrSeries -> "Кино"
                            else -> "Проект"
                        }
                    }
                    Surface(
                        color = Color(0xCC0A1322),
                        shape = RoundedCornerShape(6.dp),
                    ) {
                        Text(
                            text = badgeText,
                            color = if (brand.isAudioProject) SmotrimGold else SmotrimCyan,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                    brand.ratingKp?.let { kp ->
                        Surface(color = Color(0xDD1A1108), shape = RoundedCornerShape(6.dp)) {
                            Text(
                                text = String.format("КП %.1f", kp),
                                color = SmotrimKpOrange,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                            )
                        }
                    }
                    brand.ratingImdb?.takeIf { brand.ratingKp == null }?.let { imdb ->
                        Surface(color = Color(0xDD1B1807), shape = RoundedCornerShape(6.dp)) {
                            Text(
                                text = String.format("IMDb %.1f", imdb),
                                color = SmotrimImdbYellow,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
                if (isFavorite) {
                    Icon(
                        imageVector = Icons.Filled.Star,
                        contentDescription = null,
                        tint = SmotrimGold,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                            .size(18.dp),
                    )
                }
                if (brand.episodesCount > 0) {
                    val countSuffix = if (brand.isAudioBookOrPlay && brand.episodesCount > 1) "гл." else "вып."
                    Surface(
                        color = Color(0xCC0B111E),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(6.dp),
                    ) {
                        Text(
                            text = "${brand.episodesCount} $countSuffix",
                            color = Color.White,
                            fontSize = 10.sp,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }
            }
            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                Text(
                    text = brand.title,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.5.sp,
                    lineHeight = 17.sp,
                    maxLines = 2,
                    minLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                val narrator = brand.narratorLabel
                if (narrator.isNotBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "🎙 $narrator",
                        color = SmotrimGold,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.height(3.dp))
                val metaParts = buildList {
                    if (brand.yearLabel.isNotBlank()) add(brand.yearLabel)
                    if (brand.compactCountriesLabel.isNotBlank()) add(brand.compactCountriesLabel)
                    brand.genres.firstOrNull()?.takeIf { it.isNotBlank() }?.let(::add)
                    if (size < 3) {
                        brand.channels.firstOrNull()?.title?.takeIf { it.isNotBlank() }?.let(::add)
                    }
                    if (brand.ageRestriction.isNotBlank() && size < 3) add(brand.ageRestriction)
                }
                Text(
                    text = metaParts.joinToString(" • ").ifBlank { "Смотрим" },
                    color = Color(0xFF8EA0BC),
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
fun SmotrimEpisodeRowCard(
    episode: SmotrimEpisodeCard,
    imageLoader: ImageLoader,
    watchProgress: WatchProgressRecord? = null,
    downloadRecord: LocalDownloadRecord? = null,
    isInWatchlist: Boolean = false,
    onPlay: () -> Unit,
    onDownload: () -> Unit,
    onToggleWatchlist: (() -> Unit)? = null,
    onOpenBrand: (() -> Unit)? = null,
    compactMobile: Boolean = false,
    primaryFocusRequester: FocusRequester? = null,
    titleOverride: String? = null,
    partBadgeLabel: String? = null,
    showBrandEyebrow: Boolean = true,
) {
    val playBtnMod = Modifier
        .then(if (primaryFocusRequester != null) Modifier.focusRequester(primaryFocusRequester) else Modifier)
        .tvFocusHighlight(RoundedCornerShape(20.dp))

    val cleanLocal = remember(episode.title, episode.brandTitle) { episode.cleanLocalTitle(episode.brandTitle) }
    val effectiveTitle = when {
        !titleOverride.isNullOrBlank() -> titleOverride
        showBrandEyebrow && episode.brandTitle.isNotBlank() && cleanLocal.isNotBlank() -> cleanLocal
        else -> episode.displayFullTitle
    }
    val effectiveEyebrow = if (titleOverride == null && showBrandEyebrow && episode.brandTitle.isNotBlank() && cleanLocal.isNotBlank()) {
        episode.brandTitle
    } else {
        null
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .tvRowContainerHighlight(RoundedCornerShape(12.dp)),
        shape = RoundedCornerShape(12.dp),
        color = SmotrimSurfaceDark,
        border = BorderStroke(1.dp, SmotrimCardBorder),
    ) {
        if (compactMobile) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .tvFocusHighlight(RoundedCornerShape(8.dp))
                        .clickable(onClick = onPlay),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .width(124.dp)
                            .aspectRatio(16f / 9f)
                            .clip(RoundedCornerShape(8.dp)),
                    ) {
                        SmotrimAsyncImage(
                            url = episode.imageUrl,
                            imageLoader = imageLoader,
                            contentDescription = effectiveTitle,
                            fallbackTitle = partBadgeLabel ?: effectiveTitle,
                            modifier = Modifier.fillMaxSize(),
                        )
                        if (!partBadgeLabel.isNullOrBlank()) {
                            Surface(
                                color = Color(0xEB0A2239),
                                shape = RoundedCornerShape(5.dp),
                                border = BorderStroke(1.dp, SmotrimCyan.copy(alpha = 0.7f)),
                                modifier = Modifier.align(Alignment.TopStart).padding(4.dp),
                            ) {
                                Text(
                                    text = partBadgeLabel,
                                    color = SmotrimGold,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.5.dp),
                                )
                            }
                        }
                        if (episode.durationSec > 0) {
                            Surface(
                                color = Color(0xCC000000),
                                shape = RoundedCornerShape(4.dp),
                                modifier = Modifier.align(Alignment.BottomEnd).padding(4.dp),
                            ) {
                                Text(
                                    text = formatDurationSecRu(episode.durationSec),
                                    color = Color.White,
                                    fontSize = 10.sp,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                                )
                            }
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
                        if (!effectiveEyebrow.isNullOrBlank()) {
                            Text(
                                text = effectiveEyebrow,
                                color = SmotrimCyan,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Text(
                            text = effectiveTitle,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        val meta = buildList {
                            episode.airDateFormatted.takeIf { it.isNotBlank() }?.let(::add)
                            if (!episode.hasVideoVod && episode.hasAudioVod) add("Аудио")
                            if (watchProgress?.isCompleted == true) add("✓ Готово")
                        }.joinToString(" • ")
                        if (meta.isNotBlank()) {
                            Text(meta, color = Color(0xFF8EA0BC), fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
                if (episode.description.isNotBlank()) {
                    Text(
                        text = episode.description,
                        color = Color(0xFFB3C0D6),
                        fontSize = 12.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                // Order: 1) Архив/Смотреть -> 2) Цикл -> 3) Иконка дискеты без текста
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Button(
                        onClick = onPlay,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.weight(1f).then(playBtnMod),
                    ) {
                        Icon(
                            if (!episode.hasVideoVod && episode.hasAudioVod) Icons.Filled.GraphicEq else Icons.Filled.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        val resumeMin = watchProgress?.positionMs?.let { (it / 60_000L).toInt() } ?: 0
                        Text(
                            text = if (resumeMin > 0) "С $resumeMin мин" else "Архив",
                            fontSize = 12.sp,
                            maxLines = 1,
                        )
                    }
                    if (onOpenBrand != null && episode.brandId != null) {
                        OutlinedButton(
                            onClick = onOpenBrand,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.tvFocusHighlight(RoundedCornerShape(20.dp)),
                        ) {
                            Text("Цикл", fontSize = 11.5.sp)
                        }
                    }
                    DownloadActionChip(downloadRecord = downloadRecord, onClick = onDownload)
                }
            }
        } else {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .tvFocusHighlight(RoundedCornerShape(8.dp))
                        .clickable(onClick = onPlay)
                        .padding(2.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .width(148.dp)
                            .aspectRatio(16f / 9f)
                            .clip(RoundedCornerShape(8.dp)),
                    ) {
                        SmotrimAsyncImage(
                            url = episode.imageUrl,
                            imageLoader = imageLoader,
                            contentDescription = effectiveTitle,
                            fallbackTitle = partBadgeLabel ?: effectiveTitle,
                            modifier = Modifier.fillMaxSize(),
                        )
                        if (!partBadgeLabel.isNullOrBlank()) {
                            Surface(
                                color = Color(0xEB0A2239),
                                shape = RoundedCornerShape(5.dp),
                                border = BorderStroke(1.dp, SmotrimCyan.copy(alpha = 0.7f)),
                                modifier = Modifier.align(Alignment.TopStart).padding(4.dp),
                            ) {
                                Text(
                                    text = partBadgeLabel,
                                    color = SmotrimGold,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.5.sp,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                        if (episode.durationSec > 0) {
                            Surface(
                                color = Color(0xCC000000),
                                shape = RoundedCornerShape(4.dp),
                                modifier = Modifier.align(Alignment.BottomEnd).padding(4.dp),
                            ) {
                                Text(
                                    text = formatDurationSecRu(episode.durationSec),
                                    color = Color.White,
                                    fontSize = 10.5.sp,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.5.dp),
                                )
                            }
                        }
                        if (watchProgress != null && watchProgress.progressFraction > 0.02f) {
                            LinearProgressIndicator(
                                progress = { watchProgress.progressFraction },
                                color = SmotrimGold,
                                trackColor = Color(0x66000000),
                                modifier = Modifier.fillMaxWidth().height(3.5.dp).align(Alignment.BottomCenter),
                            )
                        }
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        if (!effectiveEyebrow.isNullOrBlank()) {
                            Text(
                                text = effectiveEyebrow,
                                color = SmotrimCyan,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Text(
                            text = effectiveTitle,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.5.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        val meta = buildList {
                            if (episode.airDateFormatted.isNotBlank()) add(episode.airDateFormatted)
                            episode.channels.firstOrNull()?.title?.takeIf { it.isNotBlank() }?.let(::add)
                            if (!episode.hasVideoVod && episode.hasAudioVod) add("Аудиовыпуск")
                            if (watchProgress?.isCompleted == true) add("✓ Готово")
                        }.joinToString(" • ")
                        if (meta.isNotBlank()) {
                            Text(meta, color = Color(0xFF8EA0BC), fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        if (episode.description.isNotBlank()) {
                            Text(
                                text = episode.description,
                                color = Color(0xFFB3C0D6),
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                // Order: 1) Архив/Смотреть -> 2) Цикл -> 3) Иконка дискеты без текста -> 4) Позже
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Button(
                        onClick = onPlay,
                        contentPadding = PaddingValues(horizontal = 11.dp, vertical = 6.dp),
                        modifier = playBtnMod,
                    ) {
                        Icon(
                            if (!episode.hasVideoVod && episode.hasAudioVod) Icons.Filled.GraphicEq else Icons.Filled.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        val resumeSec = (watchProgress?.positionMs ?: 0L) / 1000L
                        Text(
                            if (resumeSec > 30L) "С ${formatDurationSecRu(resumeSec.toInt())}" else "Архив",
                            fontSize = 12.sp,
                        )
                    }
                    if (onOpenBrand != null && episode.brandId != null) {
                        OutlinedButton(
                            onClick = onOpenBrand,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.tvFocusHighlight(RoundedCornerShape(20.dp)),
                        ) {
                            Text("Цикл", fontSize = 11.5.sp)
                        }
                    }
                    DownloadActionChip(downloadRecord = downloadRecord, onClick = onDownload)
                    if (onToggleWatchlist != null) {
                        IconButton(
                            onClick = onToggleWatchlist,
                            modifier = Modifier.size(34.dp).tvFocusHighlight(CircleShape),
                        ) {
                            Icon(
                                imageVector = if (isInWatchlist) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                                contentDescription = "Позже",
                                tint = if (isInWatchlist) SmotrimGold else Color(0xFFB3C0D6),
                                modifier = Modifier.size(19.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Icon-only floppy disk ("дискета без текста") save-to-storage button across all cards!
 */
@Composable
fun DownloadActionChip(
    downloadRecord: LocalDownloadRecord?,
    onClick: () -> Unit,
) {
    val st = downloadRecord?.status
    val borderColor = when (st) {
        LocalDownloadStatus.COMPLETED -> SmotrimArchiveGreen
        LocalDownloadStatus.DOWNLOADING, LocalDownloadStatus.QUEUED -> SmotrimGold
        else -> SmotrimCyan
    }
    OutlinedButton(
        onClick = onClick,
        contentPadding = PaddingValues(horizontal = 9.dp, vertical = 6.dp),
        border = BorderStroke(1.dp, borderColor),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .defaultMinSize(minWidth = 38.dp, minHeight = 34.dp)
            .tvFocusHighlight(RoundedCornerShape(12.dp)),
    ) {
        when (st) {
            LocalDownloadStatus.COMPLETED -> {
                Icon(
                    imageVector = Icons.Filled.Save,
                    contentDescription = "Сохранено на носителе",
                    tint = SmotrimArchiveGreen,
                    modifier = Modifier.size(18.dp),
                )
            }
            LocalDownloadStatus.DOWNLOADING, LocalDownloadStatus.QUEUED -> {
                val pct = ((downloadRecord.progressFraction) * 100).toInt()
                Icon(
                    imageVector = Icons.Filled.Save,
                    contentDescription = "Сохранение $pct%",
                    tint = SmotrimGold,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(3.dp))
                Text("$pct%", color = SmotrimGold, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
            }
            else -> {
                Icon(
                    imageVector = Icons.Filled.Save,
                    contentDescription = "Сохранить на носитель",
                    tint = SmotrimCyan,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
fun SmotrimPlotRowCard(
    plot: SmotrimPlotCard,
    imageLoader: ImageLoader,
    downloadRecord: LocalDownloadRecord? = null,
    onPlay: () -> Unit,
    onDownload: () -> Unit,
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
                    .clickable(onClick = onPlay)
                    .padding(2.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .width(136.dp)
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(8.dp)),
                ) {
                    SmotrimAsyncImage(
                        url = plot.imageUrl,
                        imageLoader = imageLoader,
                        contentDescription = plot.title,
                        fallbackTitle = plot.brandTitle.ifBlank { "Сюжет" },
                        modifier = Modifier.fillMaxSize(),
                    )
                    if (plot.durationSec > 0) {
                        Surface(
                            color = Color(0xCC000000),
                            shape = RoundedCornerShape(4.dp),
                            modifier = Modifier.align(Alignment.BottomEnd).padding(4.dp),
                        ) {
                            Text(
                                text = formatDurationSecRu(plot.durationSec),
                                color = Color.White,
                                fontSize = 10.sp,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                            )
                        }
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (plot.brandTitle.isNotBlank()) {
                        Text(plot.brandTitle, color = SmotrimCyan, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Text(plot.title, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    if (plot.airDateFormatted.isNotBlank()) {
                        Text(plot.airDateFormatted, color = Color(0xFF8EA0BC), fontSize = 11.sp)
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Button(
                    onClick = onPlay,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
                    modifier = Modifier.tvFocusHighlight(RoundedCornerShape(20.dp)),
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(3.dp))
                    Text("Архив", fontSize = 11.5.sp)
                }
                DownloadActionChip(downloadRecord = downloadRecord, onClick = onDownload)
            }
        }
    }
}

@Composable
fun SmotrimPersonPortraitImage(
    fullName: String,
    remoteAvatarUrl: String?,
    imageLoader: ImageLoader,
    modifier: Modifier = Modifier,
    iconSizeDp: Int = 34,
) {
    val ctx = LocalContext.current
    val photoKey = remember(fullName, remoteAvatarUrl) {
        SmotrimPersonPhotoKey(fullName = fullName, remoteAvatarUrl = remoteAvatarUrl)
    }
    SubcomposeAsyncImage(
        model = ImageRequest.Builder(ctx).data(photoKey).build(),
        imageLoader = imageLoader,
        contentDescription = fullName,
        contentScale = ContentScale.Crop,
        modifier = modifier,
        loading = {
            Surface(shape = CircleShape, color = SmotrimSurfaceVariant, modifier = Modifier.fillMaxSize()) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Person, contentDescription = null, tint = SmotrimCyan, modifier = Modifier.size(iconSizeDp.dp))
                }
            }
        },
        error = {
            Surface(shape = CircleShape, color = SmotrimSurfaceVariant, modifier = Modifier.fillMaxSize()) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Person, contentDescription = null, tint = SmotrimCyan, modifier = Modifier.size(iconSizeDp.dp))
                }
            }
        },
    )
}

@Composable
fun SmotrimPersonChipCard(
    person: SmotrimPersonCard,
    imageLoader: ImageLoader,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .width(136.dp)
            .tvCardFocus(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = SmotrimSurfaceDark,
        border = BorderStroke(1.dp, SmotrimCardBorder),
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            SmotrimPersonPortraitImage(
                fullName = person.fullName,
                remoteAvatarUrl = person.avatarUrl,
                imageLoader = imageLoader,
                iconSizeDp = 34,
                modifier = Modifier.size(68.dp).clip(CircleShape),
            )
            Text(
                text = person.fullName,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                maxLines = 2,
                minLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (person.activity.isNotBlank()) {
                Text(
                    text = person.activity,
                    fontSize = 10.5.sp,
                    color = Color(0xFF8EA0BC),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
fun DownloadQualityPickerDialog(
    state: DownloadQualityDialogState,
    downloadFolderLabel: String,
    onSelectLink: (SmotrimDirectMediaLink) -> Unit,
    onDismiss: () -> Unit,
) {
    val firstOptionFocus = remember { FocusRequester() }
    LaunchedEffect(state) {
        delay(50L)
        runCatching { firstOptionFocus.requestFocus() }
    }
    var assignedFocus = false

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Сохранить передачу на локальный носитель",
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = state.customEpisodeTitle.ifBlank { state.vod.displayTitle },
                    fontWeight = FontWeight.SemiBold,
                    color = SmotrimCyan,
                )
                Text(
                    text = "Папка: $downloadFolderLabel",
                    fontSize = 12.sp,
                    color = Color(0xFF9EB1CE),
                )
                Spacer(Modifier.height(4.dp))
                state.vod.directVideoLinks.forEach { link ->
                    val takeFocus = !assignedFocus
                    assignedFocus = true
                    Button(
                        onClick = { onSelectLink(link) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(if (takeFocus) Modifier.focusRequester(firstOptionFocus) else Modifier)
                            .tvFocusHighlight(RoundedCornerShape(10.dp)),
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Видео MP4 • ${link.name}", fontWeight = FontWeight.SemiBold)
                    }
                }
                state.vod.directAudioLinks.forEach { audioLink ->
                    val takeFocus = !assignedFocus
                    assignedFocus = true
                    OutlinedButton(
                        onClick = { onSelectLink(audioLink) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(if (takeFocus) Modifier.focusRequester(firstOptionFocus) else Modifier)
                            .tvFocusHighlight(RoundedCornerShape(10.dp)),
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Icon(Icons.Filled.GraphicEq, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Только аудиодорожка (${audioLink.name})")
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            val takeFocus = !assignedFocus
            OutlinedButton(
                onClick = onDismiss,
                modifier = Modifier
                    .then(if (takeFocus) Modifier.focusRequester(firstOptionFocus) else Modifier)
                    .tvFocusHighlight(RoundedCornerShape(20.dp)),
            ) {
                Text("Отмена")
            }
        },
    )
}

@Composable
fun PlaybackTargetBadgeButton(
    target: PlaybackTargetItem,
    onClick: () -> Unit,
    compactMobile: Boolean = false,
) {
    val label = if (compactMobile && !target.isDune) "Экран" else target.title
    Surface(
        modifier = Modifier
            .tvFocusHighlight(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = if (target.isDune) Color(0xFF2B2209) else SmotrimSurfaceVariant,
        border = BorderStroke(1.dp, if (target.isDune) SmotrimGold else SmotrimCardBorder),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = if (compactMobile) 8.dp else 10.dp, vertical = if (compactMobile) 4.dp else 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = Icons.Filled.Cast,
                contentDescription = null,
                tint = if (target.isDune) SmotrimGold else SmotrimCyan,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = label,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (target.isDune) SmotrimGold else Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun PlaybackTargetPickerDialog(
    targets: List<PlaybackTargetItem>,
    activeTargetId: String,
    onSelect: (String) -> Unit,
    onDiscoverDune: () -> Unit,
    isDiscovering: Boolean,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Куда выводить воспроизведение", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                targets.forEach { t ->
                    val selected = t.id == activeTargetId
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .tvFocusHighlight(RoundedCornerShape(10.dp))
                            .clickable {
                                onSelect(t.id)
                                onDismiss()
                            },
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else SmotrimSurfaceVariant,
                        border = BorderStroke(1.dp, if (selected) SmotrimCyan else SmotrimCardBorder),
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(t.title, fontWeight = FontWeight.Bold)
                            if (t.subtitle.isNotBlank()) {
                                Text(t.subtitle, fontSize = 12.sp, color = Color(0xFFAAB7CE))
                            }
                        }
                    }
                }
                OutlinedButton(
                    onClick = onDiscoverDune,
                    enabled = !isDiscovering,
                    modifier = Modifier.fillMaxWidth().tvFocusHighlight(RoundedCornerShape(10.dp)),
                ) {
                    Text(if (isDiscovering) "Поиск приставок Dune HD в сети…" else "Найти Dune HD в локальной сети")
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            OutlinedButton(onClick = onDismiss, modifier = Modifier.tvFocusHighlight(RoundedCornerShape(20.dp))) {
                Text("Закрыть")
            }
        },
    )
}

@Composable
fun DuneMiniRemoteBar(
    session: ActiveDuneSessionState,
    onSendKey: (DuneIrKey) -> Unit,
    onSeekToSec: (Int) -> Unit = {},
    onChangeVolume: (Int) -> Unit = {},
    onToggleMute: () -> Unit = {},
    onSendToStandby: () -> Unit = {},
    onStop: () -> Unit,
) {
    var showFullRemote by remember { mutableStateOf(false) }

    Surface(
        color = Color(0xFF1E190B),
        border = BorderStroke(1.dp, SmotrimGold),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .clickable { showFullRemote = true },
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(Icons.Filled.Cast, contentDescription = null, tint = SmotrimGold)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${session.profile.name}: ${session.title}",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.5.sp,
                    color = SmotrimGold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${formatDurationSecRu(session.status.positionSec)} / ${formatDurationSecRu(session.status.durationSec)} • Пульт Dune",
                    fontSize = 11.sp,
                    color = Color(0xFFD7C89A),
                )
            }
            IconButton(onClick = { showFullRemote = true }, modifier = Modifier.tvFocusHighlight(CircleShape)) {
                Icon(Icons.Filled.OpenInFull, contentDescription = "Открыть полный пульт Dune HD", tint = SmotrimCyan)
            }
            IconButton(onClick = { onSendKey(DuneIrKey.PLAY_PAUSE) }, modifier = Modifier.tvFocusHighlight(CircleShape)) {
                Icon(Icons.Filled.Pause, contentDescription = "Пауза", tint = Color.White)
            }
            IconButton(onClick = onStop, modifier = Modifier.tvFocusHighlight(CircleShape)) {
                Icon(Icons.Filled.Stop, contentDescription = "Стоп", tint = Color(0xFFFF8A80))
            }
        }
    }

    if (showFullRemote) {
        DuneFullRemoteDialog(
            session = session,
            onSendKey = onSendKey,
            onSeekToSec = onSeekToSec,
            onChangeVolume = onChangeVolume,
            onToggleMute = onToggleMute,
            onSendToStandby = onSendToStandby,
            onStop = {
                showFullRemote = false
                onStop()
            },
            onDismiss = { showFullRemote = false },
        )
    }
}

@Composable
fun DuneFullRemoteDialog(
    session: ActiveDuneSessionState,
    onSendKey: (DuneIrKey) -> Unit,
    onSeekToSec: (Int) -> Unit,
    onChangeVolume: (Int) -> Unit,
    onToggleMute: () -> Unit,
    onSendToStandby: () -> Unit,
    onStop: () -> Unit,
    onDismiss: () -> Unit,
) {
    val st = session.status
    var draggingPos by remember(st.positionSec) { mutableFloatStateOf(st.positionSec.toFloat()) }
    var isDragging by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(session.profile.name, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = SmotrimGold)
                    Text(session.title, fontSize = 12.sp, color = Color(0xFFB3C0D6), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                IconButton(onClick = onSendToStandby, modifier = Modifier.tvFocusHighlight(CircleShape)) {
                    Icon(Icons.Filled.PowerSettingsNew, contentDescription = "Сон", tint = Color(0xFFFF8A80))
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (st.durationSec > 0) {
                    val cur = if (isDragging) draggingPos.toInt() else st.positionSec
                    Slider(
                        value = (if (isDragging) draggingPos else st.positionSec.toFloat()).coerceIn(0f, st.durationSec.toFloat()),
                        onValueChange = {
                            isDragging = true
                            draggingPos = it
                        },
                        onValueChangeFinished = {
                            isDragging = false
                            onSeekToSec(draggingPos.toInt())
                        },
                        valueRange = 0f..st.durationSec.toFloat().coerceAtLeast(1f),
                        colors = SliderDefaults.colors(thumbColor = SmotrimGold, activeTrackColor = SmotrimGold),
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(formatDurationSecRu(cur).ifBlank { "0:00" }, fontSize = 11.5.sp)
                        Text(formatDurationSecRu(st.durationSec), fontSize = 11.5.sp, color = Color(0xFF9EB1CE))
                    }
                }

                // Transport & Seek row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = { onSeekToSec((st.positionSec - 30).coerceAtLeast(0)) }) {
                        Icon(Icons.Filled.FastRewind, contentDescription = "-30 сек")
                    }
                    Button(
                        onClick = { onSendKey(DuneIrKey.PLAY_PAUSE) },
                        colors = ButtonDefaults.buttonColors(containerColor = SmotrimGold, contentColor = Color(0xFF141820)),
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = "Пауза / Старт")
                    }
                    IconButton(onClick = { onSeekToSec(st.positionSec + 30) }) {
                        Icon(Icons.Filled.FastForward, contentDescription = "+30 сек")
                    }
                    OutlinedButton(onClick = onStop, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) {
                        Text("Стоп", fontSize = 12.sp, color = Color(0xFFFF8A80))
                    }
                }

                // Volume & Audio / Subtitles
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onToggleMute, modifier = Modifier.size(34.dp)) {
                        Icon(
                            if (st.isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = "Mute",
                            tint = if (st.isMuted) Color(0xFFFF8A80) else SmotrimGold,
                        )
                    }
                    OutlinedButton(
                        onClick = { onChangeVolume((st.volume - 5).coerceAtLeast(0)) },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier.weight(1f),
                    ) { Text("Гр. −", fontSize = 11.5.sp) }
                    Text(if (st.isMuted) "MUTE" else "${st.volume}%", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    OutlinedButton(
                        onClick = { onChangeVolume((st.volume + 5).coerceAtMost(100)) },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier.weight(1f),
                    ) { Text("Гр. +", fontSize = 11.5.sp) }
                    IconButton(onClick = { onSendKey(DuneIrKey.AUDIO_CYCLE) }, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Filled.Audiotrack, contentDescription = "Аудиодорожка", tint = SmotrimCyan)
                    }
                    IconButton(onClick = { onSendKey(DuneIrKey.SUBTITLE_CYCLE) }, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Filled.Subtitles, contentDescription = "Субтитры", tint = SmotrimCyan)
                    }
                }

                // Navigation row: Назад | PopUp | Инфо | Меню
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        DuneIrKey.RETURN to "Назад",
                        DuneIrKey.POPUP_MENU to "PopUp",
                        DuneIrKey.INFO to "Инфо",
                        DuneIrKey.TOP_MENU to "Меню",
                    ).forEach { (k, lbl) ->
                        OutlinedButton(
                            onClick = { onSendKey(k) },
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                            modifier = Modifier.weight(1f),
                        ) { Text(lbl, fontSize = 11.sp, maxLines = 1) }
                    }
                }

                // Cross D-Pad
                IconButton(onClick = { onSendKey(DuneIrKey.UP) }, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Filled.KeyboardArrowUp, contentDescription = "Вверх")
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { onSendKey(DuneIrKey.LEFT) }, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Влево")
                    }
                    Button(onClick = { onSendKey(DuneIrKey.ENTER) }, shape = CircleShape) {
                        Text("OK", fontWeight = FontWeight.Bold)
                    }
                    IconButton(onClick = { onSendKey(DuneIrKey.RIGHT) }, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Вправо")
                    }
                }
                IconButton(onClick = { onSendKey(DuneIrKey.DOWN) }, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Вниз")
                }

                // 4 Dune Colored Buttons: A (Red) | B (Green) | C (Yellow) | D (Blue)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        Triple(DuneIrKey.COLOR_A_RED, "A", Color(0xFFE53935)),
                        Triple(DuneIrKey.COLOR_B_GREEN, "B", Color(0xFF43A047)),
                        Triple(DuneIrKey.COLOR_C_YELLOW, "C", Color(0xFFFDD835)),
                        Triple(DuneIrKey.COLOR_D_BLUE, "D", Color(0xFF1E88E5)),
                    ).forEach { (k, lbl, col) ->
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onSendKey(k) },
                            shape = RoundedCornerShape(8.dp),
                            color = col.copy(alpha = 0.24f),
                            border = BorderStroke(1.5.dp, col),
                        ) {
                            Box(modifier = Modifier.padding(vertical = 7.dp), contentAlignment = Alignment.Center) {
                                Text(lbl, fontWeight = FontWeight.ExtraBold, color = Color.White, fontSize = 12.5.sp)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text("Свернуть") }
        },
    )
}
