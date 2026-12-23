package com.gnoemes.shikimori.di.rate

import com.gnoemes.shikimori.data.local.db.TranslationSettingDbSource
import com.gnoemes.shikimori.data.local.db.impl.TranslationSettingDbSourceImpl
import com.gnoemes.shikimori.data.repository.progress.AnimeProgressRepository
import com.gnoemes.shikimori.data.repository.progress.AnimeProgressRepositoryImpl
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
interface AnimeProgressModule {

    @Binds
    @Singleton
    fun bindAnimeProgressRepository(repository: AnimeProgressRepositoryImpl): AnimeProgressRepository

    @Binds
    @Singleton
    fun bindTranslationSettingSoure(source : TranslationSettingDbSourceImpl) : TranslationSettingDbSource
}