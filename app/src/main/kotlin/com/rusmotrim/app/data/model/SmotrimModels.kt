package com.rusmotrim.app.data.model

import kotlinx.serialization.Serializable

const val SMOTRIM_VIDEO_WORK_PREFIX = "smotrim_video:"
const val SMOTRIM_AUDIO_WORK_PREFIX = "smotrim_audio:"
const val SMOTRIM_LOCAL_WORK_PREFIX = "smotrim_local:"

fun buildSmotrimVideoWorkId(publicId: Long): String = "$SMOTRIM_VIDEO_WORK_PREFIX$publicId"
fun buildSmotrimAudioWorkId(publicId: Long): String = "$SMOTRIM_AUDIO_WORK_PREFIX$publicId"

fun parseSmotrimVideoPublicId(workId: String): Long? =
    workId.takeIf { it.startsWith(SMOTRIM_VIDEO_WORK_PREFIX) }
        ?.removePrefix(SMOTRIM_VIDEO_WORK_PREFIX)
        ?.trim()
        ?.toLongOrNull()

fun parseSmotrimAudioPublicId(workId: String): Long? =
    workId.takeIf { it.startsWith(SMOTRIM_AUDIO_WORK_PREFIX) }
        ?.removePrefix(SMOTRIM_AUDIO_WORK_PREFIX)
        ?.trim()
        ?.toLongOrNull()

@Serializable
enum class TvUiMode(val labelRu: String) {
    AUTO("Авто (ТВ / Десктоп / Смартфон)"),
    PHONE("Мобильный / Десктопный"),
    TV("ТВ-интерфейс (Lampa D-Pad)"),
}

@Serializable
enum class PlayerPreferenceMode(val labelRu: String) {
    AUTO("Авто (ViMu на ТВ / ExoPlayer / Плеер ПК)"),
    BUILT_IN("Встроенный плеер"),
    VIMU("ViMu Media Player"),
    EXTERNAL("Внешний видеоплеер"),
}

@Serializable
enum class PreferredQuality(val maxHeight: Int, val labelRu: String) {
    Q1080(1080, "1080p Full HD"),
    Q720(720, "720p HD"),
    Q540(540, "540p SD"),
    Q234(234, "234p Эконом"),
}

@Serializable
enum class AppUpdateSourceMode(val labelRu: String) {
    AUTO("Авто (GitHub + HF)"),
    GITHUB_ONLY("GitHub"),
    HUGGING_FACE_ONLY("Hugging Face"),
}

@Serializable
enum class RemoteColorKey(
    val titleRu: String,
    val defaultActionHintRu: String,
    val defaultKeysHintRu: String,
) {
    RED("Красная (A)", "Боковое меню разделов ТВ", "PROG_RED / F9 / код 398"),
    GREEN("Зелёная (B)", "Быстрый переход в Эфир и Архив", "PROG_GREEN / F10 / код 399"),
    YELLOW("Жёлтая (C)", "Быстрый переход в Загрузки на носителе", "PROG_YELLOW / F11 / код 400"),
    BLUE("Синяя (D)", "Глобальный поиск (или поиск по программе в Эфире)", "PROG_BLUE / F12 / код 401"),
}

@Serializable
data class RemoteKeyBinding(
    val keyCode: Int = 0,
    val scanCode: Int = 0,
    val keyLabel: String = "",
) {
    val isConfigured: Boolean
        get() = keyCode > 0 || scanCode > 0

    fun matches(eventKeyCode: Int, eventScanCode: Int): Boolean {
        if (!isConfigured) return false
        if (keyCode > 0 && eventKeyCode == keyCode) return true
        if (scanCode > 0 && eventScanCode == scanCode) return true
        return false
    }

    val displaySummaryRu: String
        get() = if (!isConfigured) {
            "По умолчанию"
        } else {
            buildString {
                if (keyLabel.isNotBlank()) append(keyLabel)
                val details = buildList {
                    if (keyCode > 0) add("key=$keyCode")
                    if (scanCode > 0) add("scan=$scanCode")
                }.joinToString(", ")
                if (details.isNotBlank()) {
                    if (isNotEmpty()) append(" (").append(details).append(")")
                    else append(details)
                }
            }
        }
}

