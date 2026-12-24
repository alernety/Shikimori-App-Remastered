package com.gnoemes.shikimori.ui.update

import android.content.Context
import android.content.SharedPreferences
import com.gnoemes.shikimori.data.local.services.impl.AppUpdateService
import com.gnoemes.shikimori.data.network.GithubApi
import com.gnoemes.shikimori.entity.app.data.GithubAssetResponse
import com.gnoemes.shikimori.entity.app.data.GithubReleaseResponse
import com.gnoemes.shikimori.entity.app.domain.SettingsExtras
import com.gnoemes.shikimori.utils.getDefaultSharedPreferences
import com.gnoemes.shikimori.utils.putBoolean
import com.gnoemes.shikimori.utils.putString
import com.gnoemes.shikimori.utils.remove
import io.mockk.every
import io.mockk.justRun
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.mockkStatic
import io.mockk.unmockkAll
import io.mockk.verify
import io.mockk.verifyOrder
import io.reactivex.Single
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class UpdateCheckRepositoryImplTest {

    private val githubApi = mockk<GithubApi>()
    private val context = mockk<Context>(relaxed = true)
    private val prefs = mockk<SharedPreferences>(relaxed = true)
    private lateinit var repository: UpdateCheckRepositoryImpl

    @BeforeEach
    fun setUp() {
        mockkStatic("com.gnoemes.shikimori.utils.PreferenceKt")
        mockkObject(AppUpdateService.Companion)
        every { context.getDefaultSharedPreferences() } returns prefs
        justRun { prefs.putBoolean(any(), any()) }
        justRun { prefs.putString(any(), any()) }
        justRun { prefs.remove(any()) }
        justRun { AppUpdateService.notifyAvailable(any(), any(), any()) }
        repository = UpdateCheckRepositoryImpl(githubApi, context, Dispatchers.Unconfined)
    }

    @AfterEach
    fun tearDown() {
        unmockkAll()
    }

    @Test
    fun `a newer release is stored and the notification fires`() {
        repository.record(release("v99.0.0", "**New** stuff\n\n<!-- app:cut -->\nmore", "https://host/app.apk"))

        verifyOrder {
            prefs.putBoolean(SettingsExtras.NEW_VERSION_AVAILABLE, true)
            prefs.putString(SettingsExtras.NEW_VERSION_TAG, "99.0.0")
            prefs.putString(SettingsExtras.NEW_VERSION_CHANGELOG, "**New** stuff")
            prefs.putString(SettingsExtras.NEW_VERSION_APK_URL, "https://host/app.apk")
        }
    }

    @Test
    fun `stale version keys are cleared when there is no update`() {
        repository.record(release("0.0.0", null, null))

        verifyOrder {
            prefs.putBoolean(SettingsExtras.NEW_VERSION_AVAILABLE, false)
            prefs.remove(SettingsExtras.NEW_VERSION_TAG)
            prefs.remove(SettingsExtras.NEW_VERSION_CHANGELOG)
            prefs.remove(SettingsExtras.NEW_VERSION_APK_URL)
        }
    }

    @Test
    fun `checkForUpdate skips the request when the preference is off`() {
        every { prefs.getBoolean(SettingsExtras.CHECK_UPDATES_ON_START, true) } returns false

        runBlocking { repository.checkForUpdate() }

        verify(exactly = 0) { githubApi.getLatestRelease() }
    }

    @Test
    fun `checkForUpdate stores the result of the latest release`() {
        every { prefs.getBoolean(SettingsExtras.CHECK_UPDATES_ON_START, true) } returns true
        every { githubApi.getLatestRelease() } returns Single.just(release("0.0.0", "body", null))

        runBlocking { repository.checkForUpdate() }

        verify { prefs.putBoolean(SettingsExtras.NEW_VERSION_AVAILABLE, false) }
    }

    private fun release(tag: String, body: String?, apkUrl: String?) = GithubReleaseResponse(
            tag = tag,
            url = "https://github.com/releases/$tag",
            body = body,
            assets = apkUrl?.let { listOf(GithubAssetResponse("ShikimoriApp.apk", it, null)) }
    )
}