package com.gnoemes.shikimori.data.repository.common

import com.gnoemes.shikimori.entity.common.data.GenreResponse
import io.reactivex.Single

interface GenreGraphQLSource {

    fun getAnimeGenres(): Single<List<GenreResponse>>

    fun getMangaGenres(): Single<List<GenreResponse>>
}
