package com.gnoemes.shikimori.di.series

import com.gnoemes.shikimori.domain.series.SeriesInteractor
import com.gnoemes.shikimori.domain.series.SeriesInteractorImpl
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
interface SeriesInteractorModule {
    @Binds
    @Singleton
    fun bindSeriesInteractor(interactor: SeriesInteractorImpl): SeriesInteractor
}