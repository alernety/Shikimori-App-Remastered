package com.gnoemes.shikimori.di.series

import com.gnoemes.shikimori.data.repository.series.shikimori.converter.*
import com.gnoemes.shikimori.data.repository.series.shikimori.parser.*
import com.gnoemes.shikimori.presentation.presenter.series.episodes.converter.EpisodeViewModelConverter
import com.gnoemes.shikimori.presentation.presenter.series.episodes.converter.EpisodeViewModelConverterImpl
import com.gnoemes.shikimori.presentation.presenter.series.translations.converter.TranslationsViewModelConverter
import com.gnoemes.shikimori.presentation.presenter.series.translations.converter.TranslationsViewModelConverterImpl
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
interface SeriesUtilModule {

    @Binds
    @Singleton
    fun bindSeriesResponseConverter(converter: EpisodeResponseConverterImpl): EpisodeResponseConverter

    @Binds
    @Singleton
    fun bindTranslationResponseConverter(converter: TranslationResponseConverterImpl): TranslationResponseConverter

    @Binds
    @Singleton
    fun bindEpisodeViewModelConverter(conterter: EpisodeViewModelConverterImpl): EpisodeViewModelConverter

    @Binds
    @Singleton
    fun bindTranslationViewModelConverter(converter: TranslationsViewModelConverterImpl): TranslationsViewModelConverter

    @Binds
    @Singleton
    fun bindVideoResponseConverter(converter: VideoResponseConverterImpl): VideoResponseConverter

    @Binds
    @Singleton
    fun bindVkParser(parser: VkParserImpl): VkParser

    @Binds
    @Singleton
    fun bindSovetRomanticaParser(parser: SovetRomanticaParserImpl): SovetRomanticaParser

    @Binds
    @Singleton
    fun bindSibnetParser(parser: SibnetParserImpl): SibnetParser

    @Binds
    @Singleton
    fun bindOkParser(parser: OkParserImpl): OkParser

    @Binds
    @Singleton
    fun bindMailRuParser(parser: MailRuParserImpl): MailRuParser

    @Binds
    @Singleton
    fun bindNuumParser(parser: NuumParserImpl): NuumParser

    @Binds
    @Singleton
    fun bindMyviParser(parser: MyviParserImpl): MyviParser

    @Binds
    @Singleton
    fun bindAllVideoParser(parser: AllVideoParserImpl): AllVideoParser

    @Binds
    @Singleton
    fun bindAnimeJoyParser(parser: AnimeJoyParserImpl): AnimeJoyParser

    @Binds
    @Singleton
    fun bindDzenParser(parser: DzenParserImpl): DzenParser

    @Binds
    @Singleton
    fun bindCdaParser(parser: CdaParserImpl): CdaParser

    @Binds
    @Singleton
    fun bindKodikParser(parser: KodikParserImpl): KodikParser

    @Binds
    @Singleton
    fun bindAnime365Parser(parser: Anime365ParserImpl): Anime365Parser

    @Binds
    @Singleton
    fun bindMatreshkaParser(parser: MatreshkaParserImpl): MatreshkaParser

    @Binds
    @Singleton
    fun bindParsingConverter(converter: DocumentParsingConverterImpl): DocumentParsingConverter

}