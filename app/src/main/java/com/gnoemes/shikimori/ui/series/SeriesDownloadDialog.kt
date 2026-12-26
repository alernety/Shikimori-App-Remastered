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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.unit.sp
import androidx.fragment.app.DialogFragment
import com.gnoemes.shikimori.R
import com.gnoemes.shikimori.entity.series.domain.Video
import com.gnoemes.shikimori.entity.series.presentation.SeriesDownloadItem
import com.gnoemes.shikimori.ui.theme.ShikimoriAppTheme
import com.gnoemes.shikimori.utils.withArgs
import com.google.android.material.bottomsheet.BottomSheetDialog

class SeriesDownloadDialog : DialogFragment() {

    companion object {
        fun newInstance(title: String, items: List<SeriesDownloadItem>) = SeriesDownloadDialog().withArgs {
            putString(TITLE_KEY, title)
            putParcelableArray(ITEMS_KEY, items.toTypedArray())
        }

        private const val TITLE_KEY = "TITLE_KEY"
        private const val ITEMS_KEY = "ITEMS_KEY"
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val callback = parentFragment as? SeriesDownloadCallback
        val items = downloadItems()
        val mergeNotice = items.any { item -> item.video.tracks.any { track -> track.url == item.url && track.audioUrl != null } }

        return BottomSheetDialog(requireContext()).apply {
            setContentView(
                    ComposeView(requireContext()).apply {
                        setContent {
                            ShikimoriAppTheme {
                                SeriesDownloadSheet(
                                        items = items,
                                        mergeNotice = mergeNotice,
                                        onDownload = { url, video ->
                                            callback?.onDownload(url, video)
                                            dismiss()
                                        },
                                        onShare = { item ->
                                            callback?.onShare(item)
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
    private fun downloadItems(): List<SeriesDownloadItem> =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                arguments?.getParcelableArray(ITEMS_KEY, SeriesDownloadItem::class.java)
                        ?.map { it as SeriesDownloadItem }
                        ?.toList()
            } else {
                arguments?.getParcelableArray(ITEMS_KEY)
                        ?.map { it as SeriesDownloadItem }
                        ?.toList()
            } ?: emptyList()

    interface SeriesDownloadCallback {
        fun onDownload(url: String, video: Video)
        fun onShare(item: SeriesDownloadItem)
    }
}

@Composable
private fun SeriesDownloadSheet(
        items: List<SeriesDownloadItem>,
        mergeNotice: Boolean,
        onDownload: (String, Video) -> Unit,
        onShare: (SeriesDownloadItem) -> Unit
) {
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
        if (mergeNotice) {
            Text(
                    text = stringResource(R.string.download_will_be_merged),
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(16.dp)
            )
        }
        items.forEach { item ->
            SeriesDownloadRow(
                    item = item,
                    onDownload = { onDownload(item.url, item.video) },
                    onShare = { onShare(item) }
            )
        }
    }
}

@Composable
private fun SeriesDownloadRow(item: SeriesDownloadItem, onDownload: () -> Unit, onShare: () -> Unit) {
    Card(
            shape = RoundedCornerShape(4.dp),
            colors = CardDefaults.cardColors(containerColor = Color.Transparent),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp).clickable { onDownload() }
    ) {
        Row(
                modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp),
                verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                    text = item.hosting,
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.padding(vertical = 12.dp)
            )
            Text(
                    text = item.quality.orEmpty(),
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.weight(1f).padding(start = 16.dp, top = 12.dp, bottom = 12.dp)
            )
            IconButton(onClick = onShare) {
                Icon(painterResource(R.drawable.ic_sharing), contentDescription = stringResource(R.string.common_share))
            }
        }
    }
}