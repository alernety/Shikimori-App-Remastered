package com.gnoemes.shikimori.di.anime;

import com.gnoemes.shikimori.data.repository.anime.AnimeRepository;
import com.gnoemes.shikimori.data.repository.anime.GraphQLAnimeRepositoryImpl;

import dagger.Binds;
import dagger.Module;
import dagger.hilt.InstallIn;
import dagger.hilt.components.SingletonComponent;

@Module
@InstallIn(SingletonComponent.class)
public interface AnimeRepositoryModule {

    @Binds
    AnimeRepository bindAnimeRepository(GraphQLAnimeRepositoryImpl animeRepository);
}
