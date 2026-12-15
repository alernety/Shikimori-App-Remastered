package com.gnoemes.shikimori.di.app.module.network

import com.gnoemes.shikimori.data.repository.common.GenreGraphQLSource
import com.gnoemes.shikimori.data.repository.common.impl.GenreGraphQLSourceImpl
import dagger.Binds
import dagger.Module
import dagger.Reusable

@Module
interface GraphQLSourceModule {

    @Binds
    @Reusable
    fun bindGenreGraphQLSource(impl: GenreGraphQLSourceImpl): GenreGraphQLSource
}
