package com.gnoemes.shikimori.di.search;

import com.gnoemes.shikimori.domain.search.SearchInteractor;
import com.gnoemes.shikimori.domain.search.SearchInteractorImpl;

import dagger.Binds;
import dagger.Module;
import dagger.hilt.InstallIn;
import dagger.hilt.components.SingletonComponent;

@Module
@InstallIn(SingletonComponent.class)
public interface SearchInteractorModule {

    @Binds
    SearchInteractor bindSearchInteractor(SearchInteractorImpl interactor);

}
