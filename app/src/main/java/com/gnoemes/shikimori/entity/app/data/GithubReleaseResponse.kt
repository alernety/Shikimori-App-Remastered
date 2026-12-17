package com.gnoemes.shikimori.entity.app.data

import com.google.gson.annotations.SerializedName

data class GithubReleaseResponse(
        @field:SerializedName("tag_name") val tag: String?,
        @field:SerializedName("html_url") val url: String?,
        @field:SerializedName("body") val body: String?,
        @field:SerializedName("assets") val assets: List<GithubAssetResponse>?
) {

    val apkUrl: String?
        get() = assets?.firstOrNull { it.name?.endsWith(".apk", ignoreCase = true) == true }?.downloadUrl

    val localizedBody: String?
        get() = body?.split(APP_CUT_MARKER, limit = 2)?.first()?.trim()

    companion object {
        private val APP_CUT_MARKER = Regex("<!--\\s*app:cut\\s*-->", RegexOption.IGNORE_CASE)
    }
}

data class GithubAssetResponse(
        @field:SerializedName("name") val name: String?,
        @field:SerializedName("browser_download_url") val downloadUrl: String?,
        @field:SerializedName("size") val size: Long?
)