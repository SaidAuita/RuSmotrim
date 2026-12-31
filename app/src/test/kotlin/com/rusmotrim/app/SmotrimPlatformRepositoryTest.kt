package com.rusmotrim.app

import com.rusmotrim.app.data.api.SmotrimPlatformRepository
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId

class SmotrimPlatformRepositoryTest {

    @Test
    fun buildsDeterministicMd5GraphQlUrlWithoutNocache() {
        val q = "query Test(\$id: Int!) { brand(id: \$id) { id } }"
        val v = """{"id":58531}"""
        val url = SmotrimPlatformRepository.buildGraphQlUrl("BrandDetailQuery", q, v)
        assertTrue(url.startsWith("https://apis.smotrim.ru/graphql?page=BrandDetailQuery&body="))
        assertFalse(url.contains("nocache"))
    }

    @Test
    fun parsesGlobalSearchAllEntitiesAndFiltersRegionalContent() {
        val json = """
            {
              "data": {
                "searchFloors": [
                  {
                    "title": "Возможно вы искали",
                    "blocks": [{
                      "positions": [
                        { "data": { "__typename": "InterestingTagDTO", "tagName": "тихий дон 2015", "tagUrl": "/tag/1" } }
                      ]
                    }]
                  },
                  {
                    "title": "Фильмы и сериалы",
                    "blocks": [{
                      "positions": [
                        {
                          "data": {
                            "__typename": "Brand",
                            "id": 58531,
                            "title": "Тихий Дон",
                            "ratingKp": 8.1,
                            "yearReleasedFrom": 2015,
                            "publishedEpisodesCount": 14,
                            "isRegional": false,
                            "type": { "id": 3, "name": "Сериал", "code": "serial" },
                            "channels": [{ "id": 1, "title": "Россия 1", "isRegional": false }]
                          }
                        }
                      ]
                    }]
                  },
                  {
                    "title": "Аудиокниги",
                    "blocks": [{
                      "positions": [
                        {
                          "data": {
                            "__typename": "Brand",
                            "id": 66893,
                            "title": "Девочка-Снегурочка",
                            "isRegional": false,
                            "type": { "id": 9, "name": "Аудиокнига", "code": "audiobook" }
                          }
                        }
                      ]
                    }]
                  },
                  {
                    "title": "Сюжеты",
                    "blocks": [{
                      "positions": [
                        {
                          "data": {
                            "__typename": "Plot",
                            "id": 1001,
                            "title": "Федеральный репортаж",
                            "video": { "publicId": 555001, "duration": 180 },
                            "brand": { "id": 58500, "title": "Вести", "isRegional": false }
                          }
                        }
                      ]
                    }]
                  },
                  {
                    "title": "Региональные сюжеты",
                    "blocks": [{
                      "positions": [
                        {
                          "data": {
                            "__typename": "Plot",
                            "id": 1002,
                            "title": "Региональный репортаж Брянск",
                            "video": { "publicId": 555002, "duration": 95 },
                            "brand": { "id": 68039, "title": "Вести. Брянск", "isRegional": true }
                          }
                        }
                      ]
                    }]
                  },
                  {
                    "title": "Персоны",
                    "blocks": [{
                      "positions": [
                        {
                          "data": {
                            "__typename": "Person",
                            "id": 1106,
                            "surname": "Урсуляк",
                            "name": "Сергей",
                            "patronymic": "Владимирович",
                            "activity": "Режиссер"
                          }
                        }
                      ]
                    }]
                  }
                ]
              }
            }
        """.trimIndent()

        val parsed = SmotrimPlatformRepository.parseGlobalSearchFloorsJson(
            rawJson = json,
            query = "Тихий Дон",
            zoneId = ZoneId.of("Europe/Moscow"),
        )
        assertEquals(1, parsed.suggestedTags.size)
        assertEquals(1, parsed.moviesAndSeries.size)
        assertEquals(1, parsed.audioBrands.size)
        assertEquals(2, parsed.plots.size)
        assertEquals(1, parsed.persons.size)
        assertEquals("Сергей Урсуляк", parsed.persons.first().fullName)

        // With hideRegional = true, regional plot is hidden
        val hiddenReg = parsed.filtered(hideRegional = true)
        assertEquals(1, hiddenReg.plots.size)
        assertEquals("Федеральный репортаж", hiddenReg.plots.first().title)

        // With hideRegional = false, regional plot is visible
        val shownReg = parsed.filtered(hideRegional = false)
        assertEquals(2, shownReg.plots.size)
    }

