package com.rusmotrim.app.data.api

import com.rusmotrim.app.data.model.CinemaCatalogPage
import com.rusmotrim.app.data.model.CinemaCuratedShelf
import com.rusmotrim.app.data.model.CinemaEraPreset
import com.rusmotrim.app.data.model.CinemaFacetGroup
import com.rusmotrim.app.data.model.CinemaFacetOption
import com.rusmotrim.app.data.model.CinemaFormatTab
import com.rusmotrim.app.data.model.PhonotekaCuratedShelf
import com.rusmotrim.app.data.model.PhonotekaEraPreset
import com.rusmotrim.app.data.model.PhonotekaFormatTab
import com.rusmotrim.app.data.model.SmotrimBrandCard
import com.rusmotrim.app.data.model.SmotrimBrandCategory
import com.rusmotrim.app.data.model.SmotrimBrandDetail
import com.rusmotrim.app.data.model.SmotrimChannelCard
import com.rusmotrim.app.data.model.SmotrimChannelGroup
import com.rusmotrim.app.data.model.SmotrimChannelRef
import com.rusmotrim.app.data.model.SmotrimDirectMediaLink
import com.rusmotrim.app.data.model.SmotrimEpgDay
import com.rusmotrim.app.data.model.SmotrimEpgProgram
import com.rusmotrim.app.data.model.SmotrimEpisodeCard
import com.rusmotrim.app.data.model.SmotrimEpisodesPage
import com.rusmotrim.app.data.model.SmotrimGlobalSearchResult
import com.rusmotrim.app.data.model.SmotrimHomeShelf
import com.rusmotrim.app.data.model.SmotrimLiveStream
import com.rusmotrim.app.data.model.SmotrimPersonCard
import com.rusmotrim.app.data.model.SmotrimPlotCard
import com.rusmotrim.app.data.model.SmotrimSearchTag
import com.rusmotrim.app.data.model.SmotrimSeasonInfo
import com.rusmotrim.app.data.model.SmotrimVodStreams
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.security.MessageDigest
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.concurrent.TimeUnit

data class SmotrimBrandsPage(
    val brands: List<SmotrimBrandCard>,
    val currentPage: Int,
    val hasMorePages: Boolean,
    val totalCount: Int,
)

data class SmotrimChannelScheduleBundle(
    val epgDays: List<SmotrimEpgDay> = emptyList(),
    val latestEpisodes: List<SmotrimEpisodeCard> = emptyList(),
)

/**
 * Full-platform public API client for «Смотрим» (ВГТРК):
 * - `apis.smotrim.ru/graphql?page=<op>&body=<md5(query)>&vars=<md5(varsJson)>` (strict MD5 CDN signature without `nocache=1`)
 * - `player-api.smotrim.ru/api/v1/channel/{id}` (Live HD TV, Smotrim 100% channels, Radio VGRTK)
 * - `player-api.smotrim.ru/api/v1/video/{publicId}` (HLS VOD + signed 1080p/720p/540p MP4 direct links)
 * - `player-api.smotrim.ru/api/v1/audio/{publicId}` (Podcasts, Radio broadcasts, Audiobooks MP3 streams)
 */
