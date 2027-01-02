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
import androidx.core.content.FileProvider
import androidx.core.content.IntentCompat
import com.gnoemes.shikimori.R
import com.gnoemes.shikimori.entity.download.DownloadVideoData
import com.gnoemes.shikimori.entity.download.PendingMux
import com.gnoemes.shikimori.utils.notificationManager
import java.io.File
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger

class VideoDownloadService : Service() {

    companion object {
        private const val TAG = "VideoDownload"

        private const val CHANNEL_ID = "SHIKIMORI_DOWNLOADS_CHANNEL"
        private const val FOREGROUND_ID = 4210

        private const val EXTRA_DATA = "download_data"
        private const val EXTRA_FOLDER = "download_folder"
        private const val EXTRA_CANCEL = "download_cancel"

        private const val STREAM_EXTENSION = ".ts"

        private const val VIDEO_SUFFIX = "(video)"
        private const val AUDIO_SUFFIX = "(audio)"

        private val ILLEGAL_NAME_CHARS = Regex("[\\\\/:*?\"<>|]|\\p{Cntrl}")
        private val REPEATED_SPACES = Regex("\\s+")

        private const val MAX_NAME_BYTES = 240

        fun enqueue(context: Context, data: DownloadVideoData, folder: String) {
            val intent = Intent(context, VideoDownloadService::class.java)
                    .putExtra(EXTRA_DATA, data)
                    .putExtra(EXTRA_FOLDER, folder)

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) context.startForegroundService(intent)
            else context.startService(intent)
        }
    }

    private var executor = Executors.newSingleThreadExecutor()
    private val pending = AtomicInteger(0)

    @Volatile
    private var cancelled = false

    @Volatile
    private var currentTitle: String? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val data = intent?.let { IntentCompat.getParcelableExtra(it, EXTRA_DATA, DownloadVideoData::class.java) }
        val folder = intent?.getStringExtra(EXTRA_FOLDER)
        val isCancel = intent?.getBooleanExtra(EXTRA_CANCEL, false) == true

        if (!isCancel && data != null && folder != null) {
            cancelled = false
            if (executor.isShutdown) executor = Executors.newSingleThreadExecutor()

            pending.incrementAndGet()
        }

        ServiceCompat.startForeground(this, FOREGROUND_ID,
                notification(currentTitle ?: data?.let(::title).orEmpty(), 0, ongoing = true),
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)

        if (isCancel) {
            Log.d(TAG, "cancelled by the user")
            cancelled = true
            executor.shutdownNow()
            notificationManager().notify(FOREGROUND_ID + 1, finishedNotification(
                    getString(R.string.download_notification_cancelled), ""))
            ServiceCompat.stopForeground(this, STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }

        if (data == null || folder == null) {
            if (pending.get() == 0) {
                ServiceCompat.stopForeground(this, STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
            return START_NOT_STICKY
        }

        executor.execute { runDownload(data, folder) }

        return START_NOT_STICKY
    }

    override fun onDestroy() {
        cancelled = true
        executor.shutdownNow()
        super.onDestroy()
    }

    private fun runDownload(data: DownloadVideoData, folder: String) {
        val title = title(data)
        val directory = directoryFor(folder, data)
        val downloader = VideoFileDownloader()
        val link = data.link

        currentTitle = title

        Log.d(TAG, "start: link=$link dir=${directory.absolutePath}")
        Log.d(TAG, "dir exists=${directory.exists()} canWrite=${directory.canWrite()} " +
                "parentExists=${directory.parentFile?.exists()} folderSetting=$folder")

        var result: Result? = null
        try {
            val audioLink = data.audioLink
            when {
                link == null -> Log.e(TAG, "no link in DownloadVideoData - nothing to download")
                audioLink == null -> result = download(downloader, data, link, title, directory)
                else -> result = downloadSplit(downloader, data, link, audioLink, title, directory)
            }
        } catch (e: Throwable) {
            Log.e(TAG, "download threw", e)
        } finally {
            Log.d(TAG, "finished success=${result != null} file=${result?.file?.absolutePath}")
            if (!cancelled) notifyFinished(title, result)
            currentTitle = null
            if (pending.decrementAndGet() == 0) {
                ServiceCompat.stopForeground(this, STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }
    }

    private class Result(val file: File)

    private fun downloadSplit(downloader: VideoFileDownloader, data: DownloadVideoData,
                              link: String, audioLink: String, title: String, directory: File): Result? {
        val videoPart = File(directory, "$title $VIDEO_SUFFIX.mp4")
        val audioPart = File(directory, "$title $AUDIO_SUFFIX.m4a")

        if (!downloader.download(link, data.requestHeaders, videoPart, progress(title, 0, 100))) {
            return discard(videoPart)
        }
        if (!downloader.download(audioLink, data.requestHeaders, audioPart, progress(title, 0, 100))) {
            return discard(videoPart, audioPart)
        }

        val job = PendingMux(videoPart.absolutePath, audioPart.absolutePath,
                File(directory, "$title.mp4").absolutePath)
        PendingMuxStore(this).add(job)

        return if (PendingMuxDrainer.mux(this, job)) Result(File(job.outputPath)) else null
    }

    private fun directoryFor(folder: String, data: DownloadVideoData): File {
        val preferred = animeDir(File(folder), data)
        val parent = preferred.parentFile
        parent?.mkdirs()
        val probe = parent?.let { File(it, ".write-probe") }
        val writable = probe != null && try {
            probe.createNewFile().also { probe.delete() }
        } catch (e: Exception) {
            false
        }
        if (writable) return preferred
        val base = getExternalFilesDir("downloads") ?: filesDir
        return animeDir(base, data)
    }

    private fun animeDir(base: File, data: DownloadVideoData) =
        File(base, "anime/" + truncateToBytes(safeName(data.animeName), MAX_NAME_BYTES))

    private fun download(downloader: VideoFileDownloader, data: DownloadVideoData,
                         link: String, title: String, directory: File): Result? {
        val isStream = link.contains(".m3u8", ignoreCase = true)
        val target = if (isStream) File(directory, title + STREAM_EXTENSION) else File(directory, "$title.mp4")

        if (!downloader.download(link, data.requestHeaders, target, progress(title, 0, 100))) {
            return discard(target)
        }

        return Result(target)
    }

    private fun discard(vararg files: File): Result? {
        files.forEach { file ->
            if (file.exists() && !file.delete()) Log.e(TAG, "could not delete ${file.absolutePath}")
        }
        return null
    }

    private fun progress(title: String, from: Int, to: Int) = object : VideoFileDownloader.Progress {
        private var last = -1

        override fun onProgress(percent: Int): Boolean {
            if (cancelled) return false
            if (percent < 0) return true

            val scaled = from + percent * (to - from) / 100
            if (scaled != last) {
                last = scaled
                notificationManager().notify(FOREGROUND_ID, notification(title, scaled, ongoing = true))
            }
            return true
        }
    }

    private fun title(data: DownloadVideoData): String {
        val episode = data.episodeIndex.toString().padStart(2, '0')
        val meta = listOf(data.quality, data.kind, data.hosting).filter { it.isNotBlank() }

        val prefix = if (data.author.isBlank()) "" else "[" + safeName(data.author) + "] "
        val suffix = " - " + episode + if (meta.isEmpty()) "" else " (" + meta.joinToString(", ") + ")"

        val room = MAX_NAME_BYTES - prefix.toByteArray().size - suffix.toByteArray().size
        val animeName = truncateToBytes(safeName(data.animeName), room)

        return truncateToBytes(prefix + animeName + suffix, MAX_NAME_BYTES)
    }

    private fun safeName(name: String): String = name
            .replace(ILLEGAL_NAME_CHARS, " ")
            .replace(REPEATED_SPACES, " ")
            .trim()
            .trimEnd('.')

    private fun truncateToBytes(value: String, maxBytes: Int): String {
        if (maxBytes <= 0) return ""

        var result = value
        while (result.toByteArray().size > maxBytes) result = result.dropLast(1)

        return result.trim()
    }

    private fun notification(title: String, percent: Int, ongoing: Boolean): android.app.Notification {
        val waiting = pending.get() - 1
        val text = if (waiting > 0) getString(R.string.download_notification_queued, waiting)
                else getString(R.string.download_notification_progress)

        return NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle(title)
                .setContentText(text)
                .setSmallIcon(R.drawable.ic_notification_download)
                .setProgress(100, percent, false)
                .setOngoing(ongoing)
                .setOnlyAlertOnce(true)
                .addAction(R.drawable.ic_download, getString(R.string.download_notification_cancel), cancelIntent())
                .build()
    }

    private fun cancelIntent(): PendingIntent {
        val intent = Intent(this, VideoDownloadService::class.java).putExtra(EXTRA_CANCEL, true)

        return PendingIntent.getService(this, 0, intent, pendingIntentFlags())
    }

    private fun pendingIntentFlags(): Int =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M)
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            else PendingIntent.FLAG_UPDATE_CURRENT

    private fun finishedNotification(title: String, text: String) =
            NotificationCompat.Builder(this, CHANNEL_ID)
                    .setContentTitle(title)
                    .setContentText(text)
                    .setSmallIcon(R.drawable.ic_notification_download)
                    .setAutoCancel(true)
                    .build()

    private fun notifyFinished(title: String, result: Result?) {
        val text = if (result == null) getString(R.string.download_notification_failed)
                else getString(R.string.download_notification_done)

        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle(title)
                .setContentText(text)
                .setSmallIcon(R.drawable.ic_notification_download)
                .setAutoCancel(true)

        if (result != null) openIntent(result.file)?.let(builder::setContentIntent)

        notificationManager().notify(FOREGROUND_ID + 1 + title.hashCode().and(0xFFF), builder.build())
    }

    private fun openIntent(file: File): PendingIntent? = try {
        val uri = FileProvider.getUriForFile(this, "$packageName.provider", file)
        val intent = Intent(Intent.ACTION_VIEW)
                .setDataAndType(uri, if (file.extension.equals("ts", true)) "video/mp2t" else "video/mp4")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)

        PendingIntent.getActivity(this, file.hashCode(), intent, pendingIntentFlags())
    } catch (e: Exception) {
        Log.e(TAG, "cannot build an open intent for ${file.absolutePath}", e)
        null
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return

        val channel = NotificationChannel(CHANNEL_ID, getString(R.string.download_notification_channel),
                NotificationManager.IMPORTANCE_LOW)
        notificationManager().createNotificationChannel(channel)
    }
}