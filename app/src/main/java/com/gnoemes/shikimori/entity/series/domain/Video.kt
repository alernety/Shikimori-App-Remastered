package com.gnoemes.shikimori.entity.series.domain

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

@Parcelize
data class Video(
    val animeId: Long,
    val episodeId: Long,
    val player: String,
    val hosting: VideoHosting,
    val tracks: List<Track>,
    val subAss: String?,
    val subVtt: String?,
    val author: String = "",
    val translationType: TranslationType? = null
) : Parcelable