    @Test
    fun parsesVideoAndAudioDownloadLinksAndTariffRestrictions() {
        val vodJson = """
            {
              "data": {
                "publicId": 3091980,
                "duration": 1560,
                "brand": { "id": 21865, "title": "Пешком..." },
                "episode": { "id": 3630296, "title": "Москва каминная" },
                "streams": { "m3u8": "https://vod.smotrim.ru/playlist.m3u8" },
                "directLinks": {
                  "video": [
                    { "quality": 720, "name": "720p", "link": "https://vod.smotrim.ru/720.mp4" },
                    { "quality": 1080, "name": "1080p", "link": "https://vod.smotrim.ru/1080.mp4" }
                  ],
                  "audio": [
                    { "name": "MP3", "link": "https://vod.smotrim.ru/audio.mp3" }
                  ]
                }
              }
            }
        """.trimIndent()

        val vod = SmotrimPlatformRepository.parseVodVideoJson(vodJson)
        assertTrue(vod.allowLocalDownload)
        assertEquals("https://vod.smotrim.ru/1080.mp4", vod.bestDownloadLink(1080)?.url)
        assertEquals("https://vod.smotrim.ru/720.mp4", vod.bestDownloadLink(720)?.url)
        assertEquals("https://vod.smotrim.ru/audio.mp3", vod.bestDownloadLink(1080, preferAudioOnly = true)?.url)

        val restrictedAudioJson = """
            {
              "data": {
                "publicId": 2363630,
                "duration": 200,
                "streams": {
                  "mp3": "https://podcast.smotrim.ru/audio/970.mp3",
                  "downloadAvailability": {
                    "status": "AUDIO_DISALLOW_DOWNLOAD_TARIFF",
                    "notice": "Скачать аудио можно только по подписке"
                  }
                }
              }
            }
        """.trimIndent()
        val restricted = SmotrimPlatformRepository.parseVodAudioJson(restrictedAudioJson)
        assertFalse(restricted.allowLocalDownload)
        assertNull(restricted.bestDownloadLink(preferAudioOnly = true))
        assertEquals("https://podcast.smotrim.ru/audio/970.mp3", restricted.preferredExoPlayerUrl())
    }

    @Test
    fun compactsSmotrim100ChannelTitlesAndAgeLabels() {
        assertEquals("Классика", SmotrimPlatformRepository.compactSmotrimChannelTitle("Смотрим 100% Классика"))
        assertEquals("Сериал", SmotrimPlatformRepository.compactSmotrimChannelTitle("Смотрим 100% Сериал"))
        assertEquals("Горького", SmotrimPlatformRepository.compactSmotrimChannelTitle("Смотрим 100% Горького"))
        assertEquals("100 к 1", SmotrimPlatformRepository.compactSmotrimChannelTitle("Смотрим 100% к 1"))
        assertEquals("Россия К", SmotrimPlatformRepository.compactSmotrimChannelTitle("Россия К"))
        assertEquals("16+", SmotrimPlatformRepository.formatAgeRestrictionRu("Age16"))
        assertEquals("12+", SmotrimPlatformRepository.formatAgeRestrictionRu("Age12"))
    }

