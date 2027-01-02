package com.gnoemes.shikimori.entity.series.domain

import com.google.gson.annotations.SerializedName

enum class TranslationQuality(val quality: String) {
    @SerializedName("bd")
    BD("bd"),
    @SerializedName(value = "tv", alternate = ["web"])
    TV("tv"),
    @SerializedName("dvd")
    DVD("dvd");

    fun equalQuality(otherQuality: String?) = quality == otherQuality
}