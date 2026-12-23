package com.gnoemes.shikimori.di.rate

import com.gnoemes.shikimori.data.local.db.PinnedRateDbSource
import com.gnoemes.shikimori.data.local.db.impl.PinnedRateDbSourceImpl
import com.gnoemes.shikimori.data.repository.rates.PinnedRateRepository
import com.gnoemes.shikimori.data.repository.rates.PinnedRateRepositoryImpl
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
interface SyncModule {

    @Binds
    @Singleton
    fun bindPinnedSource(source : PinnedRateDbSourceImpl) : PinnedRateDbSource

    @Binds
    @Singleton
    fun bindPinnedRepo(repo : PinnedRateRepositoryImpl) : PinnedRateRepository

}