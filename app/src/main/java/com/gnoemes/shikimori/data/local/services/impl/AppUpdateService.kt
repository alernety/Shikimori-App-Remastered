package com.gnoemes.shikimori.data.local.services.impl

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.gnoemes.shikimori.R
import com.gnoemes.shikimori.entity.app.domain.Constants
import com.gnoemes.shikimori.presentation.view.main.MainActivity
import com.gnoemes.shikimori.presentation.view.update.InstallActivity
import com.gnoemes.shikimori.utils.ApkVerifier
import com.gnoemes.shikimori.utils.notificationManager
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

class AppUpdateService : Service() {

    companion object {
        private const val TAG = "AppUpdate"

        private const val CHANNEL_ID = "SHIKIMORI_UPDATES_CHANNEL"

        private const val AVAILABLE_ID = 4220
        private const val PROGRESS_ID = 4221
        private const val RESULT_ID = 4222

        private const val EXTRA_URL = "update_url"
        private const val EXTRA_VERSION = "update_version"

        private const val UPDATES_DIR = "updates"

        fun notifyAvailable(context: Context, version: String, apkUrl: String?) {
            createChannel(context)

            val builder = NotificationCompat.Builder(context, CHANNEL_ID)
                    .setContentTitle(context.getString(R.string.update_available_title, version))
                    .setContentText(context.getString(R.string.update_available_text))
                    .setSmallIcon(R.mipmap.ic_launcher_round)
                    .setAutoCancel(true)
                    .setContentIntent(changelogIntent(context))
                    .addAction(R.drawable.ic_download,
                            context.getString(R.string.update_action_changes), changelogIntent(context))

            if (!apkUrl.isNullOrBlank()) {
                builder.addAction(R.drawable.ic_download,
                        context.getString(R.string.update_action_download),
                        downloadIntent(context, version, apkUrl))
            } else {
                Log.w(TAG, "release $version has no apk asset")
            }

            context.notificationManager().notify(AVAILABLE_ID, builder.build())
        }

        fun download(context: Context, version: String, apkUrl: String) {
            val intent = Intent(context, AppUpdateService::class.java)
                    .putExtra(EXTRA_VERSION, version)
                    .putExtra(EXTRA_URL, apkUrl)

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) context.startForegroundService(intent)
            else context.startService(intent)
        }

        private fun downloadIntent(context: Context, version: String, apkUrl: String): PendingIntent {
            val intent = Intent(context, AppUpdateService::class.java)
                    .putExtra(EXTRA_VERSION, version)
                    .putExtra(EXTRA_URL, apkUrl)

            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                PendingIntent.getForegroundService(context, 1, intent, pendingIntentFlags())
            else PendingIntent.getService(context, 1, intent, pendingIntentFlags())
        }

        private fun changelogIntent(context: Context): PendingIntent {
            val intent = Intent(context, MainActivity::class.java)
                    .putExtra(MainActivity.EXTRA_SHOW_CHANGELOG, true)
                    .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)

