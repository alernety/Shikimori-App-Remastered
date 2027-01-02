package com.gnoemes.shikimori.ui.player.web

import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.MotionEvent
import android.view.WindowManager
import android.webkit.WebView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.geometry.Offset
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.gnoemes.shikimori.R
import com.gnoemes.shikimori.data.local.preference.PlayerSettingsSource
import com.gnoemes.shikimori.domain.series.SeriesSyncInteractor
import com.gnoemes.shikimori.entity.app.domain.AppExtras
import com.gnoemes.shikimori.entity.app.domain.SettingsExtras
import dagger.hilt.android.AndroidEntryPoint
import io.reactivex.disposables.CompositeDisposable
import javax.inject.Inject

@AndroidEntryPoint
class WebPlayerActivity : ComponentActivity(), WebPlayerHost {

    @Inject
    lateinit var settingsSource: PlayerSettingsSource

    @Inject
    lateinit var seriesSyncInteractor: SeriesSyncInteractor

    private val compositeDisposable = CompositeDisposable()

    private lateinit var overlay: WebPlayerOverlayState
    private var chromeClient: VideoWebChromeClient? = null

    private val backCallback = object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() {
            if (chromeClient?.onBackPressed() != true) finish()
        }
    }

    private val animeId: Long by lazy { intent.getLongExtra(AppExtras.ARGUMENT_ANIME_ID, -1L) }
    private val episodeId: Long by lazy { intent.getLongExtra(AppExtras.ARGUMENT_EPISODE_ID, -1L) }

    override fun onCreate(savedInstanceState: Bundle?) {
        setTheme(R.style.ShikimoriAppTheme_Player)
        super.onCreate(savedInstanceState)
        onBackPressedDispatcher.addCallback(this, backCallback)
        hideSystemUi()

        showMessage(getString(R.string.player_no_ads))

        if (isEpisodeVideo) {
            if (settingsSource.isOpenLandscape) requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        } else {
            requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        }

        overlay = WebPlayerOverlayState(Offset(settingsSource.rotationButtonX, settingsSource.rotationButtonY))

        val video = WebPlayerUrlResolver.resolve(
            rawUrl = intent.getStringExtra(AppExtras.ARGUMENT_URL),
            token = getSharedPreferences("user_preferences", Context.MODE_PRIVATE)
                .getString(SettingsExtras.ANIME_365_TOKEN, null),
        )
        if (video is WebPlayerVideo.Invalid) {
            showMessage(getString(R.string.player_error))
            if (video.finish) finish()
        }

        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                WebPlayerScreen(video = video, overlay = overlay, host = this)
            }
        }
    }

    override fun dispatchTouchEvent(ev: MotionEvent?): Boolean {
        if (ev?.action == MotionEvent.ACTION_UP) {
            overlay.showRotationButton()
        }
        return super.dispatchTouchEvent(ev)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideSystemUi() else showSystemUi()
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        if (isAutoRotationEnabled) {
            requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    override fun onDestroy() {
        compositeDisposable.clear()
        markEpisodeAsWatched()
        super.onDestroy()
    }

    override fun toggleOrientation() {
        when (resources.configuration.orientation) {
            Configuration.ORIENTATION_PORTRAIT -> requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
            Configuration.ORIENTATION_LANDSCAPE -> requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        }
    }

    override fun onRotationPositionChanged(x: Float, y: Float) {
        settingsSource.rotationButtonX = x
        settingsSource.rotationButtonY = y
    }

    override fun onFullscreenModeChanged(fullscreen: Boolean) {
        if (fullscreen) {
            hideSystemUi()
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            showSystemUi()
            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    override fun onOpenExternalLink(url: String) {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        startActivity(intent)
    }

    override fun onWebViewCreated(webView: WebView, chromeClient: VideoWebChromeClient) {
        this.chromeClient = chromeClient
    }

    private val isEpisodeVideo: Boolean
        get() = animeId != -1L && episodeId != -1L

    private fun markEpisodeAsWatched() {
        if (!isEpisodeVideo) return
        compositeDisposable.add(
            seriesSyncInteractor.setEpisodeWatched(animeId, episodeId.toInt(), onlyLocal = false)
                .subscribe({}, { it.printStackTrace() }),
        )
    }

    private fun showMessage(text: String) {
        Toast.makeText(this, text, Toast.LENGTH_LONG).show()
    }

    private fun showSystemUi() {
        WindowInsetsControllerCompat(window, window.decorView).show(WindowInsetsCompat.Type.systemBars())
    }

    private fun hideSystemUi() {
        WindowInsetsControllerCompat(window, window.decorView).let { controller ->
            controller.hide(WindowInsetsCompat.Type.systemBars())
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
    }

    private val isAutoRotationEnabled: Boolean
        get() = Settings.System.getInt(contentResolver, Settings.System.ACCELEROMETER_ROTATION, 0) == 1
}