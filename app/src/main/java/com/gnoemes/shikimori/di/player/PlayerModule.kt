package com.gnoemes.shikimori.di.player

import com.gnoemes.shikimori.presentation.view.player.embedded.provider.EmbeddedPlayerResourceProvider
import com.gnoemes.shikimori.presentation.view.player.embedded.provider.EmbeddedPlayerResourceProviderImpl
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.components.ActivityRetainedComponent

@Module
@InstallIn(ActivityRetainedComponent::class)
interface PlayerModule {

    @Binds
    fun bindResourceProvivder(resourceProvider: EmbeddedPlayerResourceProviderImpl): EmbeddedPlayerResourceProvider

}