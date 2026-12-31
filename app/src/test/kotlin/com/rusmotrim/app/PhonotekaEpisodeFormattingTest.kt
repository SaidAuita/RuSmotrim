package com.rusmotrim.app

import com.rusmotrim.app.data.model.EpisodeSortOrder
import com.rusmotrim.app.data.model.SmotrimEpisodeCard
import com.rusmotrim.app.ui.SmotrimViewModel
import org.junit.Assert.assertEquals
import org.junit.Test

class PhonotekaEpisodeFormattingTest {

    @Test
    fun metelChaptersSortDeterministicallyAndFormatClearly() {
        val brandTitle = "Повести покойного Ивана Петровича Белкина. Метель. Читает Юрий Соломин"
        // Exact scrambled CMS numbers & identical airDate returned by Smotrim for brand 64882:
        val rawFromServer = listOf(
            SmotrimEpisodeCard(
                episodeId = 2255797,
                title = "Первая серия",
                number = 3,
                airDateRaw = "2020-03-20T00:01:00+0300",
                audioPublicId = 2478990,
                brandTitle = brandTitle,
            ),
            SmotrimEpisodeCard(
                episodeId = 2255801,
                title = "Вторая серия",
                number = 4,
                airDateRaw = "2020-03-20T00:01:00+0300",
                audioPublicId = 2478991,
                brandTitle = brandTitle,
            ),
            SmotrimEpisodeCard(
                episodeId = 2255768,
                title = "Четвертая серия",
                number = 1,
                airDateRaw = "2020-03-20T00:01:00+0300",
                audioPublicId = 2478994,
                brandTitle = brandTitle,
            ),
            SmotrimEpisodeCard(
                episodeId = 2255771,
                title = "Третья серия",
                number = 2,
                airDateRaw = "2020-03-20T00:01:00+0300",
                audioPublicId = 2478992,
                brandTitle = brandTitle,
            ),
        )

        assertEquals(listOf(1, 2, 4, 3), rawFromServer.map { it.extractTitleSequenceNumber() })

        val sorted = SmotrimViewModel.sortBrandEpisodesDeterministically(
            episodes = rawFromServer,
            sortOrder = EpisodeSortOrder.CHRONOLOGICAL_ASC,
            isAudioBookOrPlay = true,
        )

        assertEquals(
            listOf("Первая серия", "Вторая серия", "Третья серия", "Четвертая серия"),
            sorted.map { it.title },
        )

        val formattedTitles = sorted.mapIndexed { idx, ep ->
            val partNum = ep.extractTitleSequenceNumber() ?: (idx + 1)
            ep.formatInsideBrandTitle(
                parentBrandTitle = brandTitle,
                isMultiPartBrand = true,
                isAudioBookOrPlay = true,
                resolvedPartNumber = partNum,
            )
        }
        assertEquals(
            listOf(
                "Часть 1 • Первая серия",
                "Часть 2 • Вторая серия",
                "Часть 3 • Третья серия",
                "Часть 4 • Четвертая серия",
            ),
            formattedTitles,
        )
    }

    @Test
    fun podcastMaterialsPartSuffixStripsBrandPrefixCleanly() {
        val brandTitle = "Александр Мирер \"Главный полдень\""
        val ep = SmotrimEpisodeCard(
            episodeId = 9250721,
            title = "Александр Мирер \"Главный полдень\". Часть 7-я",
            number = 142,
            audioPublicId = 6026844,
            brandTitle = "Литературный сериал",
        )
        assertEquals(7, ep.extractTitleSequenceNumber())
        assertEquals(
            "Часть 7-я",
            ep.formatInsideBrandTitle(
                parentBrandTitle = brandTitle,
                isMultiPartBrand = true,
                isAudioBookOrPlay = true,
                resolvedPartNumber = 7,
            ),
        )
    }
}
