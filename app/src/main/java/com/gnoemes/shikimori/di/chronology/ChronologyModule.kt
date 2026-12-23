package com.gnoemes.shikimori.di.chronology

import com.gnoemes.shikimori.domain.chronology.ChronologyInteractor
import com.gnoemes.shikimori.domain.chronology.ChronologyInteratorImpl
import com.gnoemes.shikimori.presentation.presenter.chronology.converter.ChronologyViewModelConverter
import com.gnoemes.shikimori.presentation.presenter.chronology.converter.ChronologyViewModelConverterImpl
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.components.FragmentComponent

@Module
@InstallIn(FragmentComponent::class)
interface ChronologyModule {

    @Binds
    fun bindConverter(converter: ChronologyViewModelConverterImpl): ChronologyViewModelConverter

    @Binds
    fun bindInteractor(interactor: ChronologyInteratorImpl): ChronologyInteractor
}