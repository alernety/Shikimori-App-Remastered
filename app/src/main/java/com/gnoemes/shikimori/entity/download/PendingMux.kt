package com.gnoemes.shikimori.entity.download

import com.google.gson.annotations.SerializedName

data class PendingMux(
        @SerializedName("videoPath") val videoPath: String,
        @SerializedName("audioPath") val audioPath: String,
        @SerializedName("outputPath") val outputPath: String
)