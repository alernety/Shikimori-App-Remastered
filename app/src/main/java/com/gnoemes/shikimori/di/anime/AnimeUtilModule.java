package com.gnoemes.shikimori.di.anime;

import com.gnoemes.shikimori.data.repository.anime.converter.AnimeDetailsResponseConverter;
import com.gnoemes.shikimori.data.repository.anime.converter.AnimeDetailsResponseConverterImpl;
import com.gnoemes.shikimori.ui.details.converter.AnimeDetailsViewModelConverter;
import com.gnoemes.shikimori.ui.details.converter.AnimeDetailsViewModelConverterImpl;

import dagger.Binds;
import dagger.Module;
import dagger.hilt.InstallIn;
import dagger.hilt.components.SingletonComponent;
import javax.inject.Singleton;

@Module
@InstallIn(SingletonComponent.class)
public interface AnimeUtilModule {

    @Binds
    @Singleton
    AnimeDetailsViewModelConverter bindAnimeDetailsViewModelConverter(AnimeDetailsViewModelConverterImpl converter);

    @Binds
    @Singleton
    AnimeDetailsResponseConverter bindAnimeDetailsResponseConverter(AnimeDetailsResponseConverterImpl responseConverter);

}
