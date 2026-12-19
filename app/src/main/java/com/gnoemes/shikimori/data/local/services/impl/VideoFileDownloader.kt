package com.gnoemes.shikimori.data.local.services.impl

import android.util.Log
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.OutputStream
import java.net.URI
import java.util.concurrent.TimeUnit

class VideoFileDownloader {

    companion object {
        private const val TAG = "VideoDownload"
        private const val BUFFER_SIZE = 128 * 1024
        private const val TIMEOUT_SECONDS = 30L
        private const val VARIANT_MARKER = "#EXT-X-STREAM-INF"
    }

    interface Progress {
        fun onProgress(percent: Int): Boolean
    }

    private val client = OkHttpClient.Builder()
            .connectTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .readTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .build()

    fun download(url: String, headers: Map<String, String>, target: File, progress: Progress): Boolean {
        target.parentFile?.mkdirs()

        return try {
            if (isPlaylist(url)) downloadPlaylist(url, headers, target, progress)
            else downloadFile(url, headers, target, progress)
        } catch (e: Exception) {
            Log.e(TAG, "failed: $url -> ${target.absolutePath}", e)
            false
        }.also { finished -> if (!finished) target.delete() }
    }

    private fun isPlaylist(url: String) = url.contains(".m3u8", ignoreCase = true)

    private fun downloadFile(url: String, headers: Map<String, String>, target: File, progress: Progress): Boolean {
        target.outputStream().use { out ->
            return copy(url, headers, out, progress, 0L, -1L)
        }
    }

    private fun downloadPlaylist(url: String, headers: Map<String, String>, target: File, progress: Progress): Boolean {
        val playlist = readText(url, headers)
        if (playlist == null) {
            Log.e(TAG, "playlist could not be read: $url")
            return false
        }

        if (playlist.contains(VARIANT_MARKER)) {
            val variant = entries(playlist, url).firstOrNull() ?: return false
            return if (isPlaylist(variant)) downloadPlaylist(variant, headers, target, NoRecursionProgress(progress))
            else downloadFile(variant, headers, target, progress)
        }

        val segments = entries(playlist, url)
        if (segments.isEmpty()) {
            Log.e(TAG, "playlist has no segments: $url")
            return false
        }
        Log.d(TAG, "playlist has ${segments.size} segments: $url")

        target.outputStream().use { out ->
            segments.forEachIndexed { index, segment ->
                if (!progress.onProgress(index * 100 / segments.size)) return false
                if (!copy(segment, headers, out, SegmentProgress(progress), 0L, -1L)) return false
            }
        }

        progress.onProgress(100)
        return true
    }

    private fun entries(playlist: String, playlistUrl: String): List<String> {
        val base = try {
            URI(playlistUrl)
        } catch (e: Exception) {
            return emptyList()
        }

        return playlist.split("\n")
                .map { it.trim() }
                .filter { it.isNotEmpty() && !it.startsWith("#") }
                .mapNotNull { runCatching { base.resolve(it).toString() }.getOrNull() }
    }

    private fun readText(url: String, headers: Map<String, String>): String? {
        val response = client.newCall(request(url, headers)).execute()

        return response.use {
            if (!it.isSuccessful) null else it.body?.string()
        }
    }

    private fun copy(url: String, headers: Map<String, String>, out: OutputStream,
                     progress: Progress, written: Long, knownTotal: Long): Boolean {
        val response = client.newCall(request(url, headers)).execute()

        return response.use outer@{
            val body = it.body
            if (!it.isSuccessful || body == null) {
                Log.e(TAG, "HTTP ${it.code} for $url")
                return@outer false
            }

            val total = if (knownTotal > 0) knownTotal else body.contentLength()
            val buffer = ByteArray(BUFFER_SIZE)
            var done = written

            body.byteStream().use { input ->
                while (true) {
                    val read = input.read(buffer)
                    if (read == -1) break

                    out.write(buffer, 0, read)
                    done += read

                    val percent = if (total > 0) (done * 100 / total).toInt() else -1
                    if (!progress.onProgress(percent)) return@outer false
                }
            }
            true
        }
    }

    private fun request(url: String, headers: Map<String, String>): Request {
        val builder = Request.Builder().url(url)
        headers.forEach { (name, value) -> builder.addHeader(name, value) }

        return builder.build()
    }

    private class SegmentProgress(private val delegate: Progress) : Progress {
        override fun onProgress(percent: Int) = delegate.onProgress(-1)
    }

    private class NoRecursionProgress(private val delegate: Progress) : Progress {
        override fun onProgress(percent: Int) = delegate.onProgress(percent)
    }
}