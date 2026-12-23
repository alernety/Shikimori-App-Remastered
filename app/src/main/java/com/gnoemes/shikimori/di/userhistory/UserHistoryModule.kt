package com.gnoemes.shikimori.di.userhistory

import com.gnoemes.shikimori.presentation.presenter.userhistory.conveter.UserHistoryViewModelConverter
import com.gnoemes.shikimori.presentation.presenter.userhistory.conveter.UserHistoryViewModelConverterImpl
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.components.FragmentComponent

@Module
@InstallIn(FragmentComponent::class)
interface UserHistoryModule {

    @Binds
    fun bindConverter(converter: UserHistoryViewModelConverterImpl): UserHistoryViewModelConverter

}