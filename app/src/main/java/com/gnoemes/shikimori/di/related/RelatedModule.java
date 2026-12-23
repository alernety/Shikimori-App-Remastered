package com.gnoemes.shikimori.di.related;

import com.gnoemes.shikimori.data.repository.common.RelatedResponseConverter;
import com.gnoemes.shikimori.data.repository.common.impl.RelatedResponseConverterImpl;
import com.gnoemes.shikimori.data.repository.related.RelatedRepository;
import com.gnoemes.shikimori.data.repository.related.RelatedRepositoryImpl;
import com.gnoemes.shikimori.domain.related.RelatedInteractor;
import com.gnoemes.shikimori.domain.related.RelatedInteractorImpl;

import dagger.Binds;
import dagger.Module;
import dagger.hilt.InstallIn;
import dagger.hilt.components.SingletonComponent;
import javax.inject.Singleton;

@Module
@InstallIn(SingletonComponent.class)
public interface RelatedModule {

    @Binds
    @Singleton
    RelatedInteractor bindRelatedInteractor(RelatedInteractorImpl interactor);

    @Binds
    @Singleton
    RelatedRepository bindRelatedRepository(RelatedRepositoryImpl repository);

    @Binds
    @Singleton
    RelatedResponseConverter bindRelatedResponseConverter(RelatedResponseConverterImpl converter);

}
