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
    RED("Красная (A)", "В Кинозале/Фонотеке: смена вида (Постеры/Список) • Вне: боковое меню ТВ", "PROG_RED / F9 / код 398"),
    GREEN("Зелёная (B)", "В Кинозале/Фонотеке: панель фильтров • Вне: переход в Кинозал", "PROG_GREEN / F10 / код 399"),
    YELLOW("Жёлтая (C)", "В Кинозале/Фонотеке: сортировка • Вне: переход в Загрузки", "PROG_YELLOW / F11 / код 400"),
    BLUE("Синяя (D)", "Быстрый поиск (в Кинозале/Фонотеке — внутри раздела, иначе глобальный)", "PROG_BLUE / F12 / код 401"),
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
    AUDIOBOOKS(9, "Аудиокниги", "Аудиокниги", isAudioCategory = true),
    AUDIO_SPECTACLES(11, "Аудиоспектакли и постановки", "Радиоспектакли", isAudioCategory = true),
    PODCASTS(10, "Подкасты", "Подкасты", isAudioCategory = true),
    RADIO_PROGRAMS(5, "Радиопередачи", "Радиопрограммы", isAudioCategory = true),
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
    val freeEpisodesCount: Int = 0,
    val isFreeContent: Boolean = true,
    val genres: List<String> = emptyList(),
    val countries: List<String> = emptyList(),
    val studios: List<String> = emptyList(),
    val imageUrl: String? = null,
    val posterUrl: String? = null,
    val isRegional: Boolean = false,
    val floorHint: String = "",
    val channels: List<SmotrimChannelRef> = emptyList(),
) {
    val bestImageUrl: String?
        get() = posterUrl?.takeIf { it.isNotBlank() } ?: imageUrl?.takeIf { it.isNotBlank() }

    val isAudioProject: Boolean
        get() = typeId in setOf(5, 9, 10, 11) ||
            typeCode in setOf("radiobroadcast", "audiobook", "podcast", "audiospectacle") ||
            floorHint.contains("Аудио", ignoreCase = true) ||
            floorHint.contains("Подкаст", ignoreCase = true)

    val isAudioBookOrPlay: Boolean
        get() = typeId in setOf(9, 11) ||
            typeCode in setOf("audiobook", "audiospectacle") ||
            title.contains("Читает ", ignoreCase = true) ||
            title.contains("Радиоспектакл", ignoreCase = true) ||
            (isAudioProject && genres.any {
                it.contains("литератур", ignoreCase = true) ||
                    it.contains("классик", ignoreCase = true) ||
                    it.contains("спектакл", ignoreCase = true) ||
                    it.contains("пьес", ignoreCase = true) ||
                    it.contains("роман", ignoreCase = true) ||
                    it.contains("сказк", ignoreCase = true)
            })

    val isAudioSpectacle: Boolean
        get() = typeId == 11 ||
            typeCode.equals("audiospectacle", ignoreCase = true) ||
            typeName.contains("Аудиоспектакл", ignoreCase = true) ||
            title.contains("радиоспектакл", ignoreCase = true) ||
            title.contains("моноспектакл", ignoreCase = true) ||
            (isAudioProject && genres.any {
                it.equals("Спектакли", ignoreCase = true) ||
                    it.equals("Пьесы", ignoreCase = true) ||
                    it.equals("Моноспектакли", ignoreCase = true)
            })

    val narratorLabel: String
        get() {
            val m = Regex(
                """(?:Читает|Читают|Исполняет|Моноспектакль)\s+([А-ЯЁA-Z][А-ЯЁа-яёA-Za-z\.\-\s]{2,42})""",
            ).find(title) ?: Regex(
                """(?:Читает|Читают|Исполняет)\s+([А-ЯЁA-Z][А-ЯЁа-яёA-Za-z\.\-\s]{2,42})""",
            ).find(description)
            return m?.groupValues?.getOrNull(1)?.trim()?.trimEnd('.', ',', ';').orEmpty()
        }

    val isSpectacle: Boolean
        get() = typeId == 7 ||
            typeCode.equals("spectacle", ignoreCase = true) ||
            typeName.contains("Спектакл", ignoreCase = true) ||
            genres.any {
                it.equals("Балет", ignoreCase = true) ||
                    it.equals("Опера", ignoreCase = true) ||
                    it.contains("спектакл", ignoreCase = true)
            }

    val isDocumentary: Boolean
        get() = genres.any { it.contains("Документ", ignoreCase = true) } ||
            typeName.contains("Документ", ignoreCase = true) ||
            floorHint.contains("Документ", ignoreCase = true)

    val isCartoon: Boolean
        get() = typeId == 2 ||
            typeCode.equals("multfilm", ignoreCase = true) ||
            typeName.contains("Мульт", ignoreCase = true)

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

    val compactCountriesLabel: String
        get() = countries
            .map(::normalizeCountryNameRu)
            .filter { it.isNotBlank() }
            .distinct()
            .take(2)
            .joinToString(", ")

    val primaryStudioLabel: String
        get() = studios.firstOrNull { it.isNotBlank() }.orEmpty()

    val effectiveIsRegional: Boolean
        get() = isRegional || channels.any { it.isRegional }
}