@Serializable
data class CustomRemoteColorBindings(
    val red: RemoteKeyBinding = RemoteKeyBinding(),
    val green: RemoteKeyBinding = RemoteKeyBinding(),
    val yellow: RemoteKeyBinding = RemoteKeyBinding(),
    val blue: RemoteKeyBinding = RemoteKeyBinding(),
) {
    fun bindingFor(color: RemoteColorKey): RemoteKeyBinding = when (color) {
        RemoteColorKey.RED -> red
        RemoteColorKey.GREEN -> green
        RemoteColorKey.YELLOW -> yellow
        RemoteColorKey.BLUE -> blue
    }

    fun withBinding(color: RemoteColorKey, binding: RemoteKeyBinding): CustomRemoteColorBindings = when (color) {
        RemoteColorKey.RED -> copy(red = binding)
        RemoteColorKey.GREEN -> copy(green = binding)
        RemoteColorKey.YELLOW -> copy(yellow = binding)
        RemoteColorKey.BLUE -> copy(blue = binding)
    }

    fun matchCustomKey(eventKeyCode: Int, eventScanCode: Int): RemoteColorKey? =
        RemoteColorKey.entries.firstOrNull { bindingFor(it).matches(eventKeyCode, eventScanCode) }

    val hasAnyCustomBinding: Boolean
        get() = red.isConfigured || green.isConfigured || yellow.isConfigured || blue.isConfigured
}

sealed interface AppInstallLaunchResult {
    data object Launched : AppInstallLaunchResult
    data object NeedsInstallPermission : AppInstallLaunchResult
    data class Failed(val message: String) : AppInstallLaunchResult
}

data class SmotrimAppUpdateState(
    val isChecking: Boolean = false,
    val isDownloading: Boolean = false,
    val downloadProgress: Float = 0f,
    val downloadSpeedBytesPerSec: Long = 0L,
    val hasUpdate: Boolean = false,
    val latestTag: String = "",
    val latestAssetName: String = "",
    val latestDownloadUrl: String = "",
    val fallbackDownloadUrl: String = "",
    val latestSizeBytes: Long = 0L,
    val sourceLabel: String = "",
    val releaseNotes: String = "",
    val downloadedFilePath: String? = null,
    val statusMessage: String = "",
    val errorMessage: String = "",
)

@Serializable
enum class SmotrimBrandCategory(
    val typeId: Int?,
    val titleRu: String,
    val shortRu: String,
    val isAudioCategory: Boolean = false,
) {
    ALL(null, "Все проекты", "Все"),
    FILMS(1, "Художественные и док. фильмы", "Фильмы"),
    SERIES(3, "Сериалы", "Сериалы"),
    PROGRAMS(4, "Передачи и циклы", "Передачи"),
    SHOWS(6, "Шоу", "Шоу"),
    SPECTACLES(7, "Театр, опера и балет", "Спектакли"),
    CONCERTS(8, "Концерты и события", "Концерты"),
    CARTOONS(2, "Мультфильмы", "Мультфильмы"),
    RADIO_PROGRAMS(5, "Радиопередачи", "Радиопрограммы", isAudioCategory = true),
    PODCASTS(10, "Подкасты", "Подкасты", isAudioCategory = true),
    AUDIOBOOKS(9, "Аудиокниги и радиоспектакли", "Аудиокниги", isAudioCategory = true),
}

@Serializable
enum class SmotrimSearchSectionFilter(val titleRu: String) {
    ALL("Всё"),
    MOVIES_SERIES("Фильмы и сериалы"),
    PROGRAMS("Передачи"),
    EPISODES("Выпуски"),
    PLOTS("Сюжеты новостей"),
    AUDIO("Аудио и подкасты"),
    PERSONS("Персоны"),
    CHANNELS("ТВ и радио"),
}

