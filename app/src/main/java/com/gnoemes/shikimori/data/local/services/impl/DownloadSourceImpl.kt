package com.gnoemes.shikimori.data.local.services.impl

import android.content.Context
import com.gnoemes.shikimori.data.local.preference.SettingsSource
import com.gnoemes.shikimori.data.local.services.DownloadSource
import com.gnoemes.shikimori.entity.download.DownloadVideoData
import io.reactivex.Completable
import javax.inject.Inject

class DownloadSourceImpl @Inject constructor(
        private val context: Context,
        private val settingsSource: SettingsSource
) : DownloadSource {

    override fun downloadVideo(data: DownloadVideoData): Completable {
        return if (data.link.isNullOrBlank()) Completable.error(NoSuchElementException())
        else Completable.fromAction {
            val folder = settingsSource.downloadFolder
            if (folder.isBlank()) throw NoSuchElementException()

            VideoDownloadService.enqueue(context, data, folder)
        }
    }
}