package com.gnoemes.shikimori.di.character;

import com.gnoemes.shikimori.data.repository.roles.CharacterRepository;
import com.gnoemes.shikimori.data.repository.roles.RestCharacterRepositoryImpl;

import com.gnoemes.shikimori.domain.roles.CharacterInteractor;
import com.gnoemes.shikimori.domain.roles.CharacterInteractorImpl;
import com.gnoemes.shikimori.presentation.presenter.character.converter.CharacterDetailsViewModelConverter;
import com.gnoemes.shikimori.presentation.presenter.character.converter.CharacterDetailsViewModelConverterImpl;

import dagger.Binds;
import dagger.Module;
import dagger.hilt.InstallIn;
import dagger.hilt.android.components.FragmentComponent;

@Module
@InstallIn(FragmentComponent.class)
public interface CharacterModule {

    @Binds
    CharacterInteractor bindCharacterInteractor(CharacterInteractorImpl interactor);

    @Binds
    CharacterRepository bindCharacterRepository(RestCharacterRepositoryImpl repository);
    @Binds
    CharacterDetailsViewModelConverter bindCharacterDetailsViewModelConterter(CharacterDetailsViewModelConverterImpl converter);

}
