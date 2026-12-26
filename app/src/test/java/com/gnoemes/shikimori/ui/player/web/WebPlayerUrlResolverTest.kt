package com.gnoemes.shikimori.ui.player.web

import com.gnoemes.shikimori.BuildConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WebPlayerUrlResolverTest {

    @Test
    fun blankUrlIsInvalidWithoutFinishingActivity() {
        val video = WebPlayerUrlResolver.resolve(null, null)
        assertEquals(WebPlayerVideo.Invalid(finish = false), video)
    }

    @Test
    fun anime365UrlGetsAccessTokenAppended() {
        val video = WebPlayerUrlResolver.resolve("https://smotret-anime.org/serial/1/777/2", "tok123")
        assertEquals(
            WebPlayerVideo.Direct(url = "https://smotret-anime.org/serial/1/777/2?access_token=tok123"),
            video
        )
    }

    @Test
    fun anime365UrlWithoutTokenFallsToIframe() {
        val video = WebPlayerUrlResolver.resolve("https://smotret-anime.org/serial/1/777/2", null)
        assertEquals(
            WebPlayerVideo.Iframe(
                "<html><body style='margin:0;padding:0;'>" +
                    "<iframe src='https://smotret-anime.org/serial/1/777/2' width='100%' height='100%'  " +
                    "frameborder='0' allowfullscreen></iframe></body></html>"
            ),
            video
        )
    }

    @Test
    fun youTubeWatchUrlBecomesPrivacyEnhancedEmbed() {
        val video = WebPlayerUrlResolver.resolve("https://www.youtube.com/watch?v=dQw4w9WgXcQ", null)
        assertEquals(
            WebPlayerVideo.Direct(
                url = "https://www.youtube-nocookie.com/embed/dQw4w9WgXcQ?autoplay=1&rel=0&modestbranding=1&playsinline=1&enablejsapi=1",
                headers = mapOf(
                    "Referer" to "https://${BuildConfig.APPLICATION_ID}",
                    "Referrer-Policy" to "strict-origin-when-cross-origin",
                ),
                userAgent = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36",
            ),
            video
        )
    }

    @Test
    fun youTubeUrlWithoutVideoIdIsInvalidAndFinishes() {
        val video = WebPlayerUrlResolver.resolve("https://www.youtube.com/feed/subscriptions", null)
        assertEquals(WebPlayerVideo.Invalid(finish = true), video)
    }

    @Test
    fun aparatUrlLoadsDirectly() {
        val video = WebPlayerUrlResolver.resolve("https://aparat.com/v/abc", null)
        assertEquals(WebPlayerVideo.Direct(url = "https://aparat.com/v/abc"), video)
    }

    @Test
    fun protocolRelativeUrlGetsHttpsHostAndIframe() {
        val video = WebPlayerUrlResolver.resolve("//cdn.example/v.mp4", null)
        assertEquals(
            WebPlayerVideo.Iframe(
                "<html><body style='margin:0;padding:0;'>" +
                    "<iframe src='https://cdn.example/v.mp4' width='100%' height='100%'  " +
                    "frameborder='0' allowfullscreen></iframe></body></html>"
            ),
            video
        )
    }

    @Test
    fun httpUrlUpgradesToHttps() {
        val video = WebPlayerUrlResolver.resolve("http://cdn.example/v.mp4", null)
        assertEquals(
            WebPlayerVideo.Iframe(
                "<html><body style='margin:0;padding:0;'>" +
                    "<iframe src='https://cdn.example/v.mp4' width='100%' height='100%'  " +
                    "frameborder='0' allowfullscreen></iframe></body></html>"
            ),
            video
        )
    }

    @Test
    fun directUrlHasNoUserAgentOverride() {
        val video = WebPlayerUrlResolver.resolve("https://aparat.com/v/abc", null)
        assertNull((video as WebPlayerVideo.Direct).userAgent)
    }
}