@Serializable
enum class SmotrimChannelGroup(val titleRu: String) {
    ALL("Все каналы"),
    FEDERAL_TV("Федеральные ТВ"),
    SMOTRIM_100("Смотрим 100%"),
    RADIO("Радио ВГТРК"),
    REGIONAL("Региональные ГТРК"),
}

@Serializable
data class SmotrimChannelRef(
    val id: Int,
    val title: String,
    val isRegional: Boolean = false,
)

@Serializable
data class SmotrimChannelCard(
    val channelId: Int,
    val title: String,
    val subtitle: String = "",
    val slug: String = "",
    val group: SmotrimChannelGroup = SmotrimChannelGroup.FEDERAL_TV,
    val isRadio: Boolean = false,
    val isRegional: Boolean = false,
    val hasEpg: Boolean = true,
    val imageUrl: String? = null,
)

@Serializable
data class SmotrimLiveStream(
    val channelId: Int,
    val title: String,
    val currentProgramName: String = "",
    val hlsStreamUrl: String = "",
    val mp3StreamUrl: String = "",
    val splashUrl: String? = null,
    val isAudio: Boolean = false,
) {
    val preferredStreamUrl: String
        get() = hlsStreamUrl.ifBlank { mp3StreamUrl }
}

@Serializable
data class SmotrimDirectMediaLink(
    val quality: Int,
    val name: String,
    val url: String,
    val isAudio: Boolean = false,
)

@Serializable
data class SmotrimVodStreams(
    val publicId: Long,
    val isAudioOnly: Boolean = false,
    val durationSec: Int = 0,
    val brandId: Int? = null,
    val brandTitle: String = "",
    val brandPosterUrl: String? = null,
    val episodeId: Long? = null,
    val episodeTitle: String = "",
    val airDateRaw: String = "",
    val splashUrl: String? = null,
    val hlsUrl: String = "",
    val mp3Url: String = "",
    val directVideoLinks: List<SmotrimDirectMediaLink> = emptyList(),
    val directAudioLinks: List<SmotrimDirectMediaLink> = emptyList(),
    val allowLocalDownload: Boolean = true,
    val downloadDisallowReason: String = "",
) {
    fun preferredDirectOrHls(preferredMaxQuality: Int = 1080): String {
        if (isAudioOnly) {
            val directAudio = directAudioLinks.firstOrNull { it.url.isNotBlank() }?.url
            return directAudio ?: mp3Url.ifBlank { hlsUrl }
        }
        if (directVideoLinks.isNotEmpty()) {
            val sorted = directVideoLinks.filter { it.url.isNotBlank() }.sortedByDescending { it.quality }
            val exactOrBelow = sorted.firstOrNull { it.quality in 1..preferredMaxQuality }
            val chosen = exactOrBelow ?: sorted.firstOrNull()
            if (chosen != null) return chosen.url
        }
        return hlsUrl.ifBlank { mp3Url }
    }

    fun preferredExoPlayerUrl(): String =
        if (isAudioOnly) {
            mp3Url.ifBlank { preferredDirectOrHls() }
        } else {
            hlsUrl.ifBlank { preferredDirectOrHls() }
        }

    fun bestDownloadLink(preferredMaxQuality: Int = 1080, preferAudioOnly: Boolean = false): SmotrimDirectMediaLink? {
        if (!allowLocalDownload) return null
        if (preferAudioOnly || isAudioOnly) {
            directAudioLinks.firstOrNull { it.url.isNotBlank() }?.let { return it }
            if (mp3Url.isNotBlank()) {
                return SmotrimDirectMediaLink(quality = 0, name = "Аудио MP3", url = mp3Url, isAudio = true)
            }
        }
        val sorted = directVideoLinks.filter { it.url.isNotBlank() }.sortedByDescending { it.quality }
        if (sorted.isNotEmpty()) {
            return sorted.firstOrNull { it.quality in 1..preferredMaxQuality } ?: sorted.first()
        }
        directAudioLinks.firstOrNull { it.url.isNotBlank() }?.let { return it }
        return null
    }

    val displayTitle: String
        get() = when {
            brandTitle.isNotBlank() && episodeTitle.isNotBlank() &&
                !episodeTitle.equals(brandTitle, ignoreCase = true) -> "$brandTitle. $episodeTitle"
            episodeTitle.isNotBlank() -> episodeTitle
            brandTitle.isNotBlank() -> brandTitle
            else -> "Смотрим • Выпуск #$publicId"
        }
}

