package com.gnoemes.shikimori.di.studio;

import com.gnoemes.shikimori.data.repository.studio.StudioResponseConverter;
import com.gnoemes.shikimori.data.repository.studio.StudioResponseConverterImpl;

import dagger.Binds;
import dagger.Module;
import dagger.hilt.InstallIn;
import dagger.hilt.components.SingletonComponent;
import javax.inject.Singleton;

@Module
@InstallIn(SingletonComponent.class)
public interface StudioUtilModule {

    @Binds
    @Singleton
    StudioResponseConverter bindStudioResponseConverter(StudioResponseConverterImpl converter);
}
