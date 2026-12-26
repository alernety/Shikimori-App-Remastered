package com.gnoemes.shikimori.ui.player.web

import com.gnoemes.shikimori.BuildConfig
import com.gnoemes.shikimori.utils.Utils
import com.gnoemes.shikimori.utils.appendHostIfNeed
import com.gnoemes.shikimori.utils.toHttps

sealed interface WebPlayerVideo {
    data class Direct(
        val url: String,
        val headers: Map<String, String> = emptyMap(),
        val userAgent: String? = null,
    ) : WebPlayerVideo

    data class Iframe(val html: String) : WebPlayerVideo

    data class Invalid(val finish: Boolean) : WebPlayerVideo
}

object WebPlayerUrlResolver {

    //anime365 serves on four domains at once and keeps moving between them - .com -> .net
    //(2024) -> .org (2024). Links reaching the app today are .org, so matching only .com meant
    //a subscriber's access token was never appended to any of them. Keep this in step with the
    //smotret-anime entries in Utils.hostingFromString; the two older spellings there
    //(smotretanime.ru, smotretanime) are dead and deliberately not matched.
    private val ANIME_365_REGEX = "smotret-anime\\.(com|net|org|online)".toRegex()
    private val YOUTUBE_REGEX = "(youtube\\.com|youtu\\.be)".toRegex()
    private val VIDEO_ID_REGEX = "(?:https?://)?(?:www\\.)?(?:youtube\\.com/(?:embed/|watch\\?v=|v/|shorts/|live/)|youtu\\.be/)([A-Za-z0-9_-]{11})".toRegex()
    private const val MODERN_USER_AGENT = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36"

    fun resolve(rawUrl: String?, token: String?): WebPlayerVideo {
        val url = rawUrl?.appendHostIfNeed()?.toHttps()
        if (url.isNullOrBlank()) return WebPlayerVideo.Invalid(finish = false)

        if (url.contains(ANIME_365_REGEX) && !token.isNullOrBlank()) {
            return WebPlayerVideo.Direct(url = "$url?access_token=$token")
        }

        if (url.contains(YOUTUBE_REGEX)) {
            val id = VIDEO_ID_REGEX.find(url)?.groupValues?.get(1)
                ?: return WebPlayerVideo.Invalid(finish = true)
            return WebPlayerVideo.Direct(
                url = "https://www.youtube-nocookie.com/embed/$id?autoplay=1&rel=0&modestbranding=1&playsinline=1&enablejsapi=1",
                headers = mapOf(
                    "Referer" to "https://${BuildConfig.APPLICATION_ID}",
                    "Referrer-Policy" to "strict-origin-when-cross-origin",
                ),
                userAgent = MODERN_USER_AGENT,
            )
        }

        return if (Utils.checkNeedIFrame(url)) WebPlayerVideo.Iframe(iframeHtml(url))
        else WebPlayerVideo.Direct(url = url)
    }

    private fun iframeHtml(url: String): String {
        val safeUrl = url.replace("'", "\\'")
        return "<html><body style='margin:0;padding:0;'><iframe src='$safeUrl' width='100%' height='100%'  frameborder='0' allowfullscreen></iframe></body></html>"
    }
}