@Serializable
data class SmotrimBrandCard(
    val brandId: Int,
    val title: String,
    val originalTitle: String = "",
    val description: String = "",
    val typeId: Int = 0,
    val typeName: String = "",
    val typeCode: String = "",
    val ratingKp: Double? = null,
    val ratingImdb: Double? = null,
    val yearFrom: Int = 0,
    val yearTo: Int = 0,
    val ageRestriction: String = "",
    val episodesCount: Int = 0,
    val seasonsCount: Int = 0,
    val imageUrl: String? = null,
    val posterUrl: String? = null,
    val isRegional: Boolean = false,
    val floorHint: String = "",
    val channels: List<SmotrimChannelRef> = emptyList(),
) {
    val bestImageUrl: String?
        get() = posterUrl?.takeIf { it.isNotBlank() } ?: imageUrl?.takeIf { it.isNotBlank() }

    val isAudioProject: Boolean
        get() = typeId in setOf(5, 9, 10) ||
            typeCode in setOf("radiobroadcast", "audiobook", "podcast") ||
            floorHint.contains("Аудио", ignoreCase = true) ||
            floorHint.contains("Подкаст", ignoreCase = true)

    val isMovieOrSeries: Boolean
        get() = typeId in setOf(1, 2, 3, 7) ||
            typeCode in setOf("film", "serial", "multfilm", "spectacle") ||
            floorHint.contains("Фильм", ignoreCase = true) ||
            floorHint.contains("Сериал", ignoreCase = true)

    val yearLabel: String
        get() = when {
            yearFrom > 0 && yearTo > yearFrom -> "$yearFrom–$yearTo"
            yearFrom > 0 -> yearFrom.toString()
            else -> ""
        }

    val effectiveIsRegional: Boolean
        get() = isRegional || channels.any { it.isRegional }
}

@Serializable
data class SmotrimSeasonInfo(
    val seasonId: Int,
    val number: Int,
    val title: String,
    val episodesCount: Int = 0,
) {
    val displayTitle: String
        get() = title.ifBlank { if (number > 0) "Сезон $number" else "Сезон" }
}

@Serializable
data class SmotrimPersonCard(
    val personId: Int,
    val fullName: String,
    val activity: String = "",
    val bio: String = "",
    val avatarUrl: String? = null,
    val brands: List<SmotrimBrandCard> = emptyList(),
)

@Serializable
data class SmotrimBrandDetail(
    val card: SmotrimBrandCard,
    val genres: List<String> = emptyList(),
    val countries: List<String> = emptyList(),
    val seasons: List<SmotrimSeasonInfo> = emptyList(),
    val persons: List<SmotrimPersonCard> = emptyList(),
    val similarBrands: List<SmotrimBrandCard> = emptyList(),
)

