package com.gnoemes.shikimori.di.similar

import com.gnoemes.shikimori.domain.similar.SimilarInteractor
import com.gnoemes.shikimori.domain.similar.SimilarInteractorImpl
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
interface SimilarInteractorModule {
    @Binds
    fun bindInteractor(interactor: SimilarInteractorImpl): SimilarInteractor
}