class SmotrimPlatformRepository(
    val httpClient: OkHttpClient = buildDefaultHttpClient(),
) {

    private fun Request.Builder.applySmotrimHeaders(): Request.Builder = this
        .header("User-Agent", SMOTRIM_USER_AGENT)
        .header("Origin", SMOTRIM_ORIGIN)
        .header("Referer", SMOTRIM_REFERER)
        .header("Accept", "application/json")

    private fun executeGraphQlSync(
        operationName: String,
        query: String,
        variablesObj: JsonObject,
    ): String {
        val variablesJson = compactJson.encodeToString(JsonObject.serializer(), variablesObj)
        val url = buildGraphQlUrl(
            operationName = operationName,
            query = query,
            variablesJson = variablesJson,
        )
        val payloadObj = buildJsonObject {
            put("operationName", JsonPrimitive(operationName))
            put("variables", variablesObj)
            put("query", JsonPrimitive(query))
        }
        val payloadBytes = compactJson.encodeToString(JsonObject.serializer(), payloadObj)
            .toRequestBody(JSON_MEDIA_TYPE)
        val req = Request.Builder()
            .url(url)
            .applySmotrimHeaders()
            .post(payloadBytes)
            .build()
        httpClient.newCall(req).execute().use { resp ->
            val bodyText = resp.body.string()
            if (!resp.isSuccessful) {
                error("Ошибка GraphQL $operationName (HTTP ${resp.code})")
            }
            return bodyText
        }
    }

    /**
     * Global multi-entity search across the entire Smotrim platform:
     * combines structured `SearchFloors` (Movies/Series, Programs, Audio/Podcasts, Episodes, News Plots, Persons, Channels, Tags)
     * with deep `episodesFilter` search so exact episode titles are always found.
     * If a compound multi-title EPG slot (e.g. "Зимняя сказка. Терем-теремок. Падал прошлогодний снег") returns 0 hits,
     * automatically splits into individual sub-titles and merges results + suggested tags.
     */
    suspend fun searchGlobal(
        query: String,
        firstEpisodes: Int = 40,
        page: Int = 1,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): Result<SmotrimGlobalSearchResult> = withContext(Dispatchers.IO) {
        runCatching {
            val clean = query.trim()
            if (clean.isEmpty()) return@runCatching SmotrimGlobalSearchResult()

            val primary = searchSingleQueryInternal(clean, firstEpisodes = firstEpisodes, page = page, zoneId = zoneId)
            if (primary.totalCount > 0) {
                return@runCatching primary
            }

            val segments = splitCompoundProgramQuery(clean)
            if (segments.size < 2) {
                return@runCatching primary
            }

            val subResults = coroutineScope {
                segments.map { seg ->
                    async {
                        runCatching {
                            searchSingleQueryInternal(seg, firstEpisodes = 20, page = 1, zoneId = zoneId)
                        }.getOrDefault(SmotrimGlobalSearchResult(query = seg))
                    }
                }.map { it.await() }
            }

            val segmentTags = segments.map { SmotrimSearchTag(title = it) }
            SmotrimGlobalSearchResult(
                query = clean,
                suggestedTags = (segmentTags + subResults.flatMap { it.suggestedTags })
                    .distinctBy { it.title.lowercase() },
                moviesAndSeries = subResults.flatMap { it.moviesAndSeries }.distinctBy { it.brandId },
                programs = subResults.flatMap { it.programs }.distinctBy { it.brandId },
                audioBrands = subResults.flatMap { it.audioBrands }.distinctBy { it.brandId },
                episodes = subResults.flatMap { it.episodes }.distinctBy { ep ->
                    when {
                        ep.vodPublicId != null && ep.vodPublicId > 0L -> "v:${ep.vodPublicId}"
                        ep.audioPublicId != null && ep.audioPublicId > 0L -> "a:${ep.audioPublicId}"
                        else -> "e:${ep.episodeId}"
                    }
                },
                plots = subResults.flatMap { it.plots }.distinctBy { it.plotId },
                persons = subResults.flatMap { it.persons }.distinctBy { it.personId },
                channels = subResults.flatMap { it.channels }.distinctBy { it.channelId },
            )
        }
    }

    private suspend fun searchSingleQueryInternal(
        clean: String,
        firstEpisodes: Int,
        page: Int,
        zoneId: ZoneId,
    ): SmotrimGlobalSearchResult = coroutineScope {
        val floorsDeferred = async {
            runCatching {
                val vars = buildJsonObject {
                    put("text", JsonPrimitive(clean))
                }
                val raw = executeGraphQlSync(
                    operationName = OP_SEARCH_FLOORS,
                    query = QUERY_GLOBAL_SEARCH_FLOORS,
                    variablesObj = vars,
                )
                parseGlobalSearchFloorsJson(raw, query = clean, zoneId = zoneId)
            }.getOrDefault(SmotrimGlobalSearchResult(query = clean))
        }

        val episodesDeferred = async {
            runCatching {
                val vars = buildJsonObject {
                    put("query", JsonPrimitive(clean))
                    put("first", JsonPrimitive(firstEpisodes.coerceIn(1, 60)))
                    put("page", JsonPrimitive(page.coerceAtLeast(1)))
                }
                val raw = executeGraphQlSync(
                    operationName = OP_EPISODES_SEARCH,
                    query = QUERY_SEARCH_EPISODES,
                    variablesObj = vars,
                )
                parseEpisodesQueryJson(raw, zoneId = zoneId).episodes
            }.getOrDefault(emptyList())
        }

        val floors = floorsDeferred.await()
        val deepEpisodes = episodesDeferred.await()

        val mergedEpisodes = (floors.episodes + deepEpisodes)
            .distinctBy { ep ->
                when {
                    ep.vodPublicId != null && ep.vodPublicId > 0L -> "v:${ep.vodPublicId}"
                    ep.audioPublicId != null && ep.audioPublicId > 0L -> "a:${ep.audioPublicId}"
                    else -> "e:${ep.episodeId}"
                }
            }

        floors.copy(episodes = mergedEpisodes)
    }

    /**
     * Loads Home showcase shelves across all key content verticals of Smotrim in parallel.
     */
    suspend fun fetchHomeShelves(
        hideRegional: Boolean = true,
    ): Result<List<SmotrimHomeShelf>> = withContext(Dispatchers.IO) {
        runCatching {
            coroutineScope {
                val popularDef = async {
                    runCatching {
                        val raw = executeGraphQlSync(OP_POPULAR_BRANDS, QUERY_POPULAR_BRANDS, buildJsonObject {})
                        parsePopularBrandsJson(raw)
                    }.getOrDefault(emptyList())
                }
                val filmsDef = async { fetchCatalogBrands(typeId = 1, page = 1, first = 20, hideRegional = hideRegional).getOrNull()?.brands.orEmpty() }
                val seriesDef = async { fetchCatalogBrands(typeId = 3, page = 1, first = 20, hideRegional = hideRegional).getOrNull()?.brands.orEmpty() }
                val programsDef = async { fetchCatalogBrands(typeId = 4, page = 1, first = 20, hideRegional = hideRegional).getOrNull()?.brands.orEmpty() }
                val theatreDef = async { fetchCatalogBrands(typeId = 7, page = 1, first = 20, hideRegional = hideRegional).getOrNull()?.brands.orEmpty() }
                val podcastsDef = async { fetchCatalogBrands(typeId = 10, page = 1, first = 20, hideRegional = hideRegional).getOrNull()?.brands.orEmpty() }
                val audiobooksDef = async {
                    fetchCinemaCatalogFilter(url = "/audiobooks", freeOnly = true, batchPages = 1, hideRegional = hideRegional)
                        .getOrNull()?.brands
                        ?: fetchCatalogBrands(typeId = 9, page = 1, first = 20, hideRegional = hideRegional).getOrNull()?.brands.orEmpty()
                }
                val audioPlaysDef = async { fetchCatalogBrands(typeId = 11, page = 1, first = 20, hideRegional = hideRegional).getOrNull()?.brands.orEmpty() }

                val pop = popularDef.await().filter { !hideRegional || !it.effectiveIsRegional }
                val films = filmsDef.await()
                val series = seriesDef.await()
                val programs = programsDef.await()
                val theatre = theatreDef.await()
                val audioCombined = (audiobooksDef.await() + audioPlaysDef.await() + podcastsDef.await()).distinctBy { it.brandId }

                buildList {
                    if (pop.isNotEmpty()) {
                        add(SmotrimHomeShelf("popular", "Популярное на Смотрим", "Лидеры недели", SmotrimBrandCategory.ALL, pop))
                    }
                    if (films.isNotEmpty()) {
                        add(SmotrimHomeShelf("films", "Фильмы и документальное кино", "Кинофонд ВГТРК", SmotrimBrandCategory.FILMS, films))
                    }
                    if (series.isNotEmpty()) {
                        add(SmotrimHomeShelf("series", "Сериалы", "Премьеры и классика", SmotrimBrandCategory.SERIES, series))
                    }
                    if (programs.isNotEmpty()) {
                        add(SmotrimHomeShelf("programs", "Передачи и циклы", "Россия К • Россия 1 • Россия 24", SmotrimBrandCategory.PROGRAMS, programs))
                    }
                    if (theatre.isNotEmpty()) {
                        add(SmotrimHomeShelf("theatre", "Театр, опера и балет", "Золотая коллекция сцены", SmotrimBrandCategory.SPECTACLES, theatre))
                    }
                    if (audioCombined.isNotEmpty()) {
                        add(SmotrimHomeShelf("audio", "Фонотека: аудиокниги, радиоспектакли и подкасты", "Гостелерадиофонд • Радио Культура • Радио России • Маяк", SmotrimBrandCategory.AUDIOBOOKS, audioCombined))
                    }
                }
            }
        }
    }

    /**
     * Loads paginated catalog of Smotrim projects (`brands`), optionally filtered by `typeId`.
     */
    suspend fun fetchCatalogBrands(
        typeId: Int? = null,
        page: Int = 1,
        first: Int = 36,
        hideRegional: Boolean = true,
    ): Result<SmotrimBrandsPage> = withContext(Dispatchers.IO) {
        runCatching {
            val vars = buildJsonObject {
                if (typeId != null && typeId > 0) {
                    put("typeId", JsonPrimitive(typeId))
                }
                put("first", JsonPrimitive(first.coerceIn(1, 60)))
                put("page", JsonPrimitive(page.coerceAtLeast(1)))
            }
            val raw = executeGraphQlSync(
                operationName = OP_CATALOG_BRANDS,
                query = QUERY_CATALOG_BRANDS,
                variablesObj = vars,
            )
            val parsed = parseBrandsPageJson(raw)
            if (hideRegional) {
                parsed.copy(brands = parsed.brands.filter { !it.effectiveIsRegional })
            } else {
                parsed
            }
        }
    }

    /**
     * Loads faceted Cinema Hall (`Кинозал`) catalog via Smotrim's native `catalogFilter(url)` GraphQL engine
     * (`/movie`, `/serials`, `/movie/documentaries`, `/animation`, plus compound genre/sub-genre/country/year/free URLs).
     * Automatically batches 2 consecutive server pages (30 cards) on initial load so 4-5 column TV grids are rich immediately.
     */
    suspend fun fetchCinemaCatalogFilter(
        url: String,
        freeOnly: Boolean = true,
        batchPages: Int = 2,
        hideRegional: Boolean = true,
    ): Result<CinemaCatalogPage> = withContext(Dispatchers.IO) {
        runCatching {
            val effectiveUrl = applyCinemaUrlModifiers(url, freeOnly = freeOnly)
            val firstRaw = executeGraphQlSync(
                operationName = OP_CINEMA_CATALOG_FILTER,
                query = QUERY_CINEMA_CATALOG_FILTER,
                variablesObj = buildJsonObject { put("url", JsonPrimitive(effectiveUrl)) },
            )
            var combined = parseCinemaCatalogFilterJson(firstRaw, fallbackUrl = effectiveUrl)
            var remainingExtra = (batchPages - 1).coerceIn(0, 3)

            while (remainingExtra > 0 && combined.hasMorePages && !combined.nextPageUrl.isNullOrBlank()) {
                val nextUrl = applyCinemaUrlModifiers(combined.nextPageUrl!!, freeOnly = freeOnly)
                val nextPage = runCatching {
                    val nextRaw = executeGraphQlSync(
                        operationName = OP_CINEMA_CATALOG_FILTER,
                        query = QUERY_CINEMA_CATALOG_FILTER,
                        variablesObj = buildJsonObject { put("url", JsonPrimitive(nextUrl)) },
                    )
                    parseCinemaCatalogFilterJson(nextRaw, fallbackUrl = nextUrl)
                }.getOrNull() ?: break

                combined = combined.copy(
                    nextPageUrl = nextPage.nextPageUrl,
                    currentPage = nextPage.currentPage,
                    hasMorePages = nextPage.hasMorePages,
                    brands = (combined.brands + nextPage.brands).distinctBy { it.brandId },
                )
                remainingExtra--
            }

            if (hideRegional) {
                combined.copy(brands = combined.brands.filter { !it.effectiveIsRegional })
            } else {
                combined
            }
        }
    }

    /**
     * Loads the complete Theatre / Opera / Ballet / Teleplay (`type_id = 7`, ~140 productions) catalog in parallel
     * and constructs dynamic facet groups (`genres`, `country`, `year`) so «Спектакли» supports full multi-dimensional filtering.
     */
    suspend fun fetchAllSpectaclesCatalog(
        hideRegional: Boolean = true,
    ): Result<List<SmotrimBrandCard>> = withContext(Dispatchers.IO) {
        runCatching {
            coroutineScope {
                val p1Def = async { fetchCatalogBrands(typeId = 7, page = 1, first = 60, hideRegional = hideRegional).getOrThrow() }
                val p2Def = async { fetchCatalogBrands(typeId = 7, page = 2, first = 60, hideRegional = hideRegional).getOrNull() }
                val p3Def = async { fetchCatalogBrands(typeId = 7, page = 3, first = 60, hideRegional = hideRegional).getOrNull() }
                val p4Def = async { fetchCatalogBrands(typeId = 7, page = 4, first = 60, hideRegional = hideRegional).getOrNull() }
                val p1 = p1Def.await()
                val all = buildList {
                    addAll(p1.brands)
                    p2Def.await()?.brands?.let(::addAll)
                    p3Def.await()?.brands?.let(::addAll)
                    p4Def.await()?.brands?.let(::addAll)
                }.distinctBy { it.brandId }
                all
            }
        }
    }

    /**
     * Loads curated editorial shelves for the «Подборки» tab of «Кинозал» in parallel.
     */
    suspend fun fetchCinemaCuratedShelves(
        freeOnly: Boolean = true,
        hideRegional: Boolean = true,
    ): Result<List<CinemaCuratedShelf>> = withContext(Dispatchers.IO) {
        runCatching {
            coroutineScope {
                suspend fun loadUrlBrands(slug: String, excludeDocs: Boolean = false): List<SmotrimBrandCard> =
                    runCatching {
                        val effective = applyCinemaUrlModifiers(slug, freeOnly = freeOnly)
                        val raw = executeGraphQlSync(
                            operationName = OP_CINEMA_CATALOG_FILTER,
                            query = QUERY_CINEMA_CATALOG_FILTER,
                            variablesObj = buildJsonObject { put("url", JsonPrimitive(effective)) },
                        )
                        val page = parseCinemaCatalogFilterJson(raw, fallbackUrl = effective)
                        page.brands.filter { b ->
                            (!hideRegional || !b.effectiveIsRegional) &&
                                (!excludeDocs || !b.isDocumentary)
                        }
                    }.getOrDefault(emptyList())

                val sovietGoldDef = async { loadUrlBrands("/movie/su", excludeDocs = true) }
                val russianNewDef = async { loadUrlBrands("/movie/ru", excludeDocs = true) }
                val adaptationsDef = async { loadUrlBrands("/movie/adaptations", excludeDocs = true) }
                val comediesDef = async { loadUrlBrands("/movie/comedies", excludeDocs = true) }
                val seriesDef = async { loadUrlBrands("/serials") }
                val warHistDef = async { loadUrlBrands("/movie/historical", excludeDocs = true) }
                val spectaclesDef = async {
                    fetchCatalogBrands(typeId = 7, page = 1, first = 20, hideRegional = hideRegional)
                        .getOrNull()?.brands
                        ?.filter { !freeOnly || it.isFreeContent }
                        .orEmpty()
                }
                val docsDef = async { loadUrlBrands("/movie/documentaries") }
                val cartoonsDef = async { loadUrlBrands("/animation") }

                buildList {
                    sovietGoldDef.await().takeIf { it.isNotEmpty() }?.let {
                        add(
                            CinemaCuratedShelf(
                                id = "cinema_soviet_gold",
                                title = "Золотой фонд советского кино",
                                subtitle = "Мосфильм • Киностудия им. М. Горького • Ленфильм",
                                targetTab = CinemaFormatTab.MOVIES,
                                targetFilterUrl = "/movie/su",
                                targetEra = CinemaEraPreset.SOVIET_ALL,
                                brands = it,
                            ),
                        )
                    }
                    russianNewDef.await().takeIf { it.isNotEmpty() }?.let {
                        add(
                            CinemaCuratedShelf(
                                id = "cinema_ru_movies",
                                title = "Современное российское кино",
                                subtitle = "Премьеры, драмы, комедии и хиты проката",
                                targetTab = CinemaFormatTab.MOVIES,
                                targetFilterUrl = "/movie/ru",
                                brands = it,
                            ),
                        )
                    }
                    adaptationsDef.await().takeIf { it.isNotEmpty() }?.let {
                        add(
                            CinemaCuratedShelf(
                                id = "cinema_adaptations",
                                title = "Экранизации классической литературы",
                                subtitle = "Русская и мировая классика на экране",
                                targetTab = CinemaFormatTab.MOVIES,
                                targetFilterUrl = "/movie/adaptations",
                                brands = it,
                            ),
                        )
                    }
                    seriesDef.await().takeIf { it.isNotEmpty() }?.let {
                        add(
                            CinemaCuratedShelf(
                                id = "cinema_top_series",
                                title = "Популярные сериалы и телероманы",
                                subtitle = "Детективы, исторические саги и мелодрамы",
                                targetTab = CinemaFormatTab.SERIES,
                                targetFilterUrl = "/serials",
                                brands = it,
                            ),
                        )
                    }
                    comediesDef.await().takeIf { it.isNotEmpty() }?.let {
                        add(
                            CinemaCuratedShelf(
                                id = "cinema_comedies",
                                title = "Любимые комедии для всей семьи",
                                subtitle = "Классика юмора и лирические комедии",
                                targetTab = CinemaFormatTab.MOVIES,
                                targetFilterUrl = "/movie/comedies",
                                brands = it,
                            ),
                        )
                    }
                    warHistDef.await().takeIf { it.isNotEmpty() }?.let {
                        add(
                            CinemaCuratedShelf(
                                id = "cinema_historical",
                                title = "Историческое и военное кино",
                                subtitle = "Эпохи, биографии и великие события",
                                targetTab = CinemaFormatTab.MOVIES,
                                targetFilterUrl = "/movie/historical",
                                brands = it,
                            ),
                        )
                    }
                    spectaclesDef.await().takeIf { it.isNotEmpty() }?.let {
                        add(
                            CinemaCuratedShelf(
                                id = "cinema_spectacles",
                                title = "Театр, опера, балет и телеспектакли",
                                subtitle = "Постановки ведущих театров страны и Гостелерадиофонд",
                                targetTab = CinemaFormatTab.SPECTACLES,
                                brands = it,
                            ),
                        )
                    }
                    docsDef.await().takeIf { it.isNotEmpty() }?.let {
                        add(
                            CinemaCuratedShelf(
                                id = "cinema_documentaries",
                                title = "Документальное кино",
                                subtitle = "Наука, искусство, история и портреты эпохи",
                                targetTab = CinemaFormatTab.DOCUMENTARIES,
                                targetFilterUrl = "/movie/documentaries",
                                brands = it,
                            ),
                        )
                    }
                    cartoonsDef.await().takeIf { it.isNotEmpty() }?.let {
                        add(
                            CinemaCuratedShelf(
                                id = "cinema_animation",
                                title = "Мультфильмы и сказки",
                                subtitle = "Союзмультфильм и современная анимация",
                                targetTab = CinemaFormatTab.CARTOONS,
                                targetFilterUrl = "/animation",
                                brands = it,
                            ),
                        )
                    }
                }
            }
        }
    }

    /**
     * Loads full details of a Movie / Series / TV Show / Podcast (`brand(id)` + `similarBrands`).
     */
    suspend fun fetchBrandDetail(
        brandId: Int,
        hideRegional: Boolean = true,
    ): Result<SmotrimBrandDetail> = withContext(Dispatchers.IO) {
        runCatching {
            require(brandId > 0) { "Некорректный brandId: $brandId" }
            val vars = buildJsonObject {
                put("id", JsonPrimitive(brandId))
            }
            val raw = executeGraphQlSync(
                operationName = OP_BRAND_DETAIL,
                query = QUERY_BRAND_DETAIL,
                variablesObj = vars,
            )
            val detail = parseBrandDetailJson(raw)
            if (hideRegional) {
                detail.copy(similarBrands = detail.similarBrands.filter { !it.effectiveIsRegional })
            } else {
                detail
            }
        }
    }

    /**
     * Loads the complete Radio Plays / Audio Spectacles (`type_id = 11` «Аудиоспектакли» + `/audiobooks?filter&genre=plays`
     * + `/audiobooks?filter&genre=performances` + flagship `Радиотеатр` brand `63011`) catalog in parallel.
     */
    suspend fun fetchAllAudioSpectaclesCatalog(
        freeOnly: Boolean = true,
        hideRegional: Boolean = true,
    ): Result<List<SmotrimBrandCard>> = withContext(Dispatchers.IO) {
        runCatching {
            coroutineScope {
                val type11Def = async {
                    fetchCatalogBrands(typeId = 11, page = 1, first = 60, hideRegional = hideRegional)
                        .getOrNull()?.brands.orEmpty()
                }
                val playsDef = async {
                    fetchCinemaCatalogFilter("/audiobooks?filter&genre=plays", freeOnly = freeOnly, batchPages = 1, hideRegional = hideRegional)
                        .getOrNull()?.brands.orEmpty()
                }
                val perfDef = async {
                    fetchCinemaCatalogFilter("/audiobooks?filter&genre=performances", freeOnly = freeOnly, batchPages = 1, hideRegional = hideRegional)
                        .getOrNull()?.brands.orEmpty()
                }
                val radioTheatreDef = async {
                    runCatching { fetchBrandDetail(63011, hideRegional = hideRegional).getOrNull()?.card }.getOrNull()
                }
                val searchPlaysDef = async {
                    searchGlobal("радиоспектакль", firstEpisodes = 10)
                        .getOrNull()?.let { it.audioBrands + it.programs + it.moviesAndSeries }
                        ?.filter { it.isAudioProject || it.isAudioSpectacle }
                        .orEmpty()
                }

                buildList {
                    radioTheatreDef.await()?.let(::add)
                    addAll(type11Def.await())
                    addAll(playsDef.await())
                    addAll(perfDef.await())
                    addAll(searchPlaysDef.await())
                }
                    .distinctBy { it.brandId }
                    .filter { (!freeOnly || it.isFreeContent) && (!hideRegional || !it.effectiveIsRegional) }
            }
        }
    }

    /**
     * Loads curated editorial shelves for the «Подборки» tab of «Фонотека» in parallel.
     */
    suspend fun fetchPhonotekaCuratedShelves(
        freeOnly: Boolean = true,
        hideRegional: Boolean = true,
    ): Result<List<PhonotekaCuratedShelf>> = withContext(Dispatchers.IO) {
        runCatching {
            coroutineScope {
                suspend fun loadUrlBrands(slug: String): List<SmotrimBrandCard> =
                    runCatching {
                        val effective = applyCinemaUrlModifiers(slug, freeOnly = freeOnly)
                        val raw = executeGraphQlSync(
                            operationName = OP_CINEMA_CATALOG_FILTER,
                            query = QUERY_CINEMA_CATALOG_FILTER,
                            variablesObj = buildJsonObject { put("url", JsonPrimitive(effective)) },
                        )
                        parseCinemaCatalogFilterJson(raw, fallbackUrl = effective).brands
                            .filter { !hideRegional || !it.effectiveIsRegional }
                    }.getOrDefault(emptyList())

                val ussrGoldDef = async { loadUrlBrands("/audiobooks?filter&country=su") }
                val radioPlaysDef = async { fetchAllAudioSpectaclesCatalog(freeOnly = freeOnly, hideRegional = hideRegional).getOrDefault(emptyList()) }
                val allAudiobooksDef = async {
                    fetchCinemaCatalogFilter("/audiobooks", freeOnly = freeOnly, batchPages = 2, hideRegional = hideRegional)
                        .getOrNull()?.brands.orEmpty()
                }
                val classicsDef = async { loadUrlBrands("/audiobooks?filter&genre=classical-literature") }
                val russianClassicsDef = async { loadUrlBrands("/audiobooks?filter&genre=russian-classics") }
                val fairytalesDef = async { loadUrlBrands("/audiobooks?filter&genre=fairytales") }
                val childrensDef = async { loadUrlBrands("/audiobooks?filter&genre=childrens") }
                val litReadingsDef = async { loadUrlBrands("/podcast?filter&genre=literature") }
                val historyCultureDef = async {
                    (loadUrlBrands("/podcast?filter&genre=historical") + loadUrlBrands("/podcast?filter&genre=culture"))
                        .distinctBy { it.brandId }
                }

                val allBooks = allAudiobooksDef.await()
                val radioPlays = radioPlaysDef.await()
                val greatActorsShelf = (allBooks + radioPlays)
                    .distinctBy { it.brandId }
                    .filter { it.narratorLabel.isNotBlank() }

                buildList {
                    ussrGoldDef.await().takeIf { it.isNotEmpty() }?.let {
                        add(
                            PhonotekaCuratedShelf(
                                id = "phono_ussr_gold",
                                title = "Золотой радиофонд СССР (Гостелерадиофонд)",
                                subtitle = "Легендарные записи Всесоюзного радио 1943–1991 гг.",
                                targetTab = PhonotekaFormatTab.AUDIOBOOKS,
                                targetFilterUrl = "/audiobooks?filter&country=su",
                                targetEra = PhonotekaEraPreset.GOSTELERADIO_USSR,
                                brands = it,
                            ),
                        )
                    }
                    radioPlays.takeIf { it.isNotEmpty() }?.let {
                        add(
                            PhonotekaCuratedShelf(
                                id = "phono_radio_plays",
                                title = "Радиоспектакли, пьесы и «Театр у микрофона»",
                                subtitle = "Аудиоспектакли, моноспектакли и цикл «Радиотеатр» (350+ постановок)",
                                targetTab = PhonotekaFormatTab.RADIO_PLAYS,
                                brands = it,
                            ),
                        )
                    }
                    greatActorsShelf.takeIf { it.isNotEmpty() }?.let {
                        add(
                            PhonotekaCuratedShelf(
                                id = "phono_great_actors",
                                title = "Читают великие актёры",
                                subtitle = "Олег Ефремов • Иннокентий Смоктуновский • Валентин Гафт • Леонид Филатов • Сергей Пускепалис",
                                targetTab = PhonotekaFormatTab.AUDIOBOOKS,
                                targetFilterUrl = "/audiobooks",
                                brands = it,
                            ),
                        )
                    }
                    val classicsMerged = (classicsDef.await() + russianClassicsDef.await()).distinctBy { it.brandId }
                    classicsMerged.takeIf { it.isNotEmpty() }?.let {
                        add(
                            PhonotekaCuratedShelf(
                                id = "phono_classics",
                                title = "Русская и мировая классика",
                                subtitle = "Романы, повести, рассказы и поэзия",
                                targetTab = PhonotekaFormatTab.AUDIOBOOKS,
                                targetFilterUrl = "/audiobooks?filter&genre=classical-literature",
                                brands = it,
                            ),
                        )
                    }
                    val kidsMerged = (fairytalesDef.await() + childrensDef.await()).distinctBy { it.brandId }
                    kidsMerged.takeIf { it.isNotEmpty() }?.let {
                        add(
                            PhonotekaCuratedShelf(
                                id = "phono_fairytales",
                                title = "Детские сказки и аудиопостановки",
                                subtitle = "Николай Литвинов, пластинки и музыкальные радиосказки",
                                targetTab = PhonotekaFormatTab.AUDIOBOOKS,
                                targetFilterUrl = "/audiobooks?filter&genre=fairytales",
                                brands = it,
                            ),
                        )
                    }
                    litReadingsDef.await().takeIf { it.isNotEmpty() }?.let {
                        add(
                            PhonotekaCuratedShelf(
                                id = "phono_lit_readings",
                                title = "Литературные чтения и сериалы",
                                subtitle = "Книги по главам на «Радио Культура» и «Радио России» (300+ циклов)",
                                targetTab = PhonotekaFormatTab.LITERATURE,
                                targetFilterUrl = "/podcast?filter&genre=literature",
                                brands = it,
                            ),
                        )
                    }
                    historyCultureDef.await().takeIf { it.isNotEmpty() }?.let {
                        add(
                            PhonotekaCuratedShelf(
                                id = "phono_history_culture",
                                title = "История, культура и искусство",
                                subtitle = "Познавательные аудиоциклы и лекции ВГТРК",
                                targetTab = PhonotekaFormatTab.PODCASTS,
                                targetFilterUrl = "/podcast?filter&genre=historical",
                                brands = it,
                            ),
                        )
                    }
                }
            }
        }
    }

    /**
     * Loads paginated episodes of a project (`brandId`) or a specific season (`seasonId`).
     * Automatically falls back to `brand.podcastMaterials` when a literary podcast / audio series (e.g. «Александр Мирер "Главный полдень"»,
     * «Джек Лондон "Морской волк"») links its chapters via Smotrim's Podcast aggregator rather than `episodesFilter`!
     */
    suspend fun fetchBrandEpisodes(
        brandId: Int,
        seasonId: Int? = null,
        searchTitle: String = "",
        page: Int = 1,
        first: Int = 40,
        ascendingOrder: Boolean = false,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): Result<SmotrimEpisodesPage> = withContext(Dispatchers.IO) {
        runCatching {
            require(brandId > 0) { "Некорректный brandId: $brandId" }
            val clampedFirst = first.coerceIn(1, 60)
            val clampedPage = page.coerceAtLeast(1)
            val cleanTitle = searchTitle.trim()

            fun queryStandardEpisodes(targetSeasonId: Int?): SmotrimEpisodesPage {
                val vars = buildJsonObject {
                    put("brandId", JsonPrimitive(brandId))
                    if (targetSeasonId != null && targetSeasonId > 0) {
                        put("seasonId", JsonPrimitive(targetSeasonId))
                    }
                    if (cleanTitle.isNotEmpty()) {
                        put("title", JsonPrimitive(cleanTitle))
                    }
                    put("first", JsonPrimitive(clampedFirst))
                    put("page", JsonPrimitive(clampedPage))
                }
                val raw = executeGraphQlSync(
                    operationName = if (ascendingOrder) OP_EPISODES_ASC_QUERY else OP_EPISODES_QUERY,
                    query = if (ascendingOrder) QUERY_BRAND_EPISODES_ASC else QUERY_BRAND_EPISODES,
                    variablesObj = vars,
                )
                return parseEpisodesQueryJson(raw, zoneId = zoneId)
            }

            var resultPage = queryStandardEpisodes(seasonId)
            // 1. If a seasonId was auto-selected by default on page 1 but returned 0 episodes, retry across the whole brand
            if (resultPage.episodes.isEmpty() && seasonId != null && clampedPage == 1) {
                val unseasoned = runCatching { queryStandardEpisodes(null) }.getOrNull()
                if (unseasoned != null && unseasoned.episodes.isNotEmpty()) {
                    resultPage = unseasoned
                }
            }
            // 2. Fallback to `brand.podcastMaterials` (used by Smotrim for Podcast sub-brands & literary readings!)
            if (resultPage.episodes.isEmpty()) {
                val podcastPage = runCatching {
                    val pmVars = buildJsonObject {
                        put("brandId", JsonPrimitive(brandId))
                        put("first", JsonPrimitive(clampedFirst))
                        put("page", JsonPrimitive(clampedPage))
                    }
                    val pmRaw = executeGraphQlSync(
                        operationName = if (ascendingOrder) OP_PODCAST_MATERIALS_ASC_QUERY else OP_PODCAST_MATERIALS_DESC_QUERY,
                        query = if (ascendingOrder) QUERY_BRAND_PODCAST_MATERIALS_ASC else QUERY_BRAND_PODCAST_MATERIALS_DESC,
                        variablesObj = pmVars,
                    )
                    parsePodcastMaterialsQueryJson(pmRaw, zoneId = zoneId)
                }.getOrNull()
                if (podcastPage != null && podcastPage.episodes.isNotEmpty()) {
                    resultPage = if (cleanTitle.isNotEmpty()) {
                        val tokens = cleanTitle.lowercase().split(Regex("\\s+")).filter { it.isNotBlank() }
                        val matched = podcastPage.episodes.filter { ep ->
                            val hay = "${ep.title} ${ep.description}".lowercase()
                            tokens.all { hay.contains(it) }
                        }
                        podcastPage.copy(episodes = matched, totalCount = matched.size, hasMorePages = false)
                    } else {
                        podcastPage
                    }
                }
            }
            resultPage
        }
    }

    /**
     * Loads full Person profile (bio, avatar, movies/series & TV programs).
     */
    suspend fun fetchPersonDetail(
        personId: Int,
        hideRegional: Boolean = true,
    ): Result<SmotrimPersonCard> = withContext(Dispatchers.IO) {
        runCatching {
            require(personId > 0) { "Некорректный personId: $personId" }
            val vars = buildJsonObject {
                put("id", JsonPrimitive(personId))
            }
            val raw = executeGraphQlSync(
                operationName = OP_PERSON_DETAIL,
                query = QUERY_PERSON_DETAIL,
                variablesObj = vars,
            )
            val person = parsePersonDetailJson(raw)
            if (hideRegional) {
                person.copy(brands = person.brands.filter { !it.effectiveIsRegional })
            } else {
                person
            }
        }
    }

    /**
     * Returns curated federal TV, Smotrim 100%, Radio VGRTK channels, plus regional GTRK channels when `includeRegional = true`.
     */
    suspend fun fetchChannelsCatalog(
        includeRegional: Boolean = false,
    ): Result<List<SmotrimChannelCard>> = withContext(Dispatchers.IO) {
        runCatching {
            val base = BUILTIN_CHANNELS
            if (!includeRegional) {
                return@runCatching base.filter { !it.isRegional }
            }
            val remoteRegional = runCatching {
                val vars = buildJsonObject {
                    put("first", JsonPrimitive(80))
                    put("page", JsonPrimitive(1))
                }
                val raw = executeGraphQlSync(OP_CHANNELS_FILTER, QUERY_CHANNELS_FILTER, vars)
                parseChannelsFilterJson(raw)
            }.getOrDefault(emptyList())

            val existingIds = base.map { it.channelId }.toSet()
            base + remoteRegional.filter { it.channelId !in existingIds }
        }
    }

    suspend fun fetchLiveChannel(channelId: Int): Result<SmotrimLiveStream> =
        withContext(Dispatchers.IO) {
            runCatching {
                val req = Request.Builder()
                    .url("$PLAYER_API_BASE/channel/$channelId")
                    .applySmotrimHeaders()
                    .get()
                    .build()
                httpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        error("Канал #$channelId недоступен (HTTP ${resp.code})")
                    }
                    parseLiveChannelJson(resp.body.string(), fallbackChannelId = channelId)
                }
            }
        }

    suspend fun fetchChannelEpgArchive(
        channelId: Int,
        daysBack: Int = 10,
        totalDays: Int = 12,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): Result<List<SmotrimEpgDay>> =
        fetchChannelScheduleAndLatest(channelId, daysBack, totalDays, zoneId).map { it.epgDays }

    suspend fun fetchChannelScheduleAndLatest(
        channelId: Int,
        daysBack: Int = 10,
        totalDays: Int = 12,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): Result<SmotrimChannelScheduleBundle> = withContext(Dispatchers.IO) {
        runCatching {
            val today = LocalDate.now(zoneId)
            val startDate = today.minusDays(daysBack.toLong())
            val vars = buildJsonObject {
                put("id", JsonPrimitive(channelId))
                put("date", JsonPrimitive(startDate.format(ISO_DATE_FMT)))
                put("days", JsonPrimitive(totalDays))
            }
            val raw = executeGraphQlSync(
                operationName = OP_CHANNEL_EPG_DAYS,
                query = QUERY_CHANNEL_EPG_DAYS,
                variablesObj = vars,
            )
            SmotrimChannelScheduleBundle(
                epgDays = parseChannelEpgDaysJson(raw, today = today, zoneId = zoneId),
                latestEpisodes = parseChannelLatestEpisodesJson(raw, zoneId = zoneId),
            )
        }
    }

    suspend fun fetchVodStreams(publicId: Long): Result<SmotrimVodStreams> =
        withContext(Dispatchers.IO) {
            runCatching {
                require(publicId > 0L) { "Некорректный publicId видео: $publicId" }
                val req = Request.Builder()
                    .url("$PLAYER_API_BASE/video/$publicId")
                    .applySmotrimHeaders()
                    .get()
                    .build()
                httpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        error("Видео недоступно (HTTP ${resp.code})")
                    }
                    parseVodVideoJson(resp.body.string(), fallbackPublicId = publicId)
                }
            }
        }

    suspend fun fetchAudioStreams(publicId: Long): Result<SmotrimVodStreams> =
        withContext(Dispatchers.IO) {
            runCatching {
                require(publicId > 0L) { "Некорректный publicId аудио: $publicId" }
                val req = Request.Builder()
                    .url("$PLAYER_API_BASE/audio/$publicId")
                    .applySmotrimHeaders()
                    .get()
                    .build()
                httpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        error("Аудиовыпуск недоступен (HTTP ${resp.code})")
                    }
                    parseVodAudioJson(resp.body.string(), fallbackPublicId = publicId)
                }
            }
        }

    companion object {
        const val KULTURA_CHANNEL_ID = 4
        const val ROSSIYA_1_CHANNEL_ID = 1
        const val ROSSIYA_24_CHANNEL_ID = 3

        const val PLAYER_API_BASE = "https://player-api.smotrim.ru/api/v1"
        const val GRAPHQL_ENDPOINT = "https://apis.smotrim.ru/graphql"

        const val SMOTRIM_USER_AGENT = "Mozilla/5.0"
        const val SMOTRIM_ORIGIN = "https://smotrim.ru"
        const val SMOTRIM_REFERER = "https://smotrim.ru/"

        val SMOTRIM_HTTP_HEADERS: Map<String, String> = mapOf(
            "User-Agent" to SMOTRIM_USER_AGENT,
            "Origin" to SMOTRIM_ORIGIN,
            "Referer" to SMOTRIM_REFERER,
        )

        fun compactSmotrimChannelTitle(raw: String): String {
            val t = raw.trim()
            if (t.equals("Смотрим 100% к 1", ignoreCase = true) || t.equals("100% к 1", ignoreCase = true)) {
                return "100 к 1"
            }
            return t
                .replace(Regex("""^Смотрим\s+100%\s+""", RegexOption.IGNORE_CASE), "")
                .replace(Regex("""^Смотрим\s+""", RegexOption.IGNORE_CASE), "")
                .trim()
                .ifBlank { t }
        }

        fun formatAgeRestrictionRu(raw: String): String {
            val t = raw.trim()
            if (t.isEmpty()) return ""
            val m = Regex("""^Age(\d+)$""", RegexOption.IGNORE_CASE).find(t)
            return if (m != null) "${m.groupValues[1]}+" else t
        }

        /**
         * Splits compound multi-work EPG titles like "Зимняя сказка. Терем-теремок. Падал прошлогодний снег"
         * into individual searchable titles while ignoring 1-2 letter abbreviations ("им.", "М.", "ч.").
         */
        fun splitCompoundProgramQuery(raw: String): List<String> =
            raw.split(Regex("""(?:\.\s+|/\s*|\s+•\s+|;\s+)"""))
                .map { it.trim().trim('"', '«', '»', '.') }
                .filter { seg ->
                    seg.length >= 4 &&
                        !seg.matches(Regex("""^(?:серия|выпуск|часть|сезон)\s*\d*$""", RegexOption.IGNORE_CASE))
                }
                .distinctBy { it.lowercase() }
                .take(5)

        val BUILTIN_CHANNELS: List<SmotrimChannelCard> = listOf(
            // Федеральные ТВ с 12-дневным архивом
            SmotrimChannelCard(4, "Россия К", "Культура, наука, искусство, кино", "/channel/4", SmotrimChannelGroup.FEDERAL_TV, isRadio = false, isRegional = false, hasEpg = true),
            SmotrimChannelCard(1, "Россия 1", "Главный федеральный телеканал, кино и сериалы", "/channel/1", SmotrimChannelGroup.FEDERAL_TV, isRadio = false, isRegional = false, hasEpg = true),
            SmotrimChannelCard(3, "Россия 24", "Круглосуточный информационный канал", "/channel/3", SmotrimChannelGroup.FEDERAL_TV, isRadio = false, isRegional = false, hasEpg = true),
            SmotrimChannelCard(798, "Москва 24", "Столичный информационный телеканал", "/channel/798", SmotrimChannelGroup.FEDERAL_TV, isRadio = false, isRegional = false, hasEpg = true),
            // Тематические круглосуточные HD-каналы «Смотрим 100%» (компактные подписи без «Смотрим 100%»)
            SmotrimChannelCard(396, "Классика", "Золотой фонд кино и экранизаций 24/7", "/channel/396", SmotrimChannelGroup.SMOTRIM_100, isRadio = false, isRegional = false, hasEpg = true),
            SmotrimChannelCard(1023, "Сериал", "Лучшие российские сериалы 24/7", "/channel/smotrim_100_serial", SmotrimChannelGroup.SMOTRIM_100, isRadio = false, isRegional = false, hasEpg = true),
            SmotrimChannelCard(987, "Горького", "Фильмы Киностудии им. М. Горького", "/channel/smotrim-100-gorkogo", SmotrimChannelGroup.SMOTRIM_100, isRadio = false, isRegional = false, hasEpg = true),
            SmotrimChannelCard(395, "Факты", "Документальное кино и расследования 24/7", "/channel/395", SmotrimChannelGroup.SMOTRIM_100, isRadio = false, isRegional = false, hasEpg = true),
            SmotrimChannelCard(394, "Любовь", "Мелодрамы и романтическое кино 24/7", "/channel/394", SmotrimChannelGroup.SMOTRIM_100, isRadio = false, isRegional = false, hasEpg = true),
            SmotrimChannelCard(988, "100 к 1", "Телеигра «Сто к одному» круглосуточно", "/channel/smotrim_100k1", SmotrimChannelGroup.SMOTRIM_100, isRadio = false, isRegional = false, hasEpg = true),
            // Радиостанции ВГТРК (с 12-дневной сеткой радиопередач и архивом аудиовыпусков)
            SmotrimChannelCard(200, "Радио Культура", "Литература, театр, академическая музыка", "/channel/200", SmotrimChannelGroup.RADIO, isRadio = true, isRegional = false, hasEpg = true),
            SmotrimChannelCard(93, "Радио России", "Главное федеральное радио и радиотеатр", "/channel/93", SmotrimChannelGroup.RADIO, isRadio = true, isRegional = false, hasEpg = true),
            SmotrimChannelCard(81, "Радио Маяк", "Разговорно-музыкальная радиостанция и подкасты", "/channel/81", SmotrimChannelGroup.RADIO, isRadio = true, isRegional = false, hasEpg = true),
            SmotrimChannelCard(199, "Вести FM", "Информационное радио ВГТРК", "/channel/199", SmotrimChannelGroup.RADIO, isRadio = true, isRegional = false, hasEpg = true),
            SmotrimChannelCard(248, "Радио Юность", "Музыкальное радио", "/channel/248", SmotrimChannelGroup.RADIO, isRadio = true, isRegional = false, hasEpg = true),
        )

        const val OP_SEARCH_FLOORS = "SearchFloors"
        const val OP_EPISODES_SEARCH = "EpisodesSearchQuery"
        const val OP_EPISODES_QUERY = "EpisodesQuery"
        const val OP_EPISODES_ASC_QUERY = "EpisodesAscQuery"
        const val OP_PODCAST_MATERIALS_ASC_QUERY = "BrandPodcastMaterialsAscQuery"
        const val OP_PODCAST_MATERIALS_DESC_QUERY = "BrandPodcastMaterialsDescQuery"
        const val OP_POPULAR_BRANDS = "PopularBrandsOfWeek"
        const val OP_CATALOG_BRANDS = "CatalogBrandsQuery"
        const val OP_CINEMA_CATALOG_FILTER = "CinemaCatalogFilterQuery"
        const val OP_BRAND_DETAIL = "BrandDetailQuery"
        const val OP_PERSON_DETAIL = "PersonDetailQuery"
        const val OP_CHANNEL_EPG_DAYS = "ChannelEpgDays"
        const val OP_CHANNELS_FILTER = "ChannelsCatalogQuery"

        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
        private const val HEX_CHARS = "0123456789abcdef"

        internal val compactJson = Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
            explicitNulls = false
        }

        private val ISO_DATE_FMT: DateTimeFormatter = DateTimeFormatter.ISO_LOCAL_DATE
        private val HM_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")
        private val DAY_MONTH_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("dd.MM")
        private val EPISODE_DATE_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm")
        private val NO_COLON_TZ_REGEX = Regex("""([+-]\d{2})(\d{2})$""")

        private val BRAND_CARD_FIELDS = """
            id
            title
            originalTitle
            descriptionTagless
            ratingKp
            ratingImdb
            yearReleasedFrom
            yearReleasedTo
            ageRestriction
            isRegional
            publishedEpisodesCount
            publishedSeasonsCount
            numberOfEpisodesFree
            type { id name code }
            tariff { id name code }
            genres { name }
            countries { name }
            studios { title }
            channels { id title isRegional }
            images(presets: [Small, Medium, Large]) {
              ... on Image {
                presets { name link width height }
              }
            }
        """.trimIndent()

        val QUERY_GLOBAL_SEARCH_FLOORS = """
            query SearchFloors(${'$'}text: String!) {
              searchFloors(text: ${'$'}text) {
                title
                blocks {
                  title
                  positions {
                    data {
                      __typename
                      ... on InterestingTagDTO {
                        tagName
                        tagUrl
                      }
                      ... on Brand {
                        $BRAND_CARD_FIELDS
                      }
                      ... on Episode {
                        id
                        title
                        number
                        description
                        descriptionTagless
                        airDate
                        fullVideo {
                          publicId
                          duration
                          images(presets: [Small, Medium]) {
                            ... on Image { presets { name link width height } }
                          }
                        }
                        audio {
                          id
                          publicId
                          duration
                          url
                        }
                        images(presets: [Small, Medium]) {
                          ... on Image { presets { name link width height } }
                        }
                        brand {
                          id
                          title
                          isRegional
                          channels { id title isRegional }
                        }
                      }
                      ... on Plot {
                        id
                        title
                        description
                        airDate
                        video {
                          publicId
                          duration
                          images(presets: [Small, Medium]) {
                            ... on Image { presets { name link width height } }
                          }
                        }
                        images(presets: [Small, Medium]) {
                          ... on Image { presets { name link width height } }
                        }
                        brand {
                          id
                          title
                          isRegional
                        }
                      }
                      ... on Person {
                        id
                        name
                        surname
                        patronymic
                        activity
                        professions { name }
                        getAvatar {
                          presets { name link width height }
                        }
                        images(presets: [Small, Medium]) {
                          presets { name link width height }
                        }
                      }
                      ... on Channel {
                        id
                        title
                        slug
                        isRegional
                        images(presets: [Small, Medium]) {
                          ... on Image { presets { name link width height } }
                        }
                      }
                    }
                  }
                }
              }
            }
        """.trimIndent()

        val QUERY_POPULAR_BRANDS = """
            query PopularBrandsOfWeek {
              mostPopularBrandsOfWeek {
                $BRAND_CARD_FIELDS
              }
            }
        """.trimIndent()

        val QUERY_CATALOG_BRANDS = """
            query CatalogBrandsQuery(${'$'}typeId: Int, ${'$'}first: Int = 36, ${'$'}page: Int = 1) {
              brands(type_id: ${'$'}typeId, first: ${'$'}first, page: ${'$'}page) {
                paginatorInfo {
                  currentPage
                  lastPage
                  hasMorePages
                  total
                }
                data {
                  $BRAND_CARD_FIELDS
                }
              }
            }
        """.trimIndent()

        val QUERY_CINEMA_CATALOG_FILTER = """
            query CinemaCatalogFilterQuery(${'$'}url: String!) {
              catalogFilter(url: ${'$'}url) {
                title
                url
                paginatorInfo {
                  currentPage
                  lastPage
                  hasMorePages
                  total
                }
                paginator {
                  pages {
                    page
                    name
                    link
                  }
                }
                filters {
                  name
                  placeholder
                  options {
                    name
                    url
                    isSelected
                  }
                }
                data {
                  $BRAND_CARD_FIELDS
                }
              }
            }
        """.trimIndent()

        val QUERY_BRAND_DETAIL = """
            query BrandDetailQuery(${'$'}id: Int!) {
              brand(id: ${'$'}id) {
                $BRAND_CARD_FIELDS
                genres { id name }
                countries { id name }
                seasonsPublic {
                  id
                  title
                  number
                  seasonNumber
                  publishedEpisodesCount
                }
                personsPaginate(first: 18, page: 1) {
                  data {
                    person {
                      id
                      name
                      surname
                      patronymic
                      activity
                      professions { name }
                      getAvatar {
                        presets { name link width height }
                      }
                      images(presets: [Small, Medium]) {
                        presets { name link width height }
                      }
                    }
                  }
                }
              }
              similarBrands(brandId: ${'$'}id, first: 16, page: 1) {
                data {
                  $BRAND_CARD_FIELDS
                }
              }
            }
        """.trimIndent()

        val QUERY_BRAND_EPISODES = """
            query EpisodesQuery(${'$'}brandId: Int, ${'$'}seasonId: Int, ${'$'}title: String, ${'$'}first: Int = 40, ${'$'}page: Int = 1) {
              episodesFilter(
                brand_id: ${'$'}brandId,
                season_id: ${'$'}seasonId,
                title: ${'$'}title,
                orderBy: [{ column: EPISODES_AIR_DATE, order: DESC }],
                first: ${'$'}first,
                page: ${'$'}page
              ) {
                paginatorInfo {
                  currentPage
                  lastPage
                  hasMorePages
                  total
                }
                data {
                  id
                  title
                  number
                  description
                  descriptionTagless
                  airDate
                  fullVideo {
                    publicId
                    duration
                    images(presets: [Small, Medium]) {
                      ... on Image { presets { name link width height } }
                    }
                  }
                  audio {
                    id
                    publicId
                    duration
                    url
                  }
                  images(presets: [Small, Medium]) {
                    ... on Image { presets { name link width height } }
                  }
                  brand {
                    id
                    title
                    isRegional
                    channels { id title isRegional }
                  }
                }
              }
            }
        """.trimIndent()

        val QUERY_BRAND_EPISODES_ASC = QUERY_BRAND_EPISODES
            .replace("query EpisodesQuery(", "query EpisodesAscQuery(")
            .replace("order: DESC", "order: ASC")

        val QUERY_BRAND_PODCAST_MATERIALS_ASC = """
            query BrandPodcastMaterialsAscQuery(${'$'}brandId: Int!, ${'$'}first: Int! = 50, ${'$'}page: Int! = 1) {
              brand(id: ${'$'}brandId) {
                podcastMaterials(first: ${'$'}first, page: ${'$'}page, order: Asc) {
                  paginatorInfo {
                    currentPage
                    lastPage
                    hasMorePages
                    total
                  }
                  data {
                    id
                    title
                    number
                    description
                    descriptionTagless
                    airDate
                    fullVideo {
                      publicId
                      duration
                      images(presets: [Small, Medium]) {
                        ... on Image { presets { name link width height } }
                      }
                    }
                    audio {
                      id
                      publicId
                      duration
                      url
                    }
                    images(presets: [Small, Medium]) {
                      ... on Image { presets { name link width height } }
                    }
                    brand {
                      id
                      title
                      isRegional
                      channels { id title isRegional }
                    }
                  }
                }
              }
            }
        """.trimIndent()

        val QUERY_BRAND_PODCAST_MATERIALS_DESC = QUERY_BRAND_PODCAST_MATERIALS_ASC
            .replace("query BrandPodcastMaterialsAscQuery(", "query BrandPodcastMaterialsDescQuery(")
            .replace("order: Asc", "order: Desc")

        val QUERY_SEARCH_EPISODES = """
            query EpisodesSearchQuery(${'$'}query: String, ${'$'}first: Int = 40, ${'$'}page: Int = 1) {
              episodesFilter(
                title: ${'$'}query,
                orderBy: [{ column: EPISODES_AIR_DATE, order: DESC }],
                first: ${'$'}first,
                page: ${'$'}page
              ) {
                paginatorInfo {
                  currentPage
                  lastPage
                  hasMorePages
                  total
                }
                data {
                  id
                  title
                  number
                  description
                  descriptionTagless
                  airDate
                  fullVideo {
                    publicId
                    duration
                    images(presets: [Small, Medium]) {
                      ... on Image { presets { name link width height } }
                    }
                  }
                  audio {
                    id
                    publicId
                    duration
                    url
                  }
                  images(presets: [Small, Medium]) {
                    ... on Image { presets { name link width height } }
                  }
                  brand {
                    id
                    title
                    isRegional
                    channels { id title isRegional }
                  }
                }
              }
            }
        """.trimIndent()

        val QUERY_PERSON_DETAIL = """
            query PersonDetailQuery(${'$'}id: Int!) {
              person(id: ${'$'}id) {
                id
                name
                surname
                patronymic
                activity
                bio
                professions { name }
                getAvatar {
                  presets { name link width height }
                }
                images(presets: [Small, Medium]) {
                  presets { name link width height }
                }
                brandsScripted(first: 40, page: 1) {
                  data {
                    $BRAND_CARD_FIELDS
                  }
                }
                brandsNonScripted(first: 40, page: 1) {
                  data {
                    $BRAND_CARD_FIELDS
                  }
                }
              }
            }
        """.trimIndent()

        val QUERY_CHANNELS_FILTER = """
            query ChannelsCatalogQuery(${'$'}first: Int = 80, ${'$'}page: Int = 1) {
              channelsNewFilter(is_active: true, first: ${'$'}first, page: ${'$'}page) {
                data {
                  id
                  title
                  slug
                  isRegional
                  images(presets: [Small, Medium]) {
                    ... on Image { presets { name link width height } }
                  }
                }
              }
            }
        """.trimIndent()

        val QUERY_CHANNEL_EPG_DAYS = """
            query ChannelEpgDays(${'$'}id: Int!, ${'$'}date: Date, ${'$'}days: Int = 12) {
              channel(id: ${'$'}id) {
                latestEpisodes(first: 24, page: 1) {
                  data {
                    id
                    title
                    number
                    description
                    descriptionTagless
                    airDate
                    fullVideo {
                      publicId
                      duration
                      images(presets: [Small, Medium]) {
                        ... on Image { presets { name link width height } }
                      }
                    }
                    audio {
                      id
                      publicId
                      duration
                      url
                    }
                    images(presets: [Small, Medium]) {
                      ... on Image { presets { name link width height } }
                    }
                    brand {
                      id
                      title
                      isRegional
                      channels { id title isRegional }
                    }
                  }
                }
                programListInEpgFuture(days: ${'$'}days, date: ${'$'}date) {
                  date
                  label
                  list {
                    ... on EPGProgramDTO {
                      programId
                      programName
                      startDateTime
                      endDateTime
                      durationInMinutes
                      ageRestriction
                      genre
                      isPremiere
                      hasSubtitles
                      brand {
                        id
                        title
                        publishedEpisodesCount
                        images(presets: [Small, Medium]) {
                          ... on Image { presets { name link width height } }
                        }
                      }
                      episode {
                        id
                        descriptionTagless
                        audio {
                          id
                          publicId
                          duration
                          url
                        }
                        images(presets: [Small, Medium]) {
                          ... on Image { presets { name link width height } }
                        }
                        fullVideo {
                          publicId
                          images(presets: [Small, Medium]) {
                            ... on Image { presets { name link width height } }
                          }
                        }
                      }
                    }
                  }
                }
              }
            }
        """.trimIndent()

        fun buildDefaultHttpClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .build()

        fun md5Hex(input: String): String {
            val bytes = MessageDigest.getInstance("MD5").digest(input.toByteArray(Charsets.UTF_8))
            return buildString(bytes.size * 2) {
                for (b in bytes) {
                    val v = b.toInt() and 0xFF
                    append(HEX_CHARS[v ushr 4])
                    append(HEX_CHARS[v and 0x0F])
                }
            }
        }

        fun buildGraphQlUrl(
            operationName: String,
            query: String,
            variablesJson: String,
        ): String {
            val bodyMd5 = md5Hex(query)
            val varsMd5 = md5Hex(variablesJson)
            return "$GRAPHQL_ENDPOINT?page=$operationName&body=$bodyMd5&vars=$varsMd5"
        }

        fun parseSmotrimIsoToEpochMs(raw: String): Long {
            val trimmed = raw.trim()
            if (trimmed.isEmpty()) return 0L
            val normalized = NO_COLON_TZ_REGEX.replace(trimmed, "$1:$2")
            return runCatching {
                OffsetDateTime.parse(normalized).toInstant().toEpochMilli()
            }.getOrElse {
                runCatching { Instant.parse(normalized).toEpochMilli() }.getOrDefault(0L)
            }
        }

        fun formatSmotrimAirDate(raw: String, zoneId: ZoneId): String {
            val ms = parseSmotrimIsoToEpochMs(raw)
            if (ms <= 0L) return ""
            return runCatching {
                Instant.ofEpochMilli(ms).atZone(zoneId).format(EPISODE_DATE_FMT)
            }.getOrDefault("")
        }

        private fun shortRussianDayOfWeek(dow: DayOfWeek): String = when (dow) {
            DayOfWeek.MONDAY -> "Пн"
            DayOfWeek.TUESDAY -> "Вт"
            DayOfWeek.WEDNESDAY -> "Ср"
            DayOfWeek.THURSDAY -> "Чт"
            DayOfWeek.FRIDAY -> "Пт"
            DayOfWeek.SATURDAY -> "Сб"
            DayOfWeek.SUNDAY -> "Вс"
        }

        fun formatDayChipLabel(dateIso: String, today: LocalDate): String {
            val date = runCatching { LocalDate.parse(dateIso.trim()) }.getOrNull() ?: return dateIso
            return when (date) {
                today -> "Сегодня"
                today.minusDays(1) -> "Вчера"
                today.plusDays(1) -> "Завтра"
                else -> "${shortRussianDayOfWeek(date.dayOfWeek)} ${date.format(DAY_MONTH_FMT)}"
            }
        }

        fun stripHtmlTags(raw: String): String =
            raw.replace(Regex("<[^>]+>"), " ")
                .replace("&nbsp;", " ")
                .replace("&quot;", "\"")
                .replace("&laquo;", "«")
                .replace("&raquo;", "»")
                .replace("&mdash;", "—")
                .replace(Regex("\\s+"), " ")
                .trim()

        private fun JsonElement?.asObjOrNull(): JsonObject? =
            this?.takeIf { it !is JsonNull } as? JsonObject

        private fun JsonElement?.asArrOrNull(): JsonArray? =
            this?.takeIf { it !is JsonNull } as? JsonArray

        private fun JsonObject.str(key: String): String =
            this[key]?.takeIf { it !is JsonNull }?.jsonPrimitive?.contentOrNull?.trim().orEmpty()

        private fun JsonObject.intOrNullSafe(key: String): Int? =
            this[key]?.takeIf { it !is JsonNull }?.jsonPrimitive?.let { prim ->
                prim.intOrNull ?: prim.doubleOrNull?.toInt()
            }

        private fun JsonObject.longOrNullSafe(key: String): Long? =
            this[key]?.takeIf { it !is JsonNull }?.jsonPrimitive?.let { prim ->
                prim.longOrNull ?: prim.doubleOrNull?.toLong()
            }

        private fun JsonObject.doubleOrNullSafe(key: String): Double? =
            this[key]?.takeIf { it !is JsonNull }?.jsonPrimitive?.doubleOrNull

        private fun JsonObject.bool(key: String): Boolean =
            this[key]?.takeIf { it !is JsonNull }?.jsonPrimitive?.booleanOrNull ?: false

        private fun extractBestImageUrl(imagesEl: JsonElement?, preferPortrait: Boolean = false): String? {
            val arr = imagesEl.asArrOrNull() ?: return null
            data class Preset(val name: String, val link: String, val w: Int, val h: Int)
            val presets = buildList {
                for (imgEl in arr) {
                    val imgObj = imgEl.asObjOrNull() ?: continue
                    val pArr = imgObj["presets"].asArrOrNull() ?: continue
                    for (pEl in pArr) {
                        val pObj = pEl.asObjOrNull() ?: continue
                        val link = pObj.str("link")
                        if (link.isNotBlank()) {
                            add(
                                Preset(
                                    name = pObj.str("name"),
                                    link = link,
                                    w = pObj.intOrNullSafe("width") ?: 0,
                                    h = pObj.intOrNullSafe("height") ?: 0,
                                ),
                            )
                        }
                    }
                }
            }
            if (presets.isEmpty()) return null
            if (preferPortrait) {
                presets.firstOrNull { it.h > it.w && it.w in 200..900 }?.let { return it.link }
            }
            return presets.firstOrNull { it.name.equals("Medium", ignoreCase = true) }?.link
                ?: presets.firstOrNull { it.name.equals("Large", ignoreCase = true) }?.link
                ?: presets.firstOrNull { it.name.equals("Small", ignoreCase = true) }?.link
                ?: presets.first().link
        }

        private fun extractAvatarUrl(avatarEl: JsonElement?): String? {
            val obj = avatarEl.asObjOrNull() ?: return null
            val pArr = obj["presets"].asArrOrNull() ?: return null
            val links = pArr.mapNotNull { el ->
                val p = el.asObjOrNull() ?: return@mapNotNull null
                val link = p.str("link")
                if (link.isBlank()) null else (p.str("name") to link)
            }
            return links.firstOrNull { it.first.equals("Medium", true) }?.second
                ?: links.firstOrNull { it.first.equals("Small", true) }?.second
                ?: links.firstOrNull()?.second
        }

        private fun parseChannelRefs(arr: JsonArray?): List<SmotrimChannelRef> =
            arr?.mapNotNull { el ->
                val obj = el.asObjOrNull() ?: return@mapNotNull null
                val id = obj.intOrNullSafe("id") ?: return@mapNotNull null
                val title = obj.str("title")
                if (title.isBlank()) return@mapNotNull null
                SmotrimChannelRef(
                    id = id,
                    title = title,
                    isRegional = obj.bool("isRegional"),
                )
            }.orEmpty()

        internal fun parseBrandCardObj(obj: JsonObject, floorHint: String = ""): SmotrimBrandCard? {
            val id = obj.intOrNullSafe("id") ?: return null
            val title = obj.str("title")
            if (title.isBlank()) return null
            val typeObj = obj["type"].asObjOrNull()
            val tariffObj = obj["tariff"].asObjOrNull()
            val tariffCode = tariffObj?.str("code").orEmpty()
            val tariffName = tariffObj?.str("name").orEmpty()
            val freeEps = obj.intOrNullSafe("numberOfEpisodesFree") ?: 0
            val totalEps = obj.intOrNullSafe("publishedEpisodesCount") ?: 0
            val isPaidOnly = (tariffCode.isNotBlank() && !tariffCode.equals("public_content", ignoreCase = true) && freeEps <= 0) ||
                (tariffName.contains("подписк", ignoreCase = true) && !tariffName.contains("Без подписки", ignoreCase = true) && freeEps <= 0)

            val genres = obj["genres"].asArrOrNull()
                ?.mapNotNull { it.asObjOrNull()?.str("name")?.trim()?.takeIf(String::isNotBlank) }
                ?.distinct()
                .orEmpty()
            val countries = obj["countries"].asArrOrNull()
                ?.mapNotNull { it.asObjOrNull()?.str("name")?.trim()?.takeIf(String::isNotBlank) }
                ?.distinct()
                .orEmpty()
            val studios = obj["studios"].asArrOrNull()
                ?.mapNotNull { el ->
                    val sObj = el.asObjOrNull() ?: return@mapNotNull null
                    sObj.str("title").ifBlank { sObj.str("name") }.trim().takeIf(String::isNotBlank)
                }
                ?.distinct()
                .orEmpty()

            val imgWide = extractBestImageUrl(obj["images"], preferPortrait = false)
            val imgPortrait = extractBestImageUrl(obj["images"], preferPortrait = true)
            return SmotrimBrandCard(
                brandId = id,
                title = title,
                originalTitle = obj.str("originalTitle"),
                description = obj.str("descriptionTagless").ifBlank { stripHtmlTags(obj.str("description")) },
                typeId = typeObj?.intOrNullSafe("id") ?: 0,
                typeName = typeObj?.str("name").orEmpty(),
                typeCode = typeObj?.str("code").orEmpty(),
                ratingKp = obj.doubleOrNullSafe("ratingKp")?.takeIf { it > 0.0 },
                ratingImdb = obj.doubleOrNullSafe("ratingImdb")?.takeIf { it > 0.0 },
                yearFrom = obj.intOrNullSafe("yearReleasedFrom") ?: 0,
                yearTo = obj.intOrNullSafe("yearReleasedTo") ?: 0,
                ageRestriction = formatAgeRestrictionRu(obj.str("ageRestriction")),
                episodesCount = totalEps,
                seasonsCount = obj.intOrNullSafe("publishedSeasonsCount") ?: 0,
                freeEpisodesCount = freeEps,
                isFreeContent = !isPaidOnly,
                genres = genres,
                countries = countries,
                studios = studios,
                imageUrl = imgWide,
                posterUrl = imgPortrait ?: imgWide,
                isRegional = obj.bool("isRegional") || floorHint.contains("регион", ignoreCase = true),
                floorHint = floorHint,
                channels = parseChannelRefs(obj["channels"].asArrOrNull()),
            )
        }

        internal fun parseEpisodeCardObj(
            obj: JsonObject,
            zoneId: ZoneId,
            floorRegionalHint: Boolean = false,
        ): SmotrimEpisodeCard? {
            val id = obj.longOrNullSafe("id") ?: return null
            val title = obj.str("title")
            val brandObj = obj["brand"].asObjOrNull()
            val brandId = brandObj?.intOrNullSafe("id")
            val brandTitle = brandObj?.str("title").orEmpty()
            val fullVideoObj = obj["fullVideo"].asObjOrNull()
            val vodPublicId = fullVideoObj?.longOrNullSafe("publicId")
            val audioObj = obj["audio"].asObjOrNull()
            val audioPublicId = audioObj?.longOrNullSafe("publicId")
            val rawAudioPath = audioObj?.str("url").orEmpty()
            val directAudioUrl = when {
                rawAudioPath.startsWith("http") -> rawAudioPath
                rawAudioPath.startsWith("/") -> "https://podcast.smotrim.ru/audio$rawAudioPath"
                else -> ""
            }
            val durationSec = fullVideoObj?.intOrNullSafe("duration")
                ?: audioObj?.intOrNullSafe("duration")
                ?: 0
            val airDateRaw = obj.str("airDate")
            val img = extractBestImageUrl(obj["images"])
                ?: extractBestImageUrl(fullVideoObj?.get("images"))
            val desc = obj.str("descriptionTagless").ifBlank { stripHtmlTags(obj.str("description")) }
            val channels = parseChannelRefs(brandObj?.get("channels").asArrOrNull())
            val isReg = floorRegionalHint || (brandObj?.bool("isRegional") == true) || channels.any { it.isRegional }

            return SmotrimEpisodeCard(
                episodeId = id,
                title = title,
                number = obj.intOrNullSafe("number") ?: 0,
                description = desc,
                airDateRaw = airDateRaw,
                airDateFormatted = formatSmotrimAirDate(airDateRaw, zoneId),
                vodPublicId = vodPublicId,
                audioPublicId = audioPublicId,
                directAudioUrl = directAudioUrl,
                durationSec = durationSec.coerceAtLeast(0),
                imageUrl = img,
                brandId = brandId,
                brandTitle = brandTitle,
                isRegional = isReg,
                channels = channels,
            )
        }

        internal fun parsePlotCardObj(
            obj: JsonObject,
            zoneId: ZoneId,
            floorRegionalHint: Boolean = false,
        ): SmotrimPlotCard? {
            val id = obj.longOrNullSafe("id") ?: return null
            val title = obj.str("title")
            if (title.isBlank()) return null
            val videoObj = obj["video"].asObjOrNull()
            val publicId = videoObj?.longOrNullSafe("publicId") ?: return null
            if (publicId <= 0L) return null
            val durationSec = videoObj.intOrNullSafe("duration")?.coerceAtLeast(0) ?: 0
            val brandObj = obj["brand"].asObjOrNull()
            val airDateRaw = obj.str("airDate")
            val img = extractBestImageUrl(obj["images"]) ?: extractBestImageUrl(videoObj["images"])
            val isReg = floorRegionalHint || (brandObj?.bool("isRegional") == true)
            return SmotrimPlotCard(
                plotId = id,
                title = title,
                description = stripHtmlTags(obj.str("description")),
                airDateRaw = airDateRaw,
                airDateFormatted = formatSmotrimAirDate(airDateRaw, zoneId),
                vodPublicId = publicId,
                durationSec = durationSec,
                imageUrl = img,
                brandId = brandObj?.intOrNullSafe("id"),
                brandTitle = brandObj?.str("title").orEmpty(),
                isRegional = isReg,
            )
        }

        internal fun parsePersonCardObj(obj: JsonObject): SmotrimPersonCard? {
            val id = obj.intOrNullSafe("id") ?: return null
            val firstName = obj.str("name").trim()
            val surname = obj.str("surname").trim()
            val patronymic = obj.str("patronymic").trim()
            val fullName = when {
                firstName.isNotBlank() && surname.isNotBlank() -> "$firstName $surname"
                else -> listOf(firstName, patronymic, surname).filter { it.isNotBlank() }.joinToString(" ")
            }.ifBlank { return null }

            val professionsStr = obj["professions"].asArrOrNull()
                ?.mapNotNull { it.asObjOrNull()?.str("name")?.trim()?.takeIf(String::isNotBlank) }
                ?.distinct()
                ?.take(2)
                ?.joinToString(", ")
                .orEmpty()
            val activityLabel = obj.str("activity").trim().ifBlank { professionsStr }
            val avatar = extractAvatarUrl(obj["getAvatar"])
                ?: extractBestImageUrl(obj["images"], preferPortrait = true)

            val scripted = obj["brandsScripted"].asObjOrNull()?.get("data").asArrOrNull()
                ?.mapNotNull { it.asObjOrNull()?.let { b -> parseBrandCardObj(b) } }.orEmpty()
            val nonScripted = obj["brandsNonScripted"].asObjOrNull()?.get("data").asArrOrNull()
                ?.mapNotNull { it.asObjOrNull()?.let { b -> parseBrandCardObj(b) } }.orEmpty()
            return SmotrimPersonCard(
                personId = id,
                fullName = fullName,
                activity = activityLabel,
                bio = stripHtmlTags(obj.str("bio")),
                avatarUrl = avatar,
                brands = (scripted + nonScripted).distinctBy { it.brandId },
            )
        }

        fun parseGlobalSearchFloorsJson(
            rawJson: String,
            query: String = "",
            zoneId: ZoneId = ZoneId.systemDefault(),
        ): SmotrimGlobalSearchResult {
            val root = compactJson.parseToJsonElement(rawJson).jsonObject
            val floorsArr = root["data"].asObjOrNull()?.get("searchFloors").asArrOrNull()
                ?: return SmotrimGlobalSearchResult(query = query)

            val tags = mutableListOf<SmotrimSearchTag>()
            val moviesSeries = mutableListOf<SmotrimBrandCard>()
            val programs = mutableListOf<SmotrimBrandCard>()
            val audioBrands = mutableListOf<SmotrimBrandCard>()
            val episodes = mutableListOf<SmotrimEpisodeCard>()
            val plots = mutableListOf<SmotrimPlotCard>()
            val persons = mutableListOf<SmotrimPersonCard>()
            val channels = mutableListOf<SmotrimChannelCard>()

            for (floorEl in floorsArr) {
                val floorObj = floorEl.asObjOrNull() ?: continue
                val floorTitle = floorObj.str("title")
                val isRegionalFloor = floorTitle.contains("регион", ignoreCase = true)
                val blocks = floorObj["blocks"].asArrOrNull() ?: continue
                for (blockEl in blocks) {
                    val positions = blockEl.asObjOrNull()?.get("positions").asArrOrNull() ?: continue
                    for (posEl in positions) {
                        val dataObj = posEl.asObjOrNull()?.get("data").asObjOrNull() ?: continue
                        when (dataObj.str("__typename")) {
                            "InterestingTagDTO" -> {
                                val t = dataObj.str("tagName").ifBlank { dataObj.str("title") }
                                if (t.isNotBlank()) tags.add(SmotrimSearchTag(t, dataObj.str("tagUrl").ifBlank { dataObj.str("url") }))
                            }
                            "Brand" -> {
                                val card = parseBrandCardObj(dataObj, floorHint = floorTitle) ?: continue
                                when {
                                    card.isAudioProject -> audioBrands.add(card)
                                    card.isMovieOrSeries -> moviesSeries.add(card)
                                    else -> programs.add(card)
                                }
                            }
                            "Episode" -> {
                                parseEpisodeCardObj(dataObj, zoneId, floorRegionalHint = isRegionalFloor)
                                    ?.takeIf { it.hasPlayableMedia }
                                    ?.let(episodes::add)
                            }
                            "Plot" -> {
                                parsePlotCardObj(dataObj, zoneId, floorRegionalHint = isRegionalFloor)
                                    ?.let(plots::add)
                            }
                            "Person" -> {
                                parsePersonCardObj(dataObj)?.let(persons::add)
                            }
                            "Channel" -> {
                                val cid = dataObj.intOrNullSafe("id") ?: continue
                                val rawTitle = dataObj.str("title")
                                if (rawTitle.isBlank()) continue
                                val builtin = BUILTIN_CHANNELS.firstOrNull { it.channelId == cid }
                                if (builtin != null) {
                                    channels.add(builtin.copy(imageUrl = extractBestImageUrl(dataObj["images"]) ?: builtin.imageUrl))
                                } else {
                                    val isReg = dataObj.bool("isRegional")
                                    val isRadio = rawTitle.contains("Радио", true) || rawTitle.contains("FM", true) || rawTitle.contains("ФМ", true) || rawTitle.contains("Маяк", true)
                                    val is100 = rawTitle.contains("100%", true)
                                    channels.add(
                                        SmotrimChannelCard(
                                            channelId = cid,
                                            title = compactSmotrimChannelTitle(rawTitle),
                                            slug = dataObj.str("slug"),
                                            group = when {
                                                isReg -> SmotrimChannelGroup.REGIONAL
                                                isRadio -> SmotrimChannelGroup.RADIO
                                                is100 -> SmotrimChannelGroup.SMOTRIM_100
                                                else -> SmotrimChannelGroup.FEDERAL_TV
                                            },
                                            isRadio = isRadio,
                                            isRegional = isReg,
                                            hasEpg = true,
                                            imageUrl = extractBestImageUrl(dataObj["images"]),
                                        ),
                                    )
                                }
                            }
                            // Note: Pure text "Article" without playable video/audio is intentionally skipped
                        }
                    }
                }
            }

            return SmotrimGlobalSearchResult(
                query = query,
                suggestedTags = tags.distinctBy { it.title.lowercase() },
                moviesAndSeries = moviesSeries.distinctBy { it.brandId },
                programs = programs.distinctBy { it.brandId },
                audioBrands = audioBrands.distinctBy { it.brandId },
                episodes = episodes.distinctBy { it.episodeId },
                plots = plots.distinctBy { it.plotId },
                persons = persons.distinctBy { it.personId },
                channels = channels.distinctBy { it.channelId },
            )
        }

        fun parsePopularBrandsJson(rawJson: String): List<SmotrimBrandCard> {
            val root = compactJson.parseToJsonElement(rawJson).jsonObject
            val arr = root["data"].asObjOrNull()?.get("mostPopularBrandsOfWeek").asArrOrNull() ?: return emptyList()
            return arr.mapNotNull { it.asObjOrNull()?.let { obj -> parseBrandCardObj(obj) } }.distinctBy { it.brandId }
        }

        fun parseBrandsPageJson(rawJson: String): SmotrimBrandsPage {
            val root = compactJson.parseToJsonElement(rawJson).jsonObject
            val brandsObj = root["data"].asObjOrNull()?.get("brands").asObjOrNull()
                ?: return SmotrimBrandsPage(emptyList(), 1, false, 0)
            val paginator = brandsObj["paginatorInfo"].asObjOrNull()
            val list = brandsObj["data"].asArrOrNull()
                ?.mapNotNull { it.asObjOrNull()?.let { obj -> parseBrandCardObj(obj) } }
                .orEmpty()
            return SmotrimBrandsPage(
                brands = list,
                currentPage = paginator?.intOrNullSafe("currentPage") ?: 1,
                hasMorePages = paginator?.bool("hasMorePages") ?: false,
                totalCount = paginator?.intOrNullSafe("total") ?: list.size,
            )
        }

        fun applyCinemaUrlModifiers(rawUrl: String, freeOnly: Boolean): String {
            val trimmed = rawUrl.trim().ifBlank { "/movie" }
            val withLeadingSlash = if (trimmed.startsWith("/")) trimmed else "/$trimmed"
            val parts = withLeadingSlash.split("?", limit = 2)
            val path = parts[0]
            val existingQuery = parts.getOrNull(1).orEmpty()
            val tokens = existingQuery
                .split("&")
                .map { it.trim() }
                .filter { it.isNotBlank() && !it.startsWith("subscription=", ignoreCase = true) }
                .toMutableList()

            if (freeOnly) {
                if (tokens.none { it.equals("filter", ignoreCase = true) }) {
                    tokens.add(0, "filter")
                }
                tokens.add("subscription=free")
            } else if (tokens.size == 1 && tokens.first().equals("filter", ignoreCase = true)) {
                tokens.clear()
            }
            return if (tokens.isEmpty()) path else "$path?${tokens.joinToString("&")}"
        }

        fun parseCinemaCatalogFilterJson(
            rawJson: String,
            fallbackUrl: String = "/movie",
        ): CinemaCatalogPage {
            val root = compactJson.parseToJsonElement(rawJson).jsonObject
            val cfObj = root["data"].asObjOrNull()?.get("catalogFilter").asObjOrNull()
                ?: return CinemaCatalogPage(currentUrl = fallbackUrl)
            val pInfo = cfObj["paginatorInfo"].asObjOrNull()
            val currentPage = pInfo?.intOrNullSafe("currentPage") ?: 1
            val hasMore = pInfo?.bool("hasMorePages") ?: false
            val total = pInfo?.intOrNullSafe("total") ?: 0
            val resolvedUrl = cfObj.str("url").ifBlank { fallbackUrl }

            val pagesArr = cfObj["paginator"].asObjOrNull()?.get("pages").asArrOrNull()
            val explicitNextLink = pagesArr
                ?.mapNotNull { it.asObjOrNull() }
                ?.firstOrNull {
                    it.str("name").equals("next", ignoreCase = true) ||
                        (it.intOrNullSafe("page") == currentPage + 1)
                }
                ?.str("link")
                ?.takeIf { it.isNotBlank() }

            val fallbackNextLink = if (hasMore && explicitNextLink == null) {
                val baseParts = resolvedUrl.split("?", limit = 2)
                val cleanPath = baseParts[0].replace(Regex("""/page\d+$"""), "")
                val nextPath = "$cleanPath/page${currentPage + 1}"
                if (baseParts.size > 1 && baseParts[1].isNotBlank()) "$nextPath?${baseParts[1]}" else nextPath
            } else {
                explicitNextLink
            }

            val facets = cfObj["filters"].asArrOrNull()?.mapNotNull { fEl ->
                val fObj = fEl.asObjOrNull() ?: return@mapNotNull null
                val key = fObj.str("name")
                if (key.isBlank()) return@mapNotNull null
                val placeholder = fObj.str("placeholder")
                val opts = fObj["options"].asArrOrNull()?.mapNotNull { oEl ->
                    val oObj = oEl.asObjOrNull() ?: return@mapNotNull null
                    val oName = oObj.str("name")
                    val oUrl = oObj.str("url")
                    if (oName.isBlank() || oUrl.isBlank()) return@mapNotNull null
                    CinemaFacetOption(
                        name = oName,
                        url = oUrl,
                        isSelected = oObj.bool("isSelected"),
                    )
                }.orEmpty()
                CinemaFacetGroup(key = key, placeholder = placeholder, options = opts)
            }.orEmpty()

            val brands = cfObj["data"].asArrOrNull()
                ?.mapNotNull { it.asObjOrNull()?.let { b -> parseBrandCardObj(b) } }
                .orEmpty()

            return CinemaCatalogPage(
                title = cfObj.str("title"),
                currentUrl = resolvedUrl,
                nextPageUrl = if (hasMore) fallbackNextLink else null,
                currentPage = currentPage,
                totalCount = total.coerceAtLeast(brands.size),
                hasMorePages = hasMore && !fallbackNextLink.isNullOrBlank(),
                facets = facets,
                brands = brands,
            )
        }

        fun parseBrandDetailJson(rawJson: String): SmotrimBrandDetail {
            val root = compactJson.parseToJsonElement(rawJson).jsonObject
            val data = root["data"].asObjOrNull() ?: error("Пустой ответ карточки проекта")
            val brandObj = data["brand"].asObjOrNull() ?: error("Проект не найден")
            val card = parseBrandCardObj(brandObj) ?: error("Не удалось разобрать проект")
            val genres = brandObj["genres"].asArrOrNull()?.mapNotNull { it.asObjOrNull()?.str("name")?.takeIf(String::isNotBlank) }.orEmpty()
            val countries = brandObj["countries"].asArrOrNull()?.mapNotNull { it.asObjOrNull()?.str("name")?.takeIf(String::isNotBlank) }.orEmpty()
            val seasons = brandObj["seasonsPublic"].asArrOrNull()?.mapNotNull { el ->
                val s = el.asObjOrNull() ?: return@mapNotNull null
                val sid = s.intOrNullSafe("id") ?: return@mapNotNull null
                val num = s.intOrNullSafe("seasonNumber") ?: s.intOrNullSafe("number") ?: 0
                SmotrimSeasonInfo(
                    seasonId = sid,
                    number = num,
                    title = s.str("title"),
                    episodesCount = s.intOrNullSafe("publishedEpisodesCount") ?: 0,
                )
            }?.sortedBy { if (it.number > 0) it.number else Int.MAX_VALUE }.orEmpty()

            val persons = brandObj["personsPaginate"].asObjOrNull()?.get("data").asArrOrNull()
                ?.mapNotNull { linkEl ->
                    val linkObj = linkEl.asObjOrNull() ?: return@mapNotNull null
                    val pObj = linkObj["person"].asObjOrNull() ?: linkObj
                    parsePersonCardObj(pObj)
                }
                ?.distinctBy { it.personId }
                .orEmpty()

            val similar = data["similarBrands"].asObjOrNull()?.get("data").asArrOrNull()
                ?.mapNotNull { it.asObjOrNull()?.let { obj -> parseBrandCardObj(obj) } }
                ?.filter { it.brandId != card.brandId }
                .orEmpty()

            return SmotrimBrandDetail(
                card = card,
                genres = genres,
                countries = countries,
                seasons = seasons,
                persons = persons,
                similarBrands = similar,
            )
        }

        fun parseEpisodesQueryJson(
            rawJson: String,
            zoneId: ZoneId = ZoneId.systemDefault(),
        ): SmotrimEpisodesPage {
            val root = compactJson.parseToJsonElement(rawJson).jsonObject
            val filterObj = root["data"].asObjOrNull()?.get("episodesFilter").asObjOrNull()
                ?: return SmotrimEpisodesPage(emptyList(), 1, false, 0)
            val paginator = filterObj["paginatorInfo"].asObjOrNull()
            val list = filterObj["data"].asArrOrNull()
                ?.mapNotNull { it.asObjOrNull()?.let { obj -> parseEpisodeCardObj(obj, zoneId) } }
                .orEmpty()
            return SmotrimEpisodesPage(
                episodes = list,
                currentPage = paginator?.intOrNullSafe("currentPage") ?: 1,
                hasMorePages = paginator?.bool("hasMorePages") ?: false,
                totalCount = paginator?.intOrNullSafe("total") ?: list.size,
            )
        }

        fun parsePodcastMaterialsQueryJson(
            rawJson: String,
            zoneId: ZoneId = ZoneId.systemDefault(),
        ): SmotrimEpisodesPage {
            val root = compactJson.parseToJsonElement(rawJson).jsonObject
            val pmObj = root["data"].asObjOrNull()
                ?.get("brand").asObjOrNull()
                ?.get("podcastMaterials").asObjOrNull()
                ?: return SmotrimEpisodesPage(emptyList(), 1, false, 0)
            val paginator = pmObj["paginatorInfo"].asObjOrNull()
            val list = pmObj["data"].asArrOrNull()
                ?.mapNotNull { it.asObjOrNull()?.let { obj -> parseEpisodeCardObj(obj, zoneId) } }
                .orEmpty()
            return SmotrimEpisodesPage(
                episodes = list,
                currentPage = paginator?.intOrNullSafe("currentPage") ?: 1,
                hasMorePages = paginator?.bool("hasMorePages") ?: false,
                totalCount = paginator?.intOrNullSafe("total") ?: list.size,
            )
        }

        fun parsePersonDetailJson(rawJson: String): SmotrimPersonCard {
            val root = compactJson.parseToJsonElement(rawJson).jsonObject
            val personObj = root["data"].asObjOrNull()?.get("person").asObjOrNull()
                ?: error("Персона не найдена")
            return parsePersonCardObj(personObj) ?: error("Не удалось разобрать карточку персоны")
        }

        fun parseChannelsFilterJson(rawJson: String): List<SmotrimChannelCard> {
            val root = compactJson.parseToJsonElement(rawJson).jsonObject
            val arr = root["data"].asObjOrNull()?.get("channelsNewFilter").asObjOrNull()?.get("data").asArrOrNull()
                ?: return emptyList()
            return arr.mapNotNull { el ->
                val obj = el.asObjOrNull() ?: return@mapNotNull null
                val cid = obj.intOrNullSafe("id") ?: return@mapNotNull null
                val rawTitle = obj.str("title")
                if (rawTitle.isBlank()) return@mapNotNull null
                val isReg = obj.bool("isRegional")
                val isRadio = rawTitle.contains("Радио", true) || rawTitle.contains("FM", true) || rawTitle.contains("ФМ", true) || rawTitle.contains("Маяк", true)
                val is100 = rawTitle.contains("100%", true)
                SmotrimChannelCard(
                    channelId = cid,
                    title = compactSmotrimChannelTitle(rawTitle),
                    slug = obj.str("slug"),
                    group = when {
                        isReg -> SmotrimChannelGroup.REGIONAL
                        isRadio -> SmotrimChannelGroup.RADIO
                        is100 -> SmotrimChannelGroup.SMOTRIM_100
                        else -> SmotrimChannelGroup.FEDERAL_TV
                    },
                    isRadio = isRadio,
                    isRegional = isReg,
                    hasEpg = true,
                    imageUrl = extractBestImageUrl(obj["images"]),
                )
            }
        }

        fun parseLiveChannelJson(rawJson: String, fallbackChannelId: Int = KULTURA_CHANNEL_ID): SmotrimLiveStream {
            val root = compactJson.parseToJsonElement(rawJson).jsonObject
            val data = root["data"].asObjOrNull() ?: error("Пустой объект data канала")
            val cid = data.intOrNullSafe("id") ?: fallbackChannelId
            val title = compactSmotrimChannelTitle(data.str("title").ifBlank { "Канал #$cid" })
            val currentProgram = data["epg"].asObjOrNull()?.str("programName").orEmpty()
            val streamsObj = data["streams"].asObjOrNull()
            val m3u8 = streamsObj?.str("m3u8").orEmpty()
            val mp3 = streamsObj?.str("mp3").orEmpty()
            val splashObj = data["splash"].asObjOrNull()
            val splashUrl = splashObj?.str("large")?.takeIf { it.isNotBlank() }
                ?: splashObj?.str("medium")?.takeIf { it.isNotBlank() }
                ?: splashObj?.str("small")?.takeIf { it.isNotBlank() }
            val isRadio = data.bool("isAudio") ||
                BUILTIN_CHANNELS.any { it.channelId == cid && it.isRadio } ||
                (m3u8.contains("/radio/", true)) ||
                (m3u8.isBlank() && mp3.isNotBlank())

            return SmotrimLiveStream(
                channelId = cid,
                title = title,
                currentProgramName = currentProgram,
                hlsStreamUrl = m3u8,
                mp3StreamUrl = mp3,
                splashUrl = splashUrl,
                isAudio = isRadio,
            )
        }

        fun parseVodVideoJson(rawJson: String, fallbackPublicId: Long = 0L): SmotrimVodStreams {
            val root = compactJson.parseToJsonElement(rawJson).jsonObject
            val data = root["data"].asObjOrNull() ?: error("Пустой объект data видео")
            val publicId = data.longOrNullSafe("publicId") ?: data.longOrNullSafe("id") ?: fallbackPublicId
            val durationSec = data.intOrNullSafe("duration")?.coerceAtLeast(0) ?: 0

            val brandObj = data["brand"].asObjOrNull()
            val brandId = brandObj?.intOrNullSafe("id")
            val brandTitle = brandObj?.str("title").orEmpty()
            val posterObj = brandObj?.get("poster").asObjOrNull()
            val brandPoster = posterObj?.str("medium")?.takeIf { it.isNotBlank() }
                ?: posterObj?.str("large")?.takeIf { it.isNotBlank() }
                ?: posterObj?.str("small")?.takeIf { it.isNotBlank() }

            val epObj = data["episode"].asObjOrNull()
            val episodeId = epObj?.longOrNullSafe("id")
            val episodeTitle = epObj?.str("title").orEmpty().ifBlank { data.str("title") }
            val airDate = epObj?.str("airDate").orEmpty()
            val epSplashObj = epObj?.get("splash").asObjOrNull() ?: data["splash"].asObjOrNull()
            val splashUrl = epSplashObj?.str("large")?.takeIf { it.isNotBlank() }
                ?: epSplashObj?.str("medium")?.takeIf { it.isNotBlank() }
                ?: brandPoster

            val hlsUrl = data["streams"].asObjOrNull()?.str("m3u8").orEmpty()
            val directLinksObj = data["directLinks"].asObjOrNull()
            val directVideoLinks = directLinksObj?.get("video").asArrOrNull()?.mapNotNull { el ->
                val obj = el.asObjOrNull() ?: return@mapNotNull null
                val link = obj.str("link")
                if (link.isBlank()) return@mapNotNull null
                val q = obj.intOrNullSafe("quality") ?: obj.str("name").filter(Char::isDigit).toIntOrNull() ?: 0
                val name = obj.str("name").ifBlank { if (q > 0) "${q}p" else "MP4" }
                SmotrimDirectMediaLink(quality = q, name = name, url = link, isAudio = false)
            }?.sortedByDescending { it.quality }.orEmpty()

            val directAudioLinks = directLinksObj?.get("audio").asArrOrNull()?.mapNotNull { el ->
                val obj = el.asObjOrNull() ?: return@mapNotNull null
                val link = obj.str("link")
                if (link.isBlank()) return@mapNotNull null
                val name = obj.str("name").ifBlank { "Аудиодорожка" }
                SmotrimDirectMediaLink(quality = 0, name = name, url = link, isAudio = true)
            }.orEmpty()

            return SmotrimVodStreams(
                publicId = publicId,
                isAudioOnly = false,
                durationSec = durationSec,
                brandId = brandId,
                brandTitle = brandTitle,
                brandPosterUrl = brandPoster,
                episodeId = episodeId,
                episodeTitle = episodeTitle,
                airDateRaw = airDate,
                splashUrl = splashUrl,
                hlsUrl = hlsUrl,
                directVideoLinks = directVideoLinks,
                directAudioLinks = directAudioLinks,
                allowLocalDownload = directVideoLinks.isNotEmpty() || directAudioLinks.isNotEmpty(),
            )
        }

        fun parseVodAudioJson(rawJson: String, fallbackPublicId: Long = 0L): SmotrimVodStreams {
            val root = compactJson.parseToJsonElement(rawJson).jsonObject
            val data = root["data"].asObjOrNull() ?: error("Пустой объект data аудио")
            val publicId = data.longOrNullSafe("publicId") ?: data.longOrNullSafe("id") ?: fallbackPublicId
            val durationSec = data.intOrNullSafe("duration")?.coerceAtLeast(0) ?: 0
            val brandObj = data["brand"].asObjOrNull()
            val epObj = data["episode"].asObjOrNull()
            val streamsObj = data["streams"].asObjOrNull()
            val mp3Url = streamsObj?.str("mp3").orEmpty()
            val dlStatusObj = streamsObj?.get("downloadAvailability").asObjOrNull()
            val dlStatus = dlStatusObj?.str("status").orEmpty()
            val dlNotice = dlStatusObj?.str("notice").orEmpty()
            val directAudioLinks = data["directLinks"].asObjOrNull()?.get("audio").asArrOrNull()?.mapNotNull { el ->
                val obj = el.asObjOrNull() ?: return@mapNotNull null
                val link = obj.str("link")
                if (link.isBlank()) return@mapNotNull null
                SmotrimDirectMediaLink(0, obj.str("name").ifBlank { "MP3" }, link, isAudio = true)
            }.orEmpty()

            val allowDownload = !dlStatus.contains("DISALLOW", ignoreCase = true) &&
                (directAudioLinks.isNotEmpty() || mp3Url.isNotBlank())

            return SmotrimVodStreams(
                publicId = publicId,
                isAudioOnly = true,
                durationSec = durationSec,
                brandId = brandObj?.intOrNullSafe("id"),
                brandTitle = brandObj?.str("title").orEmpty(),
                episodeId = epObj?.longOrNullSafe("id"),
                episodeTitle = epObj?.str("title").orEmpty().ifBlank { data.str("title") },
                airDateRaw = epObj?.str("airDate").orEmpty(),
                mp3Url = mp3Url,
                directAudioLinks = directAudioLinks,
                allowLocalDownload = allowDownload,
                downloadDisallowReason = if (!allowDownload) dlNotice else "",
            )
        }

        fun parseChannelEpgDaysJson(
            rawJson: String,
            today: LocalDate,
            zoneId: ZoneId = ZoneId.systemDefault(),
        ): List<SmotrimEpgDay> {
            val root = compactJson.parseToJsonElement(rawJson).jsonObject
            val daysArr = root["data"].asObjOrNull()
                ?.get("channel").asObjOrNull()
                ?.get("programListInEpgFuture").asArrOrNull()
                ?: return emptyList()

            val parsed = daysArr.mapNotNull { dayEl ->
                val dayObj = dayEl.asObjOrNull() ?: return@mapNotNull null
                val dateIso = dayObj.str("date")
                if (dateIso.isBlank()) return@mapNotNull null
                val localDate = runCatching { LocalDate.parse(dateIso) }.getOrNull()
                val progs = dayObj["list"].asArrOrNull()?.mapNotNull { pEl ->
                    val pObj = pEl.asObjOrNull() ?: return@mapNotNull null
                    val pid = pObj.longOrNullSafe("programId") ?: return@mapNotNull null
                    val pname = pObj.str("programName")
                    if (pname.isBlank()) return@mapNotNull null
                    val startRaw = pObj.str("startDateTime")
                    val endRaw = pObj.str("endDateTime")
                    val startMs = parseSmotrimIsoToEpochMs(startRaw)
                    val endMs = parseSmotrimIsoToEpochMs(endRaw)
                    val startHm = if (startMs > 0L) Instant.ofEpochMilli(startMs).atZone(zoneId).format(HM_FMT) else ""
                    val endHm = if (endMs > 0L) Instant.ofEpochMilli(endMs).atZone(zoneId).format(HM_FMT) else ""
                    val durMin = pObj.intOrNullSafe("durationInMinutes")
                        ?: if (startMs > 0L && endMs > startMs) ((endMs - startMs) / 60_000L).toInt() else 0
                    val brandObj = pObj["brand"].asObjOrNull()
                    val epObj = pObj["episode"].asObjOrNull()
                    val fullVidObj = epObj?.get("fullVideo").asObjOrNull()
                    val audioObj = epObj?.get("audio").asObjOrNull()
                    val rawAudioPath = audioObj?.str("url").orEmpty()
                    val directAudioUrl = when {
                        rawAudioPath.startsWith("http") -> rawAudioPath
                        rawAudioPath.startsWith("/") -> "https://podcast.smotrim.ru/audio$rawAudioPath"
                        else -> ""
                    }
                    val img = extractBestImageUrl(epObj?.get("images"))
                        ?: extractBestImageUrl(fullVidObj?.get("images"))
                        ?: extractBestImageUrl(brandObj?.get("images"))
                    SmotrimEpgProgram(
                        programId = pid,
                        programName = pname,
                        startDateTimeRaw = startRaw,
                        endDateTimeRaw = endRaw,
                        startEpochMs = startMs,
                        endEpochMs = endMs,
                        startTimeHm = startHm,
                        endTimeHm = endHm,
                        durationMinutes = durMin,
                        ageRestriction = formatAgeRestrictionRu(pObj.str("ageRestriction")),
                        genre = pObj.str("genre"),
                        isPremiere = pObj.bool("isPremiere"),
                        hasSubtitles = pObj.bool("hasSubtitles"),
                        brandId = brandObj?.intOrNullSafe("id"),
                        brandTitle = brandObj?.str("title").orEmpty(),
                        brandEpisodesCount = brandObj?.intOrNullSafe("publishedEpisodesCount") ?: 0,
                        episodeId = epObj?.longOrNullSafe("id"),
                        vodPublicId = fullVidObj?.longOrNullSafe("publicId"),
                        audioPublicId = audioObj?.longOrNullSafe("publicId"),
                        directAudioUrl = directAudioUrl,
                        imageUrl = img,
                        description = epObj?.str("descriptionTagless").orEmpty(),
                    )
                }?.sortedBy { it.startEpochMs }.orEmpty()

                SmotrimEpgDay(
                    dateIso = dateIso,
                    rawLabel = dayObj.str("label"),
                    displayChipLabel = formatDayChipLabel(dateIso, today),
                    isToday = localDate == today,
                    isYesterday = localDate == today.minusDays(1),
                    isTomorrow = localDate == today.plusDays(1),
                    programs = progs,
                )
            }

            val todayItem = parsed.filter { it.isToday }
            val pastDesc = parsed.filter { !it.isToday && !it.isTomorrow && it.dateIso < today.toString() }
                .sortedByDescending { it.dateIso }
            val futureAsc = parsed.filter { it.isTomorrow || it.dateIso > today.toString() }
                .sortedBy { it.dateIso }
            return todayItem + pastDesc + futureAsc
        }

        fun parseChannelLatestEpisodesJson(
            rawJson: String,
            zoneId: ZoneId = ZoneId.systemDefault(),
        ): List<SmotrimEpisodeCard> {
            val root = compactJson.parseToJsonElement(rawJson).jsonObject
            val arr = root["data"].asObjOrNull()
                ?.get("channel").asObjOrNull()
                ?.get("latestEpisodes").asObjOrNull()
                ?.get("data").asArrOrNull()
                ?: return emptyList()
            return arr.mapNotNull { el ->
                el.asObjOrNull()?.let { parseEpisodeCardObj(it, zoneId) }
            }.filter { it.hasPlayableMedia }
        }

        fun filterEpgSchedule(
            days: List<SmotrimEpgDay>,
            query: String,
        ): List<Pair<SmotrimEpgDay, SmotrimEpgProgram>> {
            val tokens = query.trim().lowercase().split(Regex("\\s+")).filter { it.isNotBlank() }
            if (tokens.isEmpty()) return emptyList()
            val out = mutableListOf<Pair<SmotrimEpgDay, SmotrimEpgProgram>>()
            for (day in days) {
                for (prog in day.programs) {
                    val hay = "${prog.programName} ${prog.brandTitle} ${prog.description} ${prog.genre}".lowercase()
                    if (tokens.all { hay.contains(it) }) {
                        out.add(day to prog)
                    }
                }
            }
            return out
        }
    }
}