@Serializable
data class SmotrimEpisodeCard(
    val episodeId: Long,
    val title: String,
    val number: Int = 0,
    val description: String = "",
    val airDateRaw: String = "",
    val airDateFormatted: String = "",
    val vodPublicId: Long? = null,
    val audioPublicId: Long? = null,
    val directAudioUrl: String = "",
    val durationSec: Int = 0,
    val imageUrl: String? = null,
    val brandId: Int? = null,
    val brandTitle: String = "",
    val isRegional: Boolean = false,
    val channels: List<SmotrimChannelRef> = emptyList(),
) {
    val hasVideoVod: Boolean get() = vodPublicId != null && vodPublicId > 0L
    val hasAudioVod: Boolean get() = (audioPublicId != null && audioPublicId > 0L) || directAudioUrl.isNotBlank()
    val hasPlayableMedia: Boolean get() = hasVideoVod || hasAudioVod

    val effectiveIsRegional: Boolean
        get() = isRegional || channels.any { it.isRegional }

    val displayFullTitle: String
        get() = when {
            brandTitle.isNotBlank() && title.isNotBlank() &&
                !title.startsWith(brandTitle, ignoreCase = true) -> "$brandTitle. $title"
            title.isNotBlank() -> title
            brandTitle.isNotBlank() && number > 0 -> "$brandTitle • Серия $number"
            brandTitle.isNotBlank() -> brandTitle
            number > 0 -> "Выпуск $number"
            else -> "Выпуск #$episodeId"
        }

    val watchWorkId: String?
        get() = when {
            hasVideoVod -> buildSmotrimVideoWorkId(vodPublicId!!)
            audioPublicId != null && audioPublicId > 0L -> buildSmotrimAudioWorkId(audioPublicId)
            else -> null
        }
}

@Serializable
data class SmotrimPlotCard(
    val plotId: Long,
    val title: String,
    val description: String = "",
    val airDateRaw: String = "",
    val airDateFormatted: String = "",
    val vodPublicId: Long? = null,
    val durationSec: Int = 0,
    val imageUrl: String? = null,
    val brandId: Int? = null,
    val brandTitle: String = "",
    val isRegional: Boolean = false,
) {
    val hasVod: Boolean get() = vodPublicId != null && vodPublicId > 0L
    val watchWorkId: String? get() = vodPublicId?.takeIf { it > 0L }?.let(::buildSmotrimVideoWorkId)
    val displayFullTitle: String
        get() = if (brandTitle.isNotBlank() && !title.startsWith(brandTitle, ignoreCase = true)) {
            "$brandTitle: $title"
        } else {
            title
        }
}

