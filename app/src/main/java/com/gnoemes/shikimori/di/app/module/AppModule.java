package com.gnoemes.shikimori.di.app.module;

import android.content.Context;

import javax.inject.Singleton;

import dagger.Module;
import dagger.Provides;
import dagger.hilt.InstallIn;
import dagger.hilt.android.qualifiers.ApplicationContext;
import dagger.hilt.components.SingletonComponent;

@Module
@InstallIn(SingletonComponent.class)
public interface AppModule {

    @Provides
    @Singleton
    static Context provideContext(@ApplicationContext Context context) {
        return context;
    }

}