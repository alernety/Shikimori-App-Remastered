package com.gnoemes.shikimori.entity.series.domain

import androidx.media3.common.MimeTypes

enum class VideoFormat(val type: String) {
    MP4(MimeTypes.APPLICATION_MP4),
    DASH(MimeTypes.APPLICATION_MPD),
    HLS(MimeTypes.APPLICATION_M3U8),
    EMBEDDED_PLAYER("");

    fun isEqualType(otherType: String) = type == otherType
}