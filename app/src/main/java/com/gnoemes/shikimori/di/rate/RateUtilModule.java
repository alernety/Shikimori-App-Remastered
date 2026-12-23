package com.gnoemes.shikimori.di.rate;

import com.gnoemes.shikimori.presentation.presenter.common.provider.RatingResourceProvider;
import com.gnoemes.shikimori.presentation.presenter.common.provider.RatingResourceProviderImpl;
import com.gnoemes.shikimori.presentation.presenter.rates.converter.RateViewModelConverter;
import com.gnoemes.shikimori.presentation.presenter.rates.converter.RateViewModelConverterImpl;
import com.gnoemes.shikimori.presentation.presenter.rates.provider.RateResourceProvider;
import com.gnoemes.shikimori.presentation.presenter.rates.provider.RateResourceProviderImpl;

import dagger.Binds;
import dagger.Module;
import dagger.hilt.InstallIn;
import dagger.hilt.components.SingletonComponent;
import javax.inject.Singleton;

@Module
@InstallIn(SingletonComponent.class)
public interface RateUtilModule {

    @Binds
    @Singleton
    RateResourceProvider bindRateResourceProvider(RateResourceProviderImpl provider);

    @Binds
    @Singleton
    RatingResourceProvider bindRatingResourceProvider(RatingResourceProviderImpl provider);

    @Binds
    @Singleton
    RateViewModelConverter bindRateViewModelConverter(RateViewModelConverterImpl converter);
}
