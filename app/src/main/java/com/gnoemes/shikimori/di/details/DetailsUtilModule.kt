package com.gnoemes.shikimori.di.details

import com.gnoemes.shikimori.ui.common.converter.*
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
interface DetailsUtilModule {

    @Binds
    @Singleton
    fun bindDetailsContentViewModelConverter(converter: DetailsContentViewModelConverterImpl): DetailsContentViewModelConverter
}