package com.gnoemes.shikimori.di.details

import com.gnoemes.shikimori.presentation.presenter.common.converter.*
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
    fun bindFranchiseNodeViewModelConverter(converter: FranchiseNodeViewModelConverterImpl): FranchiseNodeViewModelConverter

    @Binds
    @Singleton
    fun bindDetailsContentViewModelConverter(converter: DetailsContentViewModelConverterImpl): DetailsContentViewModelConverter
}