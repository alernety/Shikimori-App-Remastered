package com.gnoemes.shikimori.di.club

import com.gnoemes.shikimori.presentation.presenter.clubs.converter.UserClubViewModelConverter
import com.gnoemes.shikimori.presentation.presenter.clubs.converter.UserClubViewModelConverterImpl
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.components.FragmentComponent

@Module
@InstallIn(FragmentComponent::class)
interface UserClubsModule {

    @Binds
    fun provideConverter(converter: UserClubViewModelConverterImpl): UserClubViewModelConverter

}