package com.gnoemes.shikimori.di.series

import com.gnoemes.shikimori.data.repository.series.shikimori.DynamicAgentRepository
import com.gnoemes.shikimori.data.repository.series.shikimori.DynamicAgentRepositoryImpl
import com.gnoemes.shikimori.data.repository.series.shikimori.SeriesRepository
import com.gnoemes.shikimori.data.repository.series.shikimori.SeriesRepositoryImpl
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
interface SeriesRepositoryModule {

    @Binds
    @Singleton
    fun bindSeriesRepository(seriesRepository: SeriesRepositoryImpl): SeriesRepository

    @Binds
    @Singleton
    fun bindDynamicAgentRepository(repository: DynamicAgentRepositoryImpl): DynamicAgentRepository

}