package com.gnoemes.shikimori.ui.update

import android.content.Context
import com.gnoemes.shikimori.BuildConfig
import com.gnoemes.shikimori.data.local.services.impl.AppUpdateService
import com.gnoemes.shikimori.data.network.GithubApi
import com.gnoemes.shikimori.entity.app.data.GithubReleaseResponse
import com.gnoemes.shikimori.entity.app.domain.SettingsExtras
import com.gnoemes.shikimori.utils.compareVersions
import com.gnoemes.shikimori.utils.getDefaultSharedPreferences
import com.gnoemes.shikimori.utils.putBoolean
import com.gnoemes.shikimori.utils.putString
import com.gnoemes.shikimori.utils.remove
import io.reactivex.Single
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

@Singleton
class UpdateCheckRepositoryImpl @Inject constructor(
    private val githubApi: GithubApi,
    private val context: Context,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : UpdateCheckRepository {

    override suspend fun checkForUpdate() {
        if (!context.getDefaultSharedPreferences().getBoolean(SettingsExtras.CHECK_UPDATES_ON_START, true)) return

        val release = withContext(ioDispatcher) {
            runCatching { githubApi.getLatestRelease().await() }
                    .fold({ it }, { reportFailure(it); null })
        } ?: return

        record(release)
    }

    fun record(release: GithubReleaseResponse) {
        val hasUpdate = compareVersions(release.tag, BuildConfig.VERSION_NAME) > 0
        val prefs = context.getDefaultSharedPreferences()

        prefs.putBoolean(SettingsExtras.NEW_VERSION_AVAILABLE, hasUpdate)

        if (!hasUpdate) {
            prefs.remove(SettingsExtras.NEW_VERSION_TAG)
            prefs.remove(SettingsExtras.NEW_VERSION_CHANGELOG)
            prefs.remove(SettingsExtras.NEW_VERSION_APK_URL)
            return
        }

        val version = release.tag.orEmpty().trimStart('v', 'V')

        prefs.putString(SettingsExtras.NEW_VERSION_TAG, version)
        prefs.putString(SettingsExtras.NEW_VERSION_CHANGELOG, release.localizedBody)
        prefs.putString(SettingsExtras.NEW_VERSION_APK_URL, release.apkUrl)

        AppUpdateService.notifyAvailable(context, version, release.apkUrl)
    }

    private fun reportFailure(error: Throwable) {
        UpdateFailureLogger.instance?.invoke(error) ?: throw error
    }
}

fun interface UpdateFailureLogger : (Throwable) -> Unit {
    companion object {
        @Volatile
        var instance: UpdateFailureLogger? = null
    }
}

private suspend fun <T> Single<T>.await(): T = suspendCancellableCoroutine { continuation ->
    subscribe({ continuation.resume(it) }, { continuation.resumeWithException(it) })
}