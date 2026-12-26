package com.gnoemes.shikimori.ui.series

import android.app.Dialog
import android.os.Build
import android.os.Bundle
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.fragment.app.DialogFragment
import com.gnoemes.shikimori.R
import com.gnoemes.shikimori.entity.series.presentation.TranslationVideo
import com.gnoemes.shikimori.ui.theme.ShikimoriAppTheme
import com.gnoemes.shikimori.utils.withArgs
import com.google.android.material.bottomsheet.BottomSheetDialog

class SeriesDownloadHostingDialog : DialogFragment() {

    companion object {
        fun newInstance(videos: List<TranslationVideo>, hasUnsupported: Boolean) = SeriesDownloadHostingDialog().withArgs {
            putParcelableArray(VIDEOS_KEY, videos.toTypedArray())
            putBoolean(UNSUPPORTED_KEY, hasUnsupported)
        }

        private const val VIDEOS_KEY = "VIDEOS_KEY"
        private const val UNSUPPORTED_KEY = "UNSUPPORTED_KEY"
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val callback = parentFragment as? Callback
        val videos = hostingVideos()
        val unsupported = arguments?.getBoolean(UNSUPPORTED_KEY) ?: false

        return BottomSheetDialog(requireContext()).apply {
            setContentView(
                    ComposeView(requireContext()).apply {
                        setContent {
                            ShikimoriAppTheme {
                                SeriesDownloadHostingSheet(
                                        videos = videos,
                                        unsupported = unsupported,
                                        onSelect = { video ->
                                            callback?.onDownloadHostingSelected(video)
                                            dismiss()
                                        }
                                )
                            }
                        }
                    }
            )
        }
    }

    @Suppress("DEPRECATION")
    private fun hostingVideos(): List<TranslationVideo> =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                arguments?.getParcelableArray(VIDEOS_KEY, TranslationVideo::class.java)
                        ?.map { it as TranslationVideo }
                        ?.toList()
            } else {
                arguments?.getParcelableArray(VIDEOS_KEY)
                        ?.map { it as TranslationVideo }
                        ?.toList()
            } ?: emptyList()

    interface Callback {
        fun onDownloadHostingSelected(video: TranslationVideo)
    }
}

@Composable
private fun SeriesDownloadHostingSheet(videos: List<TranslationVideo>, unsupported: Boolean, onSelect: (TranslationVideo) -> Unit) {
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
        Text(
                text = stringResource(R.string.download_choose_hosting),
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp)
        )
        if (unsupported) {
            Text(
                    text = stringResource(R.string.download_choose_hosting_unsupported),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 6.dp)
            )
        }
        videos.forEach { video ->
            SeriesDownloadHostingRow(video, onSelect = { onSelect(video) })
        }
    }
}

@Composable
private fun SeriesDownloadHostingRow(video: TranslationVideo, onSelect: () -> Unit) {
    Card(
            shape = RoundedCornerShape(4.dp),
            colors = CardDefaults.cardColors(containerColor = Color.Transparent),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp).clickable { onSelect() }
    ) {
        Row(
                modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                    text = video.videoHosting.synonymType,
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.weight(1f)
            )
            Icon(
                    painterResource(R.drawable.ic_chevron_right),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(24.dp)
            )
        }
    }
}