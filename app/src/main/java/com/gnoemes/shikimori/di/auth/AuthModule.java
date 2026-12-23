package com.gnoemes.shikimori.di.auth;

import com.gnoemes.shikimori.domain.auth.AuthInteractor;
import com.gnoemes.shikimori.domain.auth.AuthInteractorImpl;

import dagger.Binds;
import dagger.Module;
import dagger.hilt.InstallIn;
import dagger.hilt.components.SingletonComponent;

@Module
@InstallIn(SingletonComponent.class)
public interface AuthModule {

    @Binds
    AuthInteractor bindAuthInteractor(AuthInteractorImpl interactor);

}