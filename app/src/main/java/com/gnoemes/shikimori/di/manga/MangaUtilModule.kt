package com.gnoemes.shikimori.di.manga

import com.gnoemes.shikimori.data.repository.manga.converter.MangaDetailsResponseConverter
import com.gnoemes.shikimori.data.repository.manga.converter.MangaDetailsResponseConverterImpl
import com.gnoemes.shikimori.presentation.presenter.manga.converter.MangaDetailsViewModelConverter
import com.gnoemes.shikimori.presentation.presenter.manga.converter.MangaDetailsViewModelConverterImpl
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
interface MangaUtilModule {

    @Binds
    @Singleton
    fun bindMangaViewModelConverter(converter : MangaDetailsViewModelConverterImpl) : MangaDetailsViewModelConverter

    @Binds
    @Singleton
    fun bindMangaDetailsResponseConverter(responseConverter: MangaDetailsResponseConverterImpl): MangaDetailsResponseConverter

}