package com.gnoemes.shikimori.di.similar

import com.gnoemes.shikimori.ui.similar.SimilarViewModelConverter
import com.gnoemes.shikimori.ui.similar.SimilarViewModelConverterImpl
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
interface SimilarModule {

    @Binds
    fun similarConverter(converter: SimilarViewModelConverterImpl): SimilarViewModelConverter

}