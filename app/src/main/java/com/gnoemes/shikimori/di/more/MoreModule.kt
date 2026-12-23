package com.gnoemes.shikimori.di.more

import com.gnoemes.shikimori.presentation.presenter.more.provider.MoreResourceProvider
import com.gnoemes.shikimori.presentation.presenter.more.provider.MoreResourceProviderImpl
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.components.FragmentComponent

@Module
@InstallIn(FragmentComponent::class)
interface MoreModule {

    @Binds
    fun bindResourecProvider(resourceProvider: MoreResourceProviderImpl) : MoreResourceProvider

}