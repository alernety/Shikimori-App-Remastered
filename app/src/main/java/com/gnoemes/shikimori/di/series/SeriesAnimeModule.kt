package com.gnoemes.shikimori.di.series

import android.content.Context
import com.gnoemes.shikimori.data.network.AnimeSource
import com.gnoemes.shikimori.data.network.VideoApi
import com.gnoemes.shikimori.data.network.impl.ShimoriAnimeSourceImpl
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
class SeriesAnimeModule {

    @Provides
    @Singleton
    fun provideAnimeSource(context: Context, videoApi: VideoApi) : AnimeSource {
      return  ShimoriAnimeSourceImpl(videoApi)
    }
}