@Serializable
data class SmotrimEpgProgram(
    val programId: Long,
    val programName: String,
    val startDateTimeRaw: String,
    val endDateTimeRaw: String,
    val startEpochMs: Long,
    val endEpochMs: Long,
    val startTimeHm: String,
    val endTimeHm: String,
    val durationMinutes: Int,
    val ageRestriction: String = "",
    val genre: String = "",
    val isPremiere: Boolean = false,
    val hasSubtitles: Boolean = false,
    val brandId: Int? = null,
    val brandTitle: String = "",
    val brandEpisodesCount: Int = 0,
    val episodeId: Long? = null,
    val vodPublicId: Long? = null,
    val audioPublicId: Long? = null,
    val directAudioUrl: String = "",
    val imageUrl: String? = null,
    val description: String = "",
) {
    val hasArchiveVod: Boolean get() = vodPublicId != null && vodPublicId > 0L
    val hasAudioArchive: Boolean get() = (audioPublicId != null && audioPublicId > 0L) || directAudioUrl.isNotBlank()
    val hasPlayableBrand: Boolean get() = brandId != null && brandId > 0 && brandEpisodesCount > 0

    fun isLiveAt(nowMs: Long): Boolean =
        startEpochMs > 0L && endEpochMs > startEpochMs && nowMs in startEpochMs until endEpochMs

    fun hasEndedAt(nowMs: Long): Boolean =
        endEpochMs > 0L && nowMs >= endEpochMs

    fun liveProgressAt(nowMs: Long): Float {
        if (startEpochMs <= 0L || endEpochMs <= startEpochMs) return 0f
        return ((nowMs - startEpochMs).toFloat() / (endEpochMs - startEpochMs).toFloat()).coerceIn(0f, 1f)
    }

    val watchWorkId: String?
        get() = when {
            hasArchiveVod -> buildSmotrimVideoWorkId(vodPublicId!!)
            audioPublicId != null && audioPublicId > 0L -> buildSmotrimAudioWorkId(audioPublicId)
            else -> null
        }

    /**
     * Cleans schedule suffixes (`"Екатерина. Фавориты 2018 Серия 1, 2 Х/с"` -> `"Екатерина. Фавориты"`)
     * for 1-click platform search when a FAST/TV slot has no direct VOD ID attached.
     */
    val cleanedSearchTitle: String
        get() {
            val quoted = Regex(""""([^"]{2,80})"""").find(programName)?.groupValues?.getOrNull(1)?.trim()
            val base = if (!quoted.isNullOrBlank() && !quoted.contains("Х/ф") && !quoted.contains("Х/с")) {
                quoted
            } else {
                programName
            }
            return base
                .replace(Regex("""\b(19|20)\d{2}\b.*$"""), "")
                .replace(Regex("""\b(Серия|Сезон|Выпуск|Часть)\b.*$""", RegexOption.IGNORE_CASE), "")
                .replace(Regex("""\b(Х/ф|Х/с|Д/ф|Д/с|М/ф|М/с|Мини-сериал|Телесериал)\b.*$""", RegexOption.IGNORE_CASE), "")
                .replace("\"", " ")
                .replace("«", " ")
                .replace("»", " ")
                .replace(Regex("\\s+"), " ")
                .trim()
                .trimEnd('.', ',', '-', '—')
                .ifBlank { programName.trim() }
        }
}

@Serializable
data class SmotrimEpgDay(
    val dateIso: String,
    val rawLabel: String,
    val displayChipLabel: String,
    val isToday: Boolean,
    val isYesterday: Boolean,
    val isTomorrow: Boolean,
    val programs: List<SmotrimEpgProgram>,
)

@Serializable
data class SmotrimEpisodesPage(
    val episodes: List<SmotrimEpisodeItemAlias>,
    val currentPage: Int,
    val hasMorePages: Boolean,
    val totalCount: Int,
)

typealias SmotrimEpisodeItemAlias = SmotrimEpisodeCard

@Serializable
data class SmotrimHomeShelf(
    val id: String,
    val title: String,
    val subtitle: String = "",
    val category: SmotrimBrandCategory = SmotrimBrandCategory.ALL,
    val brands: List<SmotrimBrandCard> = emptyList(),
)

@Serializable
data class SmotrimSearchTag(
    val title: String,
    val url: String = "",
)

@Serializable
data class SmotrimGlobalSearchResult(
    val query: String = "",
    val suggestedTags: List<SmotrimSearchTag> = emptyList(),
    val moviesAndSeries: List<SmotrimBrandCard> = emptyList(),
    val programs: List<SmotrimBrandCard> = emptyList(),
    val audioBrands: List<SmotrimBrandCard> = emptyList(),
    val episodes: List<SmotrimEpisodeCard> = emptyList(),
    val plots: List<SmotrimPlotCard> = emptyList(),
    val persons: List<SmotrimPersonCard> = emptyList(),
    val channels: List<SmotrimChannelCard> = emptyList(),
) {
    fun filtered(
        hideRegional: Boolean,
        channelIdFilter: Int? = null,
    ): SmotrimGlobalSearchResult {
        fun matchChannel(refs: List<SmotrimChannelRef>): Boolean =
            channelIdFilter == null || refs.any { it.id == channelIdFilter }

        return copy(
            moviesAndSeries = moviesAndSeries.filter { (!hideRegional || !it.effectiveIsRegional) && matchChannel(it.channels) },
            programs = programs.filter { (!hideRegional || !it.effectiveIsRegional) && matchChannel(it.channels) },
            audioBrands = audioBrands.filter { (!hideRegional || !it.effectiveIsRegional) && matchChannel(it.channels) },
            episodes = episodes.filter { (!hideRegional || !it.effectiveIsRegional) && matchChannel(it.channels) },
            plots = plots.filter { !hideRegional || !it.isRegional },
            channels = channels.filter { (!hideRegional || !it.isRegional) && (channelIdFilter == null || it.channelId == channelIdFilter) },
        )
    }

    val totalCount: Int
        get() = moviesAndSeries.size + programs.size + audioBrands.size +
            episodes.size + plots.size + persons.size + channels.size
}

@Serializable
data class PlayableMediaItem(
    val workId: String,
    val title: String,
    val subtitle: String = "",
    val streamUrl: String,
    val directMp4OrMp3Url: String = "",
    val posterUrl: String? = null,
    val isLive: Boolean = false,
    val isAudio: Boolean = false,
    val isLocalFile: Boolean = false,
    val startPositionMs: Long = 0L,
    val durationSec: Int = 0,
    val brandId: Int? = null,
    val httpHeaders: Map<String, String> = emptyMap(),
)

@Serializable
data class PlaybackSession(
    val items: List<PlayableMediaItem>,
    val initialIndex: Int = 0,
)

@Serializable
data class WatchProgressRecord(
    val workId: String,
    val title: String,
    val subtitle: String = "",
    val posterUrl: String? = null,
    val brandId: Int? = null,
    val positionMs: Long,
    val durationMs: Long,
    val isAudio: Boolean = false,
    val updatedAtMs: Long = System.currentTimeMillis(),
) {
    val progressFraction: Float
        get() = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f

    val isCompleted: Boolean
        get() = durationMs > 0L && positionMs >= (durationMs * 92L) / 100L

    val remainingMinutes: Int
        get() = if (durationMs > positionMs) (((durationMs - positionMs) + 59_999L) / 60_000L).toInt() else 0
}

@Serializable
enum class FavoriteKind { BRAND, CHANNEL, PERSON }

@Serializable
data class FavoriteRecord(
    val key: String, // "brand:21865", "channel:4", "person:1106"
    val kind: FavoriteKind,
    val entityId: Int,
    val title: String,
    val subtitle: String = "",
    val imageUrl: String? = null,
    val isAudio: Boolean = false,
    val addedAtMs: Long = System.currentTimeMillis(),
)

@Serializable
data class WatchlistRecord(
    val workId: String, // "brand:58531" or "smotrim_video:3091980" or "smotrim_audio:2363630"
    val brandId: Int? = null,
    val publicId: Long? = null,
    val isAudio: Boolean = false,
    val title: String,
    val subtitle: String = "",
    val imageUrl: String? = null,
    val durationSec: Int = 0,
    val addedAtMs: Long = System.currentTimeMillis(),
)

@Serializable
enum class LocalDownloadStatus(val labelRu: String) {
    QUEUED("В очереди"),
    DOWNLOADING("Загружается"),
    PAUSED("Пауза"),
    COMPLETED("Сохранено"),
    FAILED("Ошибка"),
}

@Serializable
data class LocalDownloadRecord(
    val downloadId: String, // "video:3091980:1080" or "audio:2363630"
    val publicId: Long,
    val isAudio: Boolean = false,
    val brandId: Int? = null,
    val brandTitle: String = "",
    val episodeTitle: String,
    val qualityLabel: String = "1080p",
    val sourceUrl: String = "",
    val filePath: String = "",
    val safUriString: String = "",
    val imageUrl: String? = null,
    val durationSec: Int = 0,
    val downloadedBytes: Long = 0L,
    val totalBytes: Long = 0L,
    val speedBytesPerSec: Long = 0L,
    val status: LocalDownloadStatus = LocalDownloadStatus.QUEUED,
    val errorMessage: String = "",
    val createdAtMs: Long = System.currentTimeMillis(),
    val updatedAtMs: Long = System.currentTimeMillis(),
) {
    val progressFraction: Float
        get() = if (totalBytes > 0L) (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else 0f

    val displayTitle: String
        get() = when {
            brandTitle.isNotBlank() && episodeTitle.isNotBlank() &&
                !episodeTitle.startsWith(brandTitle, ignoreCase = true) -> "$brandTitle. $episodeTitle"
            episodeTitle.isNotBlank() -> episodeTitle
            else -> brandTitle
        }

    val watchWorkId: String
        get() = if (isAudio) buildSmotrimAudioWorkId(publicId) else buildSmotrimVideoWorkId(publicId)
}
