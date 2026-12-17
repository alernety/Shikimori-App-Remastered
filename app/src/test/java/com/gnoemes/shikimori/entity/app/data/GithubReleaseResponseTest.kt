package com.gnoemes.shikimori.entity.app.data

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class GithubReleaseResponseTest {

    private fun response(body: String?, assets: List<GithubAssetResponse>? = null) =
            GithubReleaseResponse(tag = "v0.9.0", url = "https://github.com/alernety/Shikimori-App-Remastered/releases/tag/v0.9.0", body = body, assets = assets)

    @Test
    fun `localizedBody cuts at the app cut marker`() {
        assertEquals("Исправлено всё", response("Исправлено всё\n<!--app:cut-->\nFixed everything").localizedBody)
    }

    @Test
    fun `the marker ignores case and whitespace`() {
        assertEquals("ru", response("ru<!-- APP:CUT -->en").localizedBody)
        assertEquals("ru", response("ru  <!--App:Cut-->  en").localizedBody)
    }

    @Test
    fun `localizedBody fails open without the marker`() {
        assertEquals("whole notes", response("whole notes").localizedBody)
        assertEquals("trimmed", response("  trimmed  ").localizedBody)
    }

    @Test
    fun `a null body stays null`() {
        assertNull(response(null).localizedBody)
    }

    @Test
    fun `apkUrl picks the apk asset case-insensitively`() {
        val assets = listOf(
                GithubAssetResponse("notes.txt", "https://example.com/notes.txt", 10),
                GithubAssetResponse("ShikimoriApp-v0.9.0-release.APK", "https://example.com/app.apk", 100))

        assertEquals("https://example.com/app.apk", response(null, assets).apkUrl)
    }

    @Test
    fun `apkUrl is null without an apk asset`() {
        assertNull(response(null, null).apkUrl)
        assertNull(response(null, emptyList()).apkUrl)
        assertNull(response(null, listOf(GithubAssetResponse("notes.txt", "https://example.com/notes.txt", 10))).apkUrl)
    }
}