fun normalizeCountryNameRu(raw: String): String {
    val t = raw.trim()
    return when {
        t.equals("Союз Советских Социалистических республик", ignoreCase = true) ||
            t.equals("Союз Советских Социалистических Республик", ignoreCase = true) -> "СССР"
        t.equals("Российская Федерация", ignoreCase = true) -> "Россия"
        t.equals("Соединенные Штаты Америки", ignoreCase = true) ||
            t.equals("Соединённые Штаты Америки", ignoreCase = true) -> "США"
        else -> t
    }
}

@Serializable
enum class CinemaFormatTab(
    val titleRu: String,
    val subtitleRu: String,
    val baseCatalogUrl: String?,
) {
    COLLECTIONS("Подборки", "Золотой фонд кино, премьеры, экранизации и театр", null),
    MOVIES("Фильмы", "Художественное полнометражное кино", "/movie"),
    SERIES("Сериалы", "Многосерийные фильмы, детективы и телероманы", "/serials"),
    SPECTACLES("Спектакли", "Театр, опера, балет и телеспектакли", null),
    DOCUMENTARIES("Документальное", "Документальные фильмы, история, наука и биографии", "/movie/documentaries"),
    CARTOONS("Мультфильмы", "Советская и российская анимация", "/animation"),
}

@Serializable
enum class CinemaEraPreset(
    val labelRu: String,
    val minYear: Int?,
    val maxYear: Int?,
    val preferUssrSlug: Boolean = false,
) {
    ALL("Все годы", null, null),
    SOVIET_ALL("Советское (до 1991)", 1910, 1991, preferUssrSlug = true),
    SOVIET_30_50("1930–50-е", 1920, 1959, preferUssrSlug = true),
    SOVIET_60S("1960-е", 1960, 1969, preferUssrSlug = true),
    SOVIET_70S("1970-е", 1970, 1979, preferUssrSlug = true),
    SOVIET_80S("1980-е", 1980, 1991, preferUssrSlug = true),
    ERA_1992_2009("1992–2009", 1992, 2009),
    ERA_2010S("2010-е", 2010, 2019),
    ERA_2020_NOW("2020–2026", 2020, 2030),
    ;

    fun matchesYear(yearFrom: Int, yearTo: Int = 0): Boolean {
        if (minYear == null && maxYear == null) return true
        val y = if (yearFrom > 0) yearFrom else yearTo
        if (y <= 0) return false
        if (minYear != null && y < minYear) return false
        if (maxYear != null && y > maxYear) return false
        return true
    }
}

@Serializable
enum class CinemaRatingFilter(
    val labelRu: String,
    val minKp: Double,
) {
    ANY("Любой КП", 0.0),
    KP_7_PLUS("КП 7.0+", 7.0),
    KP_7_5_PLUS("КП 7.5+", 7.5),
    KP_8_PLUS("КП 8.0+", 8.0),
}

@Serializable
enum class CinemaEpisodesFormatFilter(val labelRu: String) {
    ALL("Любой хронометраж"),
    SINGLE("Односерийные (1 сер.)"),
    MINI_SERIES("Мини-сериалы (2–4 сер.)"),
    MULTI_SERIES("Многосерийные (5+ сер.)"),
    ;

