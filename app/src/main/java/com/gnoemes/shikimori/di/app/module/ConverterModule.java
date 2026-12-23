package com.gnoemes.shikimori.di.app.module;

import com.gnoemes.shikimori.data.repository.common.AnimeResponseConverter;
import com.gnoemes.shikimori.data.repository.common.CharacterResponseConverter;
import com.gnoemes.shikimori.data.repository.common.FranchiseResponseConverter;
import com.gnoemes.shikimori.data.repository.common.GenreResponseConverter;
import com.gnoemes.shikimori.data.repository.common.ImageResponseConverter;
import com.gnoemes.shikimori.data.repository.common.LinkResponseConverter;
import com.gnoemes.shikimori.data.repository.common.LinkedContentResponseConverter;
import com.gnoemes.shikimori.data.repository.common.MangaResponseConverter;
import com.gnoemes.shikimori.data.repository.common.PersonResponseConverter;
import com.gnoemes.shikimori.data.repository.common.RolesResponseConverter;
import com.gnoemes.shikimori.data.repository.common.impl.AnimeResponseConverterImpl;
import com.gnoemes.shikimori.data.repository.common.impl.CharacterResponseConverterImpl;
import com.gnoemes.shikimori.data.repository.common.impl.FranchiseResponseConverterImpl;
import com.gnoemes.shikimori.data.repository.common.impl.GenreResponseConverterImpl;
import com.gnoemes.shikimori.data.repository.common.impl.ImageResponseConverterImpl;
import com.gnoemes.shikimori.data.repository.common.impl.LinkResponseConverterImpl;
import com.gnoemes.shikimori.data.repository.common.impl.LinkedContentResponseConverterImpl;
import com.gnoemes.shikimori.data.repository.common.impl.MangaResponseConverterImpl;
import com.gnoemes.shikimori.data.repository.common.impl.PersonResponseConverterImpl;
import com.gnoemes.shikimori.data.repository.common.impl.RolesResponseConverterImpl;
import com.gnoemes.shikimori.data.repository.user.converter.UserBriefResponseConverter;
import com.gnoemes.shikimori.data.repository.user.converter.UserBriefResponseConverterImpl;
import com.gnoemes.shikimori.presentation.presenter.common.converter.BBCodesTextProcessor;
import com.gnoemes.shikimori.presentation.presenter.common.converter.KefirBBCodesTextProcessorImpl;

import dagger.Binds;
import dagger.Module;
import dagger.hilt.InstallIn;
import dagger.hilt.components.SingletonComponent;
import javax.inject.Singleton;

@Module
@InstallIn(SingletonComponent.class)
public interface ConverterModule {

    @Binds
    @Singleton
    LinkResponseConverter bindLinkResponseConverter(LinkResponseConverterImpl converter);

    @Binds
    @Singleton
    AnimeResponseConverter bindAnimeResponseConverter(AnimeResponseConverterImpl converter);

    @Binds
    @Singleton
    CharacterResponseConverter bindCharacterResponseConverter(CharacterResponseConverterImpl converter);

    @Binds
    @Singleton
    RolesResponseConverter bindRolesResponseConverter(RolesResponseConverterImpl converter);

    @Binds
    @Singleton
    FranchiseResponseConverter bindFranchiseResponseConverter(FranchiseResponseConverterImpl converter);

    @Binds
    @Singleton
    GenreResponseConverter bindGenreResponseConverter(GenreResponseConverterImpl converter);

    @Binds
    @Singleton
    ImageResponseConverter bindImageResponseConverter(ImageResponseConverterImpl converter);

    @Binds
    @Singleton
    MangaResponseConverter bindMangaResponseConverter(MangaResponseConverterImpl converter);

    @Binds
    @Singleton
    UserBriefResponseConverter bindUserBriefResponseConverter(UserBriefResponseConverterImpl converter);

    @Binds
    @Singleton
    LinkedContentResponseConverter bindLinkedContentResponseConverter(LinkedContentResponseConverterImpl converter);

    @Binds
    @Singleton
    PersonResponseConverter bindPersonResponseConverter(PersonResponseConverterImpl converter);

    @Binds
    @Singleton
    BBCodesTextProcessor bindBbCodesTextProcessor(KefirBBCodesTextProcessorImpl processor);

}
