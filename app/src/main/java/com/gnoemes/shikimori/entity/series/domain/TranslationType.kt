package com.gnoemes.shikimori.entity.series.domain

import com.google.gson.annotations.SerializedName

enum class TranslationType(val type: String, val localizedType: String) {
    @SerializedName(value = "fandub", alternate = ["dub"])
    VOICE_RU("fandub", "озвучка"),
    @SerializedName(value = "subtitles", alternate = ["sub"])
    SUB_RU("subtitles", "субтитры"),
    @SerializedName("raw")
    RAW("raw", "оригинал"),
    @SerializedName("all")
    ALL("all", "не выбрано");

    fun isEqualType(otherType: String?) = type == otherType || localizedType == otherType
}