    fun matches(episodesCount: Int): Boolean = when (this) {
        ALL -> true
        SINGLE -> episodesCount <= 1
        MINI_SERIES -> episodesCount in 2..4
        MULTI_SERIES -> episodesCount >= 5
    }
}

@Serializable
enum class CinemaSortMode(
    val labelRu: String,
    val shortRu: String,
) {
    POPULAR("По популярности на «Смотрим»", "Популярные"),
    RATING_KP_DESC("По рейтингу Кинопоиска (КП ↓)", "Рейтинг КП ↓"),
    YEAR_DESC("По году выпуска (сначала новые)", "Сначала новые"),
    YEAR_ASC("По году выпуска (сначала классика)", "Сначала классика"),
    TITLE_ASC("По алфавиту (А–Я)", "А–Я"),
}

@Serializable
enum class CinemaViewMode(val labelRu: String) {
    POSTER_GRID("Постеры"),
    DETAILED_LIST("Список"),
}

@Serializable
data class CinemaFacetOption(
    val name: String,
    val url: String,
    val isSelected: Boolean = false,
)

@Serializable
data class CinemaFacetGroup(
    val key: String,
    val placeholder: String,
    val options: List<CinemaFacetOption> = emptyList(),
) {
    val selectedOption: CinemaFacetOption?
        get() = options.firstOrNull { it.isSelected }
}

@Serializable
data class CinemaCatalogPage(
    val title: String = "",
    val currentUrl: String = "",
    val nextPageUrl: String? = null,
    val currentPage: Int = 1,
    val totalCount: Int = 0,
    val hasMorePages: Boolean = false,
    val facets: List<CinemaFacetGroup> = emptyList(),
    val brands: List<SmotrimBrandCard> = emptyList(),
)

@Serializable
data class CinemaCuratedShelf(
    val id: String,
    val title: String,
    val subtitle: String = "",
    val targetTab: CinemaFormatTab = CinemaFormatTab.MOVIES,
    val targetFilterUrl: String? = null,
    val targetEra: CinemaEraPreset = CinemaEraPreset.ALL,
    val brands: List<SmotrimBrandCard> = emptyList(),
)

enum class PersonFilmographyTab(val titleRu: String) {
    ALL("Все"),
    MOVIES_AND_SERIES("Фильмы и сериалы"),
    SPECTACLES("Спектакли"),
    PHONOTEKA("Фонотека (аудио)"),
    DOCS_AND_PROGRAMS("Документальное и передачи"),
}

enum class EpisodeSortOrder(val labelRu: String, val shortRu: String) {
    NEWEST_FIRST("Сначала свежие выпуски", "Новые ↓"),
    CHRONOLOGICAL_ASC("По порядку с 1-й главы / части", "С 1-й главы ↑"),
}

@Serializable
enum class PhonotekaFormatTab(
    val titleRu: String,
    val subtitleRu: String,
    val baseCatalogUrl: String?,
) {
    COLLECTIONS("Подборки", "Золотой радиофонд СССР, радиоспектакли, великие чтецы и классика", null),
    AUDIOBOOKS("Аудиокниги", "Классическая и современная проза, романы, повести, поэзия и сказки", "/audiobooks"),
    RADIO_PLAYS("Радиоспектакли", "Аудиоспектакли, пьесы, моноспектакли и постановки радиотеатра", null),
    LITERATURE("Литература", "Литературные чтения, сериалы и рассказы Радио Культура и Радио России", "/podcast?filter&genre=literature"),
    PODCASTS("Подкасты", "Авторские аудиоциклы: история, культура, наука, музыка и искусство", "/podcast"),
    RADIO_CYCLES("Радиоциклы", "Архивные и авторские передачи Радио Культура, Радио России и Маяка", null),
}

