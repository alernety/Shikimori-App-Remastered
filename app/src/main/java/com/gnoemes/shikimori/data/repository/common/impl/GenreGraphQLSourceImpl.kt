package com.gnoemes.shikimori.data.repository.common.impl

import com.apollographql.apollo.ApolloClient
import com.gnoemes.shikimori.data.graphql.AnimeGenresQuery
import com.gnoemes.shikimori.data.graphql.type.GenreKindEnum
import com.gnoemes.shikimori.data.graphql.MangaGenresQuery
import com.gnoemes.shikimori.data.graphql.rxQuery
import com.gnoemes.shikimori.data.repository.common.GenreGraphQLSource
import com.gnoemes.shikimori.entity.common.data.GenreResponse
import io.reactivex.Single
import javax.inject.Inject

class GenreGraphQLSourceImpl @Inject constructor(
        private val apolloClient: ApolloClient
) : GenreGraphQLSource {

    override fun getAnimeGenres(): Single<List<GenreResponse>> {
        return apolloClient.rxQuery(AnimeGenresQuery())
                .map { response -> response.genres.map { it.toGenreResponse() } }
    }

    override fun getMangaGenres(): Single<List<GenreResponse>> {
        return apolloClient.rxQuery(MangaGenresQuery())
                .map { response -> response.genres.map { it.toGenreResponse() } }
    }

    private fun AnimeGenresQuery.Genre.toGenreResponse(): GenreResponse = GenreResponse(
            id = id?.toString()?.toLongOrNull() ?: 0L,
            name = name ?: "",
            nameRu = russian,
            type = kind?.toGenreKindString()
    )

    private fun MangaGenresQuery.Genre.toGenreResponse(): GenreResponse = GenreResponse(
            id = id?.toString()?.toLongOrNull() ?: 0L,
            name = name ?: "",
            nameRu = russian,
            type = kind?.toGenreKindString()
    )

    private fun GenreKindEnum.toGenreKindString(): String = name.lowercase()
}
