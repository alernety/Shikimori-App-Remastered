package com.gnoemes.shikimori.di.friends

import com.gnoemes.shikimori.presentation.presenter.friends.converter.FriendsViewModelConverter
import com.gnoemes.shikimori.presentation.presenter.friends.converter.FriendsViewModelConverterImpl
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.components.FragmentComponent

@Module
@InstallIn(FragmentComponent::class)
interface FriendsModule {

    @Binds
    fun provideConverter(converter: FriendsViewModelConverterImpl): FriendsViewModelConverter

}