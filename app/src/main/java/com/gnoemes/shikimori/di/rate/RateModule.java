package com.gnoemes.shikimori.di.rate;

import com.gnoemes.shikimori.data.local.preference.RateSortSource;
import com.gnoemes.shikimori.data.local.preference.impl.RateSortSourceImpl;
import com.gnoemes.shikimori.presentation.presenter.rates.converter.RateCountConverter;
import com.gnoemes.shikimori.presentation.presenter.rates.converter.RateCountConverterImpl;

import dagger.Binds;
import dagger.Module;
import dagger.hilt.InstallIn;
import dagger.hilt.android.components.FragmentComponent;

@Module
@InstallIn(FragmentComponent.class)
public interface RateModule {

    @Binds
    RateCountConverter bindRateCountConverter(RateCountConverterImpl converter);

    @Binds
    RateSortSource bindRateSortSource(RateSortSourceImpl source);

}