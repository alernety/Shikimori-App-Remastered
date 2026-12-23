package com.gnoemes.shikimori.di.topic

import com.gnoemes.shikimori.data.repository.topic.TopicRepository
import com.gnoemes.shikimori.data.repository.topic.TopicRepositoryImpl
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
interface TopicRepositoryModule {

    @Binds
    fun bindRepository(rep: TopicRepositoryImpl): TopicRepository
}