package com.gnoemes.shikimori.di.search;

import com.gnoemes.shikimori.domain.search.SearchQueryBuilder;
import com.gnoemes.shikimori.domain.search.SearchQueryBuilderImpl;
import com.gnoemes.shikimori.ui.search.SearchViewModelConverter;
import com.gnoemes.shikimori.ui.search.SearchViewModelConverterImpl;

import dagger.Binds;
import dagger.Module;
import dagger.hilt.InstallIn;
import dagger.hilt.components.SingletonComponent;

@Module
@InstallIn(SingletonComponent.class)
public interface SearchUtilModule {

    @Binds
    SearchQueryBuilder bbindSearchQueryBuilder(SearchQueryBuilderImpl builder);

    @Binds
    SearchViewModelConverter bindSearchViewModelConverter(SearchViewModelConverterImpl converter);

}
