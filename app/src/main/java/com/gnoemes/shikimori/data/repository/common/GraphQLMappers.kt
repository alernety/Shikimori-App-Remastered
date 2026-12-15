package com.gnoemes.shikimori.data.repository.common

import com.gnoemes.shikimori.data.graphql.type.AnimeKindEnum
import com.gnoemes.shikimori.data.graphql.type.AnimeStatusEnum
import com.gnoemes.shikimori.data.graphql.type.MangaKindEnum
import com.gnoemes.shikimori.data.graphql.type.MangaStatusEnum
import com.gnoemes.shikimori.entity.anime.domain.AnimeType
import com.gnoemes.shikimori.entity.common.domain.Status
import com.gnoemes.shikimori.entity.manga.domain.MangaType

internal fun AnimeKindEnum?.toAnimeType(): AnimeType = when (this) {
    AnimeKindEnum.tv -> AnimeType.TV
    AnimeKindEnum.movie -> AnimeType.MOVIE
    AnimeKindEnum.ova -> AnimeType.OVA
    AnimeKindEnum.ona -> AnimeType.ONA
    AnimeKindEnum.special -> AnimeType.SPECIAL
    AnimeKindEnum.music -> AnimeType.MUSIC
    else -> AnimeType.NONE
}

internal fun AnimeStatusEnum?.toDomainStatus(): Status = when (this) {
    AnimeStatusEnum.anons -> Status.ANONS
    AnimeStatusEnum.ongoing -> Status.ONGOING
    AnimeStatusEnum.released -> Status.RELEASED
    else -> Status.NONE
}

internal fun MangaKindEnum?.toDomainMangaType(): MangaType = when (this) {
    MangaKindEnum.manga -> MangaType.MANGA
    MangaKindEnum.manhwa -> MangaType.MANHWA
    MangaKindEnum.manhua -> MangaType.MANHUA
    MangaKindEnum.light_novel -> MangaType.LIGHT_NOVEL
    MangaKindEnum.novel -> MangaType.NOVEL
    MangaKindEnum.one_shot -> MangaType.ONE_SHOT
    MangaKindEnum.doujin -> MangaType.DOUJIN
    else -> MangaType.UNKNOWN
}

internal fun MangaStatusEnum?.toDomainStatus(): Status = when (this) {
    MangaStatusEnum.anons -> Status.ANONS
    MangaStatusEnum.ongoing -> Status.ONGOING
    MangaStatusEnum.released -> Status.RELEASED
    else -> Status.NONE
}