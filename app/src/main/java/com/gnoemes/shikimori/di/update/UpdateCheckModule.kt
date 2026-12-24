package com.gnoemes.shikimori.di.update

import com.gnoemes.shikimori.ui.update.UpdateCheckRepository
import com.gnoemes.shikimori.ui.update.UpdateCheckRepositoryImpl
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers

@Module
@InstallIn(SingletonComponent::class)
interface UpdateCheckModule {

    @Binds
    fun bindUpdateCheckRepository(impl: UpdateCheckRepositoryImpl): UpdateCheckRepository

    companion object {
        @Provides
        fun provideIoDispatcher(): CoroutineDispatcher = Dispatchers.IO
    }
}