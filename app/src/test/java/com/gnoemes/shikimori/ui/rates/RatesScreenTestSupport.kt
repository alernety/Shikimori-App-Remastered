package com.gnoemes.shikimori.ui.rates

import com.gnoemes.shikimori.entity.anime.domain.Anime
import com.gnoemes.shikimori.entity.anime.domain.AnimeType
import com.gnoemes.shikimori.entity.common.domain.Image
import com.gnoemes.shikimori.entity.common.domain.Status
import com.gnoemes.shikimori.entity.manga.domain.Manga
import com.gnoemes.shikimori.entity.manga.domain.MangaType
import com.gnoemes.shikimori.entity.rates.domain.PinnedRate
import com.gnoemes.shikimori.entity.rates.domain.Rate
import com.gnoemes.shikimori.entity.rates.domain.RateStatus
import com.gnoemes.shikimori.entity.rates.presentation.RateViewModel
import com.gnoemes.shikimori.ui.rates.converter.RateViewModelConverter

const val TEST_USER_ID = 7L
const val TEST_TIMEOUT_MS = 20_000L

class FakeRateViewModelConverter : RateViewModelConverter {

    override fun apply(t: List<Any>, pinned: List<PinnedRate>): List<Any> =
            t.map { if (it is Rate) convert(it, pinned) else it }

    private fun convert(rate: Rate, pinned: List<PinnedRate>): RateViewModel {
        val contentId = rate.anime?.id ?: rate.manga!!.id
        val pinnedRate = pinned.find { it.id == contentId }
        return RateViewModel(
                rate.id,
                contentId,
                rate.type,
                rate.anime?.image ?: rate.manga!!.image,
                rate.anime?.name ?: rate.manga!!.name,
                "",
                rate.score.toString(),
                (rate.episodes ?: rate.chapters ?: 0).toString(),
                rate,
                pinnedRate != null,
                pinnedRate?.order ?: 0
        )
    }
}

fun animeRate(id: Long, name: String, status: RateStatus = RateStatus.WATCHING, episodes: Int = 5): Rate {
    val anime = Anime(id, name, null, Image(null, null, null, null), "", AnimeType.TV, 8.0,
            Status.ONGOING, episodes, episodes, null, null)
    return Rate(id, 8, status, null, null, episodes, null, null, null, null, null, anime, null)
}

fun mangaRate(id: Long, name: String, status: RateStatus = RateStatus.WATCHING, chapters: Int = 20): Rate {
    val manga = Manga(id, name, null, Image(null, null, null, null), "", MangaType.MANGA, 7.0,
            Status.ONGOING, 3, chapters, null, null)
    return Rate(id, 7, status, null, null, null, chapters, 3, null, null, null, null, manga)
}