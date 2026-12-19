package com.gnoemes.shikimori.data.local.services.impl

import android.content.Context
import com.gnoemes.shikimori.entity.download.PendingMux
import com.gnoemes.shikimori.utils.VideoMuxer
import java.io.File

object PendingMuxDrainer {

    fun mux(context: Context, job: PendingMux): Boolean {
        if (!File(job.videoPath).exists() || !File(job.audioPath).exists()) return false

        val merged = VideoMuxer.mux(job.videoPath, job.audioPath, job.outputPath)
        if (merged) {
            File(job.videoPath).delete()
            File(job.audioPath).delete()
        }
        PendingMuxStore(context).remove(job)
        return merged
    }

    fun drain(context: Context) {
        PendingMuxStore(context).all().forEach { mux(context, it) }
    }
}