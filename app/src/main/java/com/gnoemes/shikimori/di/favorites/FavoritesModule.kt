package com.gnoemes.shikimori.di.favorites

import com.gnoemes.shikimori.presentation.presenter.favorites.converter.FavoriteViewModelConverter
import com.gnoemes.shikimori.presentation.presenter.favorites.converter.FavoriteViewModelConverterImpl
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.components.FragmentComponent

@Module
@InstallIn(FragmentComponent::class)
interface FavoritesModule {

    @Binds
    fun bindConverter(converter: FavoriteViewModelConverterImpl): FavoriteViewModelConverter

}