@Serializable
enum class PhonotekaEraPreset(
    val labelRu: String,
    val minYear: Int?,
    val maxYear: Int?,
    val preferUssrSlug: Boolean = false,
) {
    ALL("Все годы", null, null),
    GOSTELERADIO_USSR("Гостелерадиофонд СССР (до 1991)", 1910, 1991, preferUssrSlug = true),
    USSR_40_60("1940–60-е", 1930, 1969, preferUssrSlug = true),
    USSR_70_80("1970–80-е", 1970, 1991, preferUssrSlug = true),
    ERA_1992_2019("1992–2019", 1992, 2019),
    ERA_2020_NOW("2020–2026", 2020, 2030),
    ;

    fun matchesYear(yearFrom: Int, yearTo: Int = 0): Boolean {
        if (minYear == null && maxYear == null) return true
        val y = if (yearFrom > 0) yearFrom else yearTo
        if (y <= 0) return false
        if (minYear != null && y < minYear) return false
        if (maxYear != null && y > maxYear) return false
        return true
    }
}

@Serializable
enum class PhonotekaChaptersFilter(val labelRu: String) {
    ALL("Любой объём"),
    SINGLE("Одночастные постановки (1 ч.)"),
    CHAPTERS_2_10("По главам (2–10 ч.)"),
    LARGE_11_PLUS("Большие книги и циклы (11+ ч.)"),
    ;

    fun matches(episodesCount: Int): Boolean = when (this) {
        ALL -> true
        SINGLE -> episodesCount <= 1
        CHAPTERS_2_10 -> episodesCount in 2..10
        LARGE_11_PLUS -> episodesCount >= 11
    }
}

@Serializable
enum class PhonotekaStationFilter(
    val labelRu: String,
    val keyword: String,
    val isUssrFund: Boolean = false,
) {
    ALL("Все источники", ""),
    GOSTELERADIO("Гостелерадиофонд (СССР)", "СССР", isUssrFund = true),
    RADIO_KULTURA("Радио Культура", "Радио Культура"),
    RADIO_ROSSII("Радио России", "Радио России"),
    RADIO_MAYAK("Радио Маяк", "Маяк"),
    VESTI_FM("Вести FM", "Вести FM"),
    ;

    fun matches(brand: SmotrimBrandCard): Boolean = when {
        this == ALL -> true
        isUssrFund -> brand.compactCountriesLabel.contains("СССР", ignoreCase = true) ||
            (brand.yearFrom in 1920..1991)
        else -> brand.channels.any { it.title.contains(keyword, ignoreCase = true) }
    }
}

@Serializable
enum class PhonotekaSortMode(
    val labelRu: String,
    val shortRu: String,
) {
    POPULAR("По популярности на «Смотрим»", "Популярные"),
    YEAR_ASC("Сначала золотой фонд и старые записи (год ↑)", "Сначала классика"),
    YEAR_DESC("Сначала свежие записи (год ↓)", "Сначала новые"),
    CHAPTERS_DESC("По количеству глав / выпусков ↓", "По главам ↓"),
    TITLE_ASC("По алфавиту (А–Я)", "А–Я"),
}

