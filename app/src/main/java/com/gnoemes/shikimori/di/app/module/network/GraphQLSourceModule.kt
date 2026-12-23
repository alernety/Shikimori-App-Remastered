package com.gnoemes.shikimori.di.app.module.network

import com.gnoemes.shikimori.data.repository.common.GenreGraphQLSource
import com.gnoemes.shikimori.data.repository.common.impl.GenreGraphQLSourceImpl
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
interface GraphQLSourceModule {

    @Binds
    @Singleton
    fun bindGenreGraphQLSource(impl: GenreGraphQLSourceImpl): GenreGraphQLSource
}
