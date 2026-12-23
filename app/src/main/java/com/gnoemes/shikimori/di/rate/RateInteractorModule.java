package com.gnoemes.shikimori.di.rate;

import com.gnoemes.shikimori.domain.rates.PinnedRateInteractor;
import com.gnoemes.shikimori.domain.rates.PinnedRateInteractorImpl;
import com.gnoemes.shikimori.domain.rates.RateChangesInteractor;
import com.gnoemes.shikimori.domain.rates.RateChangesInteractorImpl;

import dagger.Binds;
import dagger.Module;
import dagger.hilt.InstallIn;
import dagger.hilt.components.SingletonComponent;
import javax.inject.Singleton;

@Module
@InstallIn(SingletonComponent.class)
public interface RateInteractorModule {

    @Binds
    @Singleton
    RateChangesInteractor bindRateChangesInteractor(RateChangesInteractorImpl interactor);

    @Binds
    @Singleton
    PinnedRateInteractor bindPinnedRateInteractor(PinnedRateInteractorImpl interactor);
}
