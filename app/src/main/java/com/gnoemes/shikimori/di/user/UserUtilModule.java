package com.gnoemes.shikimori.di.user;

import com.gnoemes.shikimori.presentation.presenter.user.converter.UserDetailsViewModelConverter;
import com.gnoemes.shikimori.presentation.presenter.user.converter.UserDetailsViewModelConverterImpl;

import dagger.Binds;
import dagger.Module;
import dagger.hilt.InstallIn;
import dagger.hilt.components.SingletonComponent;
import javax.inject.Singleton;

@Module
@InstallIn(SingletonComponent.class)
public interface UserUtilModule {
    @Binds
    @Singleton
    UserDetailsViewModelConverter bindUserDetailsViewModelConverter(UserDetailsViewModelConverterImpl converter);
}