    @Test
    fun groupsWatchHistoryByThisMonthLastMonthAndComputesStats() {
        val zone = ZoneId.of("Europe/Moscow")
        val today = java.time.LocalDate.of(2026, 12, 30)
        fun ts(y: Int, m: Int, d: Int, h: Int = 12): Long =
            java.time.LocalDate.of(y, m, d).atTime(h, 0).atZone(zone).toInstant().toEpochMilli()

        val records = listOf(
            com.rusmotrim.app.data.model.WatchProgressRecord(
                workId = "smotrim_video:1",
                title = "Сегодняшний выпуск",
                positionMs = 15 * 60_000L,
                durationMs = 30 * 60_000L,
                updatedAtMs = ts(2026, 12, 30, 9),
            ),
            com.rusmotrim.app.data.model.WatchProgressRecord(
                workId = "smotrim_video:2",
                title = "Декабрьский фильм",
                positionMs = 95 * 60_000L,
                durationMs = 100 * 60_000L,
                updatedAtMs = ts(2026, 12, 10, 20),
            ),
            com.rusmotrim.app.data.model.WatchProgressRecord(
                workId = "smotrim_audio:3",
                title = "Ноябрьский радиоспектакль",
                positionMs = 40 * 60_000L,
                durationMs = 60 * 60_000L,
                isAudio = true,
                updatedAtMs = ts(2026, 11, 18, 21),
            ),
            com.rusmotrim.app.data.model.WatchProgressRecord(
                workId = "smotrim_video:4",
                title = "Октябрьская передача",
                positionMs = 20 * 60_000L,
                durationMs = 40 * 60_000L,
                updatedAtMs = ts(2026, 10, 5, 18),
            ),
        )

        val chips = com.rusmotrim.app.ui.screens.WatchHistoryTimeGrouping.buildAvailablePeriodChips(records, today, zone)
        val countsByKey = chips.associate { it.first.key to it.second }
        assertEquals(4, countsByKey["all"])
        assertEquals(1, countsByKey["today"])
        assertEquals(2, countsByKey["this_month"])
        assertEquals(1, countsByKey["last_month"])
        assertEquals(1, countsByKey["ym:2026-10"])

        assertEquals(
            "Сегодня",
            com.rusmotrim.app.ui.screens.WatchHistoryTimeGrouping.sectionHeaderForTimestamp(records[0].updatedAtMs, today, zone),
        )
        assertEquals(
            "В этом месяце • Декабрь",
            com.rusmotrim.app.ui.screens.WatchHistoryTimeGrouping.sectionHeaderForTimestamp(records[1].updatedAtMs, today, zone),
        )
        assertEquals(
            "В прошлом месяце • Ноябрь",
            com.rusmotrim.app.ui.screens.WatchHistoryTimeGrouping.sectionHeaderForTimestamp(records[2].updatedAtMs, today, zone),
        )
        assertEquals(
            "Октябрь",
            com.rusmotrim.app.ui.screens.WatchHistoryTimeGrouping.sectionHeaderForTimestamp(records[3].updatedAtMs, today, zone),
        )

        val stats = com.rusmotrim.app.ui.screens.WatchHistoryTimeGrouping.computeStats(records)
        assertEquals(4, stats.totalCount)
        assertEquals(170, stats.watchedTotalMinutes)
        assertEquals("2 ч 50 мин", stats.formattedTotalTimeRu)
        assertEquals(3, stats.videoCount)
        assertEquals(1, stats.audioCount)
        assertEquals(1, stats.completedCount)
        assertEquals(3, stats.inProgressCount)
    }

    @Test
    fun liveSmokeCheckFullSmotrimPlatform() = runBlocking {
        val repo = SmotrimPlatformRepository()
        val liveKultura = repo.fetchLiveChannel(4)
        if (liveKultura.isFailure) return@runBlocking // Skip if offline

        assertEquals("Россия К", liveKultura.getOrThrow().title)
        val liveRossiya1 = repo.fetchLiveChannel(1).getOrThrow()
        assertEquals("Россия 1", liveRossiya1.title)
        val liveRadio = repo.fetchLiveChannel(81).getOrThrow()
        assertTrue(liveRadio.preferredStreamUrl.isNotBlank())

        val search = repo.searchGlobal("Тихий Дон").getOrThrow()
        assertTrue(search.moviesAndSeries.isNotEmpty())

        val detail = repo.fetchBrandDetail(58531).getOrThrow()
        assertEquals("Тихий Дон", detail.card.title)
        val eps = repo.fetchBrandEpisodes(58531, first = 3).getOrThrow()
        assertTrue(eps.episodes.isNotEmpty())
        val firstVodId = eps.episodes.first().vodPublicId!!
        val vod = repo.fetchVodStreams(firstVodId).getOrThrow()
        assertNotNull(vod.bestDownloadLink(1080))

        val ussrCinema = repo.fetchCinemaCatalogFilter("/movie/su", freeOnly = true, batchPages = 2).getOrThrow()
        assertTrue(ussrCinema.brands.size >= 15)
        assertTrue(ussrCinema.facets.isNotEmpty())
    }

