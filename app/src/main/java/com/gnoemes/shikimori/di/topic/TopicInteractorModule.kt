package com.gnoemes.shikimori.di.topic

import com.gnoemes.shikimori.domain.topic.TopicInteractor
import com.gnoemes.shikimori.domain.topic.TopicInteractorImpl
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
interface TopicInteractorModule {

    @Binds
    fun bindInteractor(interactor : TopicInteractorImpl) : TopicInteractor
}