package com.gnoemes.shikimori.di.person;

import com.gnoemes.shikimori.data.repository.roles.PersonRepository;
import com.gnoemes.shikimori.data.repository.roles.RestPersonRepositoryImpl;

import com.gnoemes.shikimori.domain.roles.PersonInteractor;
import com.gnoemes.shikimori.domain.roles.PersonInteractorImpl;
import com.gnoemes.shikimori.presentation.presenter.person.converter.PersonDetailsViewModelConverter;
import com.gnoemes.shikimori.presentation.presenter.person.converter.PersonDetailsViewModelConverterImpl;

import dagger.Binds;
import dagger.Module;
import dagger.hilt.InstallIn;
import dagger.hilt.android.components.FragmentComponent;

@Module
@InstallIn(FragmentComponent.class)
public interface PersonModule {

    @Binds
    PersonInteractor bindPersonInteractor(PersonInteractorImpl interactor);

    @Binds
    PersonRepository bindPersonRepository(RestPersonRepositoryImpl repository);
    @Binds
    PersonDetailsViewModelConverter bindPersonDetailsViewModelConverter(PersonDetailsViewModelConverterImpl converter);

}