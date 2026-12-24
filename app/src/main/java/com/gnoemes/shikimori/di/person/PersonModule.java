package com.gnoemes.shikimori.di.person;

import com.gnoemes.shikimori.data.repository.roles.PersonRepository;
import com.gnoemes.shikimori.data.repository.roles.RestPersonRepositoryImpl;

import com.gnoemes.shikimori.domain.roles.PersonInteractor;
import com.gnoemes.shikimori.domain.roles.PersonInteractorImpl;

import dagger.Binds;
import dagger.Module;
import dagger.hilt.InstallIn;
import dagger.hilt.components.SingletonComponent;

@Module
@InstallIn(SingletonComponent.class)
public interface PersonModule {

    @Binds
    PersonInteractor bindPersonInteractor(PersonInteractorImpl interactor);

    @Binds
    PersonRepository bindPersonRepository(RestPersonRepositoryImpl repository);

}