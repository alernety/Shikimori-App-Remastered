package com.gnoemes.shikimori.data.network.impl

import android.net.Uri
import com.gnoemes.shikimori.BuildConfig
import com.gnoemes.shikimori.data.network.AnimeSource
import com.gnoemes.shikimori.data.network.VideoApi
import com.gnoemes.shikimori.entity.series.data.EpisodeResponse
import com.gnoemes.shikimori.entity.series.data.TranslationResponse
import com.gnoemes.shikimori.entity.series.data.kodik.KodikSearchResponse
import com.gnoemes.shikimori.entity.series.domain.TranslationType
import io.reactivex.Single
import javax.inject.Inject
import kotlin.random.Random

class ShimoriAnimeSourceImpl @Inject constructor(
        private val api: VideoApi
) : AnimeSource {

    /**
     * Kodik knows how many episodes it has - every search result carries the number for its own
     * translation, so the list is as long as the most complete translation.
     */
    override fun getEpisodes(id: Long, name: String): Single<List<EpisodeResponse>> {
        return searchKodik(id)
                .map { results -> results.map { it.episodes }.maxOrNull() ?: 0 }
                .map { episodes ->
                    (0..episodes).map {
                        EpisodeResponse(
                                it.toLong(),
                                it,
                                id,
                                emptyList(),
                                "",
                                emptyList()
                        )
                    }
                }
    }

    /**
     * One kodik search result is one translation of the whole title, so an episode's translations
     * are the results that actually carry a link for that episode.
     */
    override fun getTranslations(animeId: Long, name: String, episodeId: Long, type: TranslationType): Single<List<TranslationResponse>> {
        return searchKodik(animeId)
                .map { results ->
                    results.asSequence()
                            .filter { it.translation?.type == type }
                            .mapNotNull { result ->
                                val url = result.episodeUrl(episodeId)?.let(::absoluteUrl)
                                        ?: return@mapNotNull null

                                TranslationResponse(
                                        Random.nextLong(),
                                        animeId,
                                        episodeId.toInt(),
                                        type,
                                        result.quality,
                                        Uri.parse(url).host,
                                        result.translation?.title ?: "",
                                        result.episodes,
                                        url
                                )
                            }
                            .toList()
                }
    }

    private fun searchKodik(animeId: Long): Single<List<KodikSearchResponse.Result>> =
            api.getKodikSearch(BuildConfig.KodikToken, animeId, true, true)
                    .map { it.results ?: emptyList() }

    //kodik answers with scheme relative links
    private fun absoluteUrl(url: String): String = if (url.startsWith("http")) url else "https:$url"
}