package com.gnoemes.shikimori.utils

import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import android.os.Build
import java.io.File
import java.nio.ByteBuffer

object VideoMuxer {

    private const val DEFAULT_BUFFER_SIZE = 2 * 1024 * 1024

    val isSupported: Boolean
        get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN_MR2

    fun mux(videoPath: String, audioPath: String, outputPath: String): Boolean {
        if (!isSupported) return false

        var video: MediaExtractor? = null
        var audio: MediaExtractor? = null
        var muxer: MediaMuxer? = null

        return try {
            video = MediaExtractor().apply { setDataSource(videoPath) }
            audio = MediaExtractor().apply { setDataSource(audioPath) }

            val videoTrack = video.findTrack("video/")
            val audioTrack = audio.findTrack("audio/")
            if (videoTrack < 0 || audioTrack < 0) return false

            val videoFormat = video.getTrackFormat(videoTrack)
            val audioFormat = audio.getTrackFormat(audioTrack)

            muxer = MediaMuxer(outputPath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            val outVideo = muxer.addTrack(videoFormat)
            val outAudio = muxer.addTrack(audioFormat)
            muxer.start()

            val buffer = ByteBuffer.allocate(maxOf(videoFormat.maxInputSize(), audioFormat.maxInputSize()))
            video.copyTrack(videoTrack, muxer, outVideo, buffer)
            audio.copyTrack(audioTrack, muxer, outAudio, buffer)

            muxer.stop()
            true
        } catch (e: Throwable) {
            File(outputPath).takeIf { it.exists() }?.delete()
            false
        } finally {
            video.releaseQuietly()
            audio.releaseQuietly()
            muxer.releaseQuietly()
        }
    }

    private fun MediaExtractor.findTrack(mimePrefix: String): Int {
        for (i in 0 until trackCount) {
            val mime = getTrackFormat(i).getString(MediaFormat.KEY_MIME)
            if (mime != null && mime.startsWith(mimePrefix)) return i
        }
        return -1
    }

    private fun MediaFormat.maxInputSize(): Int =
            if (containsKey(MediaFormat.KEY_MAX_INPUT_SIZE)) getInteger(MediaFormat.KEY_MAX_INPUT_SIZE)
            else DEFAULT_BUFFER_SIZE

    private fun MediaExtractor.copyTrack(track: Int, muxer: MediaMuxer, outTrack: Int, buffer: ByteBuffer) {
        selectTrack(track)
        val info = MediaCodec.BufferInfo()

        while (true) {
            val size = readSampleData(buffer, 0)
            if (size < 0) break

            info.offset = 0
            info.size = size
            info.presentationTimeUs = sampleTime
            info.flags = sampleFlags

            muxer.writeSampleData(outTrack, buffer, info)
            advance()
        }

        unselectTrack(track)
    }

    private fun MediaExtractor?.releaseQuietly() = try {
        this?.release()
    } catch (e: Throwable) {
        Unit
    }

    private fun MediaMuxer?.releaseQuietly() = try {
        this?.release()
    } catch (e: Throwable) {
        Unit
    }
}