            return PendingIntent.getActivity(context, 2, intent, pendingIntentFlags())
        }

        private fun pendingIntentFlags(): Int =
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M)
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                else PendingIntent.FLAG_UPDATE_CURRENT

        private fun createChannel(context: Context) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return

            val channel = NotificationChannel(CHANNEL_ID,
                    context.getString(R.string.update_notification_channel),
                    NotificationManager.IMPORTANCE_LOW)
            context.notificationManager().createNotificationChannel(channel)
        }
    }

    private val executor = Executors.newSingleThreadExecutor()

    @Volatile
    private var running = false

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
                .connectTimeout(Constants.DEFAULT_TIMEOUT.toLong(), TimeUnit.SECONDS)
                .readTimeout(Constants.DEFAULT_TIMEOUT.toLong(), TimeUnit.SECONDS)
                .build()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createChannel(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val url = intent?.getStringExtra(EXTRA_URL)
        val version = intent?.getStringExtra(EXTRA_VERSION).orEmpty()

        ServiceCompat.startForeground(this, PROGRESS_ID,
                progressNotification(version, 0), ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)

        if (url.isNullOrBlank()) {
            Log.e(TAG, "no url to download")
            stopForeground(true)
            stopSelf()
            return START_NOT_STICKY
        }

        if (running) {
            Log.d(TAG, "already downloading, ignoring the repeated request")
            return START_NOT_STICKY
        }

        notificationManager().cancel(AVAILABLE_ID)

        running = true
        executor.execute { run(version, url) }

        return START_NOT_STICKY
    }

    override fun onDestroy() {
        executor.shutdownNow()
        super.onDestroy()
    }

    private fun run(version: String, url: String) {
        var target: File? = null

        try {
            val directory = updatesDirectory()
            directory.listFiles()?.forEach { it.delete() }

            val apk = File(directory, "ShikimoriApp-$version.apk")
            target = apk

            Log.d(TAG, "downloading $url -> ${apk.absolutePath}")
            val downloaded = download(url, apk, progress(version))

            when {
                !downloaded -> notifyResult(getString(R.string.update_download_failed), version, null)
                !ApkVerifier.matchesInstalledApp(this, apk) -> {
                    apk.delete()
                    notifyResult(getString(R.string.update_signature_mismatch), version, null)
                }
                ApkVerifier.isDowngrade(this, apk) -> {
                    apk.delete()
                    notifyResult(getString(R.string.update_older_build), version, null)
                }
                else -> {
                    Log.d(TAG, "ready to install: ${apk.absolutePath}")
                    notifyResult(getString(R.string.update_downloaded_title), version, apk)
                }
            }
        } catch (e: Throwable) {
            Log.e(TAG, "update download threw", e)
            target?.delete()
            notifyResult(getString(R.string.update_download_failed), version, null)
        } finally {
            running = false
            stopForeground(true)
            stopSelf()
        }
    }

    private fun download(url: String, target: File, onProgress: (Int) -> Boolean): Boolean {
        var complete = false

        try {
            client.newCall(Request.Builder().url(url).build()).execute().use { response ->
                if (!response.isSuccessful) {
                    Log.e(TAG, "download failed with http ${response.code}")
                    return false
                }

                val body = response.body
                if (body == null) {
                    Log.e(TAG, "download has no body")
                    return false
                }

                val total = body.contentLength()
                var received = 0L

                target.outputStream().use { out ->
                    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                    body.byteStream().use { input ->
                        while (true) {
                            val count = input.read(buffer)
                            if (count == -1) break
                            out.write(buffer, 0, count)
                            received += count
                            if (total > 0) onProgress((received * 100 / total).toInt())
                        }
                    }
                }
            }

            complete = true
            return true
        } catch (e: Exception) {
            Log.e(TAG, "download threw for $url", e)
            return false
        } finally {
            if (!complete) target.delete()
        }
    }

    private fun updatesDirectory(): File {
        val external = getExternalFilesDir(null)
        if (external == null) Log.w(TAG, "no external files dir, falling back to internal storage")

        return File(external ?: filesDir, UPDATES_DIR).apply { mkdirs() }
    }

    private fun progress(version: String): (Int) -> Boolean {
        var last = -1

        return { percent ->
            if (percent < 0 || percent == last) true
            else {
                last = percent
                notificationManager().notify(PROGRESS_ID, progressNotification(version, percent))
                true
            }
        }
    }

    private fun progressNotification(version: String, percent: Int) =
            NotificationCompat.Builder(this, CHANNEL_ID)
                    .setContentTitle(getString(R.string.update_available_title, version))
                    .setContentText(getString(R.string.update_downloading))
                    .setSmallIcon(R.mipmap.ic_launcher_round)
                    .setProgress(100, percent, false)
                    .setOngoing(true)
                    .setOnlyAlertOnce(true)
                    .build()

    private fun notifyResult(title: String, version: String, apk: File?) {
        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle(title)
                .setSmallIcon(R.mipmap.ic_launcher_round)
                .setAutoCancel(true)

        if (apk != null) {
            val install = InstallActivity.intent(this, apk)
            val pending = PendingIntent.getActivity(this, 3, install, pendingIntentFlags())

            builder.setContentText(getString(R.string.update_downloaded_text, version))
                    .setContentIntent(pending)
                    .addAction(R.drawable.ic_download, getString(R.string.update_action_install), pending)
        }

        notificationManager().notify(RESULT_ID, builder.build())
    }
}