@Serializable
data class PhonotekaCuratedShelf(
    val id: String,
    val title: String,
    val subtitle: String = "",
    val targetTab: PhonotekaFormatTab = PhonotekaFormatTab.AUDIOBOOKS,
    val targetFilterUrl: String? = null,
    val targetEra: PhonotekaEraPreset = PhonotekaEraPreset.ALL,
    val brands: List<SmotrimBrandCard> = emptyList(),
)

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

    /**
     * Extracts an explicit episode/chapter/part number from `title` (digits like "Часть 3", "Глава 12", "1.",
     * Roman numerals "Часть IV", or Russian ordinal words like "Первая серия" .. "Тридцать девятая серия").
     * Note: intentionally prioritizes `title` over `number` because some Smotrim archive uploads (e.g. "Метель")
     * have scrambled CMS `number` values while `title` ("Первая серия" .. "Четвертая серия") is exact.
     */
    fun extractTitleSequenceNumber(): Int? = parseRussianEpisodeSequenceFromTitle(title)

    /**
     * Strips redundant `parentBrandTitle` prefix from `title` so inside a project card (or alongside a brand eyebrow)
     * every part shows its actual distinguishing name ("Первая серия", "Часть 1", etc.) instead of clipping after 70 chars.
     */
    fun cleanLocalTitle(parentBrandTitle: String = ""): String {
        val raw = title.trim()
        if (raw.isEmpty()) return ""
        val brand = parentBrandTitle.trim().ifBlank { brandTitle.trim() }
        if (brand.isEmpty()) return raw
        if (raw.equals(brand, ignoreCase = true)) return ""

        val candidatePrefixes = buildList {
            add(brand)
            // Also try core work title before ". Читает ..." or ". Радиоспектакль"
            val beforeReader = brand.replace(
                Regex("""[\.\s]+(?:Читает|Читают|Исполняет|Радиоспектакль|Аудиоспектакль|Моноспектакль).*$""", RegexOption.IGNORE_CASE),
                "",
            ).trim()
            if (beforeReader.length >= 5 && !beforeReader.equals(brand, ignoreCase = true)) {
                add(beforeReader)
            }
        }

        for (pref in candidatePrefixes) {
            if (raw.startsWith(pref, ignoreCase = true)) {
                val rem = raw.substring(pref.length)
                    .trimStart(' ', '.', ',', ':', ';', '-', '–', '—', '•', '/')
                    .trim()
                if (rem.isEmpty()) return ""
                if (rem.length >= 2) return rem
            }
        }
        return raw
    }

    /**
     * Formats a clear, non-repetitive title for an episode/chapter row inside `BrandDetailOverlayScreen`.
     */
    fun formatInsideBrandTitle(
        parentBrandTitle: String,
        isMultiPartBrand: Boolean,
        isAudioBookOrPlay: Boolean,
        resolvedPartNumber: Int?,
    ): String {
        val local = cleanLocalTitle(parentBrandTitle)
        if (!isMultiPartBrand) {
            return local.ifBlank { title.ifBlank { parentBrandTitle.ifBlank { "Выпуск" } } }
        }
        val unitWord = if (isAudioBookOrPlay) "Часть" else "Выпуск"
        if (local.isBlank()) {
            return when {
                resolvedPartNumber != null && resolvedPartNumber > 0 -> "$unitWord $resolvedPartNumber"
                airDateFormatted.isNotBlank() -> "$unitWord от ${airDateFormatted.substringBefore(' ')}"
                else -> unitWord
            }
        }
        if (resolvedPartNumber != null && resolvedPartNumber > 0) {
            val alreadyStartsWithNumberedUnit = Regex(
                """^(?:част[ьи]|глав[аы]|сери[яи]|выпуск|книг[аи]|том|действи[ея]|акт|№|#|\d+\b)""",
                RegexOption.IGNORE_CASE,
            ).containsMatchIn(local)
            if (!alreadyStartsWithNumberedUnit) {
                return "$unitWord $resolvedPartNumber • $local"
            }
        }
        return local
    }

    /**
     * Concise playback / history title that puts the chapter/part name FIRST when `brandTitle` is long,
     * so 2-line cards in Watch History, Downloads, and Home "Continue Watching" never look identical.
     */
    fun concisePlaybackTitle(fallbackBrandTitle: String = ""): String {
        val bTitle = brandTitle.ifBlank { fallbackBrandTitle }.trim()
        val local = cleanLocalTitle(bTitle)
        val seq = extractTitleSequenceNumber()
        return when {
            bTitle.isBlank() -> title.ifBlank { if (number > 0) "Выпуск $number" else "Выпуск #$episodeId" }
            local.isNotBlank() && bTitle.length > 28 -> "$local — $bTitle"
            local.isNotBlank() -> "$bTitle • $local"
            seq != null -> "Часть $seq — $bTitle"
            else -> displayFullTitle
        }
    }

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

private val EXPLICIT_PART_NUM_REGEX = Regex(
    """(?:част[ьи]|глав[аы]|сери[яи]|выпуск|книг[аи]|том|действи[ея]|акт|передач[аи]|урок|лекци[яи]|№|#)\s*(\d{1,4})(?=$|[^0-9])""",
    RegexOption.IGNORE_CASE,
)
private val LEADING_PART_NUM_REGEX = Regex(
    """^\s*(\d{1,3})\s*(?:-[а-яё]{1,3}(?=$|[^а-яёa-z0-9])|[\.\)\-–—:])""",
    RegexOption.IGNORE_CASE,
)
private val TRAILING_PART_NUM_REGEX = Regex("""(?:^|[\.\-–—\s])(\d{1,3})\s*$""")
private val ROMAN_PART_REGEX = Regex(
    """(?:част[ьи]|глав[аы]|книг[аи]|том|действи[ея]|акт)\s+(X{0,2}(?:IX|IV|V?I{0,3}))(?=$|[^A-Za-zА-ЯЁа-яё0-9])""",
    RegexOption.IGNORE_CASE,
)

