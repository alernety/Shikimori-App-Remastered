package com.gnoemes.shikimori.di.forum

import com.gnoemes.shikimori.ui.forum.converter.ForumConverter
import com.gnoemes.shikimori.ui.forum.converter.ForumConverterImpl
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.components.FragmentComponent

@Module
@InstallIn(FragmentComponent::class)
interface ForumModule {

    @Binds
    fun bindConverter(converter: ForumConverterImpl): ForumConverter

}