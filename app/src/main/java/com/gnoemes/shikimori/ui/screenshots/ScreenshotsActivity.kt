package com.gnoemes.shikimori.ui.screenshots

import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.gnoemes.shikimori.R
import com.gnoemes.shikimori.entity.anime.domain.ScreenshotsNavigationData
import com.gnoemes.shikimori.utils.downloadManager
import com.gnoemes.shikimori.utils.toUri

class ScreenshotsActivity : ComponentActivity() {

    companion object {
        private const val SCREENSHOTS_DATA_KEY = "SCREENSHOTS_DATA_KEY"
        fun newIntent(context: Context?, data: ScreenshotsNavigationData): Intent {
            val intent = Intent(context, ScreenshotsActivity::class.java)
            intent.putExtra(SCREENSHOTS_DATA_KEY, data)
            return intent
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        setTheme(R.style.ShikimoriAppTheme_Screenshots)
        super.onCreate(savedInstanceState)

        val data = intent.getParcelableExtra(SCREENSHOTS_DATA_KEY, ScreenshotsNavigationData::class.java)
        if (data == null) {
            finish()
            return
        }

        setContent {
            ScreenshotsScreen(
                data = data,
                onShare = ::share,
                onDownload = ::download,
                onClose = ::onClose,
                onUiVisibilityChanged = { visible -> if (visible) showUi() else hideUi() },
            )
        }
    }

    @Suppress("DEPRECATION")
    private fun onClose() {
        finish()
        overridePendingTransition(0, 0)
    }

    private fun share(url: String?) {
        val intent = Intent.createChooser(Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, url) }, getString(R.string.common_share))
        startActivity(intent)
    }

    private fun download(url: String?) {
        val file = getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
        val name = url?.let { it.substring(it.lastIndexOf("/") + 1) }
        val path = Uri.withAppendedPath(Uri.fromFile(file), name)

        val manager = downloadManager()
        val request = DownloadManager.Request(url?.toUri())
                .setTitle(name)
                .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                .apply {
                    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
                        @Suppress("DEPRECATION")
                        allowScanningByMediaScanner()
                    }
                    setDestinationUri(path)
                }

        manager?.enqueue(request)
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            MediaScannerConnection.scanFile(this, arrayOf(path.path), null, null)
        }
    }

    private fun showUi() {
        WindowInsetsControllerCompat(window, window.decorView).show(WindowInsetsCompat.Type.systemBars())
    }

    private fun hideUi() {
        WindowInsetsControllerCompat(window, window.decorView).let { controller ->
            controller.hide(WindowInsetsCompat.Type.systemBars())
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
    }
}