private val RUSSIAN_TEENS_AND_TENS_EXACT = listOf(
    "одиннадцат" to 11,
    "двенадцат" to 12,
    "тринадцат" to 13,
    "четырнадцат" to 14,
    "пятнадцат" to 15,
    "шестнадцат" to 16,
    "семнадцат" to 17,
    "восемнадцат" to 18,
    "девятнадцат" to 19,
    "двадцат" to 20,
    "тридцат" to 30,
    "сороков" to 40,
    "пятидесят" to 50,
    "десят" to 10,
)

private val RUSSIAN_COMPOUND_TENS = listOf(
    "пятьдесят" to 50,
    "сорок" to 40,
    "тридцать" to 30,
    "двадцать" to 20,
)

private val RUSSIAN_UNIT_ORDINALS = listOf(
    "перв" to 1,
    "втор" to 2,
    "трет" to 3,
    "четверт" to 4,
    "четвёрт" to 4,
    "пят" to 5,
    "шест" to 6,
    "седьм" to 7,
    "восьм" to 8,
    "девят" to 9,
)

internal fun parseRussianEpisodeSequenceFromTitle(rawTitle: String): Int? {
    val t = rawTitle.trim()
    if (t.isEmpty()) return null

    EXPLICIT_PART_NUM_REGEX.find(t)?.groupValues?.getOrNull(1)?.toIntOrNull()?.takeIf { it > 0 }?.let { return it }
    LEADING_PART_NUM_REGEX.find(t)?.groupValues?.getOrNull(1)?.toIntOrNull()?.takeIf { it > 0 }?.let { return it }

    val lower = t.lowercase()
    for ((tenWord, tenVal) in RUSSIAN_COMPOUND_TENS) {
        val idx = lower.indexOf(tenWord)
        if (idx >= 0) {
            val after = lower.substring(idx + tenWord.length).trimStart()
            for ((unitStem, unitVal) in RUSSIAN_UNIT_ORDINALS) {
                if (after.startsWith(unitStem)) {
                    return tenVal + unitVal
                }
            }
        }
    }
    for ((stem, num) in RUSSIAN_TEENS_AND_TENS_EXACT) {
        if (Regex("""(?:^|[^а-яёa-z0-9])$stem[а-яё]*(?=$|[^а-яёa-z0-9])""").containsMatchIn(lower)) {
            return num
        }
    }
    for ((stem, num) in RUSSIAN_UNIT_ORDINALS) {
        if (Regex("""(?:^|[^а-яёa-z0-9])$stem(?:ая|ый|ое|ые|ой|ей|ью|ья|ье|ьи|ий|ую|ого|ьего|ому|ьему)(?=$|[^а-яёa-z0-9])""").containsMatchIn(lower)) {
            return num
        }
    }

    ROMAN_PART_REGEX.find(t)?.groupValues?.getOrNull(1)?.uppercase()?.takeIf { it.isNotEmpty() }?.let { roman ->
        romanToIntSmall(roman)?.takeIf { it > 0 }?.let { return it }
    }

    TRAILING_PART_NUM_REGEX.find(t)?.groupValues?.getOrNull(1)?.toIntOrNull()
        ?.takeIf { it in 1..250 }
        ?.let { return it }

    return null
}

private fun romanToIntSmall(roman: String): Int? {
    val vals = mapOf('I' to 1, 'V' to 5, 'X' to 10)
    var total = 0
    var prev = 0
    for (ch in roman.reversed()) {
        val v = vals[ch] ?: return null
        if (v < prev) total -= v else total += v
        prev = v
    }
    return total.takeIf { it > 0 }
}
