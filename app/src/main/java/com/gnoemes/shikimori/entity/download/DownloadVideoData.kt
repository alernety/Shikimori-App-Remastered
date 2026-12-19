package com.gnoemes.shikimori.entity.download

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

@Parcelize
data class DownloadVideoData(
        val animeId : Long,
        val animeName : String,
        val episodeIndex : Int,
        val link : String?,
        val requestHeaders : Map<String, String>,
        val author : String = "",
        val quality : String = "",
        val kind : String = "",
        val hosting : String = "",
        val audioLink : String? = null
) : Parcelable