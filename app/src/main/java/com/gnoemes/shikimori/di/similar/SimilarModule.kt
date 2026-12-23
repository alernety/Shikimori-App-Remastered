package com.gnoemes.shikimori.di.similar

import com.gnoemes.shikimori.presentation.presenter.similar.converter.SimilarViewModelConverter
import com.gnoemes.shikimori.presentation.presenter.similar.converter.SimilarViewModelConverterImpl
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.components.FragmentComponent

@Module
@InstallIn(FragmentComponent::class)
interface SimilarModule {

    @Binds
    fun similarConverter(converter: SimilarViewModelConverterImpl): SimilarViewModelConverter

}