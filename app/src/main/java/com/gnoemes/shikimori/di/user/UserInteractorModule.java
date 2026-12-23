package com.gnoemes.shikimori.di.user;

import com.gnoemes.shikimori.domain.user.UserInteractor;
import com.gnoemes.shikimori.domain.user.UserInteractorImpl;

import dagger.Binds;
import dagger.Module;
import dagger.hilt.InstallIn;
import dagger.hilt.components.SingletonComponent;
import javax.inject.Singleton;

@Module
@InstallIn(SingletonComponent.class)
public interface UserInteractorModule {

    @Binds
    @Singleton
    UserInteractor bindUserInteractor(UserInteractorImpl interactor);
}