    @Test
    fun parsesCinemaCatalogFilterFacetsPaginationAndClientFilters() {
        assertEquals(
            "/movie/detectives?filter&subscription=free",
            SmotrimPlatformRepository.applyCinemaUrlModifiers("/movie/detectives", freeOnly = true),
        )
        assertEquals(
            "/movie/detectives",
            SmotrimPlatformRepository.applyCinemaUrlModifiers("/movie/detectives?filter&subscription=free", freeOnly = false),
        )

        val rawCinemaJson = """
            {
              "data": {
                "catalogFilter": {
                  "title": "Фильмы",
                  "url": "/movie/su?filter&subscription=free",
                  "paginatorInfo": {
                    "currentPage": 1,
                    "lastPage": 119,
                    "hasMorePages": true,
                    "total": 1772
                  },
                  "paginator": {
                    "pages": [
                      { "page": 1, "name": "current", "link": "/movie/su?filter&subscription=free" },
                      { "page": 2, "name": "next", "link": "/movie/su/page2?filter&subscription=free" }
                    ]
                  },
                  "filters": [
                    {
                      "name": "genres",
                      "placeholder": "Все жанры",
                      "options": [
                        { "name": "Все жанры", "url": "/movie/su", "isSelected": true },
                        { "name": "Комедии", "url": "/movie/comedies/su", "isSelected": false }
                      ]
                    }
                  ],
                  "data": [
                    {
                      "id": 101,
                      "title": "12 стульев",
                      "ratingKp": 8.3,
                      "yearReleasedFrom": 1976,
                      "publishedEpisodesCount": 4,
                      "numberOfEpisodesFree": 4,
                      "type": { "id": 1, "name": "Фильм", "code": "film" },
                      "tariff": { "id": 4, "name": "Без подписки", "code": "public_content" },
                      "genres": [{ "name": "Комедии" }, { "name": "Экранизации" }],
                      "countries": [{ "name": "Союз Советских Социалистических республик" }],
                      "studios": [{ "title": "Экран" }]
                    },
                    {
                      "id": 102,
                      "title": "Морозко",
                      "ratingKp": 8.2,
                      "yearReleasedFrom": 1964,
                      "publishedEpisodesCount": 1,
                      "numberOfEpisodesFree": 1,
                      "type": { "id": 1, "name": "Фильм", "code": "film" },
                      "tariff": { "id": 4, "name": "Без подписки", "code": "public_content" },
                      "genres": [{ "name": "Сказки" }, { "name": "Комедии" }],
                      "countries": [{ "name": "Союз Советских Социалистических республик" }],
                      "studios": [{ "title": "Киностудия Горького" }]
                    }
                  ]
                }
              }
            }
        """.trimIndent()

        val page = SmotrimPlatformRepository.parseCinemaCatalogFilterJson(rawCinemaJson)
        assertEquals(1772, page.totalCount)
        assertEquals("/movie/su/page2?filter&subscription=free", page.nextPageUrl)
        assertEquals(1, page.facets.size)
        assertEquals(2, page.brands.size)
        assertEquals("СССР", page.brands.first().compactCountriesLabel)
        assertTrue(page.brands.first().isFreeContent)

        val state70s = com.rusmotrim.app.ui.CinemaUiState(
            selectedTab = com.rusmotrim.app.data.model.CinemaFormatTab.MOVIES,
            eraPreset = com.rusmotrim.app.data.model.CinemaEraPreset.SOVIET_70S,
            ratingFilter = com.rusmotrim.app.data.model.CinemaRatingFilter.KP_8_PLUS,
            episodesFormatFilter = com.rusmotrim.app.data.model.CinemaEpisodesFormatFilter.MINI_SERIES,
            rawBrands = page.brands,
        )
        val filtered70s = state70s.displayedBrands()
        assertEquals(1, filtered70s.size)
        assertEquals("12 стульев", filtered70s.first().title)

        val stateGorky = com.rusmotrim.app.ui.CinemaUiState(
            selectedTab = com.rusmotrim.app.data.model.CinemaFormatTab.MOVIES,
            studioQueryFilter = "Горького",
            rawBrands = page.brands,
        )
        assertEquals(listOf("Морозко"), stateGorky.displayedBrands().map { it.title })

        // Verify Documentaries tab does NOT falsely count its own base genre (/movie/documentaries) as an active filter
        val docFacet = com.rusmotrim.app.data.model.CinemaFacetGroup(
            key = "genres",
            placeholder = "Все жанры",
            options = listOf(
                com.rusmotrim.app.data.model.CinemaFacetOption("Все жанры", "/movie", false),
                com.rusmotrim.app.data.model.CinemaFacetOption("Документальные", "/movie/documentaries", true),
            ),
        )
        val docState = com.rusmotrim.app.ui.CinemaUiState(
            selectedTab = com.rusmotrim.app.data.model.CinemaFormatTab.DOCUMENTARIES,
            facets = listOf(docFacet),
        )
        assertEquals(0, docState.activeFiltersCount)

        // Verify splitting compound multi-cartoon EPG program slot titles
        assertEquals(
            listOf("Зимняя сказка", "Терем-теремок", "Падал прошлогодний снег"),
            SmotrimPlatformRepository.splitCompoundProgramQuery("Зимняя сказка. Терем-теремок. Падал прошлогодний снег"),
        )
    }
}
