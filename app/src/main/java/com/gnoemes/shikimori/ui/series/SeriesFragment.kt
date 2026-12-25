package com.gnoemes.shikimori.ui.series

import android.Manifest
import android.content.ClipData
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.DocumentsContract
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import com.gnoemes.shikimori.R
import com.gnoemes.shikimori.entity.app.domain.SettingsExtras
import com.gnoemes.shikimori.entity.series.domain.PlayerType
import com.gnoemes.shikimori.entity.series.domain.Video
import com.gnoemes.shikimori.entity.series.presentation.EpisodesNavigationData
import com.gnoemes.shikimori.entity.series.presentation.SeriesDownloadItem
import com.gnoemes.shikimori.entity.series.presentation.SeriesNavigationData
import com.gnoemes.shikimori.entity.series.presentation.TranslationVideo
import com.gnoemes.shikimori.presentation.presenter.series.download.SeriesDownloadDialog
import com.gnoemes.shikimori.presentation.presenter.series.download.SeriesDownloadHostingDialog
import com.gnoemes.shikimori.presentation.view.base.fragment.RouterProvider
import com.gnoemes.shikimori.presentation.view.common.fragment.DescriptionDialogFragment
import com.gnoemes.shikimori.presentation.view.common.fragment.ListDialogFragment
import com.gnoemes.shikimori.presentation.view.series.episodes.EpisodesFragment
import com.gnoemes.shikimori.ui.theme.ShikimoriAppTheme
import com.gnoemes.shikimori.utils.clipboardManager
import com.gnoemes.shikimori.utils.putSetting
import com.gnoemes.shikimori.utils.withArgs
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

@AndroidEntryPoint
class SeriesFragment : Fragment(),
        PlayerSelectDialog.Callback,
        ListDialogFragment.DialogCallback,
        EpisodesFragment.EpisodesCallback,
        SeriesDownloadDialog.SeriesDownloadCallback,
        SeriesDownloadHostingDialog.Callback {

    private val viewModel: SeriesViewModel by viewModels()

    private val storagePermissionsLauncher = registerForActivityResult(
            ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        if (permissions.values.all { it }) {
            viewModel.onStoragePermissionsAccepted()
        }
    }

    private val folderChooserLauncher = registerForActivityResult(
            ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            val path = getPathFromTreeUri(uri)
            if (path != null) {
                putSetting(SettingsExtras.DOWNLOAD_FOLDER, path)
            }
            viewModel.onStoragePermissionsAccepted()
        }
    }

    companion object {
        fun newInstance(data: SeriesNavigationData) = SeriesFragment().withArgs { putParcelable(SERIES_NAVIGATION_DATA, data) }
        private const val SERIES_NAVIGATION_DATA = "SERIES_NAVIGATION_DATA"
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val root = FrameLayout(requireContext())
        val composeView = ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                ShikimoriAppTheme {
                    SeriesScreen(
                            viewModel = viewModel,
                            onBack = viewModel::onBack,
                            onCopyLink = ::copyHostingUrl
                    )
                }
            }
        }
        root.addView(
                composeView,
                FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
        )
        return root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        viewModel.localRouter = (parentFragment as RouterProvider).localRouter
        viewModel.start(navigationData())
        viewModel.onViewAttached()

        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.events.collect(::handleEvent)
        }
    }

    private fun navigationData(): SeriesNavigationData {
        @Suppress("DEPRECATION")
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            arguments?.getParcelable(SERIES_NAVIGATION_DATA, SeriesNavigationData::class.java)!!
        } else {
            arguments?.getParcelable(SERIES_NAVIGATION_DATA)!!
        }
    }

    private fun handleEvent(event: SeriesEvent) {
        when (event) {
            is SeriesEvent.SystemMessage -> event.text?.let {
                Toast.makeText(requireContext(), it, Toast.LENGTH_SHORT).show()
            }
            SeriesEvent.ShowPlayerDialog -> PlayerSelectDialog.newInstance()
                    .show(childFragmentManager, "PlayerSelect")
            is SeriesEvent.ShowDownloadDialog -> SeriesDownloadDialog.newInstance(event.title, event.items)
                    .show(childFragmentManager, "DownloadDialog")
            is SeriesEvent.ShowDownloadHostingDialog -> SeriesDownloadHostingDialog.newInstance(event.videos, event.hasUnsupported)
                    .show(childFragmentManager, "DownloadHostingDialog")
            is SeriesEvent.ShowAuthorDialog -> DescriptionDialogFragment.newInstance(titleRes = R.string.translation_authors, text = event.author)
                    .show(childFragmentManager, "AuthorsDialog")
            is SeriesEvent.ShowEpisodesDialog -> EpisodesFragment.newInstance(event.data)
                    .show(childFragmentManager, "EpisodeDialog")
            is SeriesEvent.ShowQualityChooser -> ListDialogFragment.newInstance().apply {
                setItems(event.items)
            }.show(childFragmentManager, "QualityDialog")
            SeriesEvent.ShowTracksNotFoundError -> Toast.makeText(requireContext(), R.string.series_tracks_empty, Toast.LENGTH_SHORT).show()
            SeriesEvent.ShowHostingChallengeError -> Toast.makeText(requireContext(), R.string.series_hosting_challenge, Toast.LENGTH_LONG).show()
            SeriesEvent.CheckStoragePermissions -> checkPermissions()
            SeriesEvent.ShowFolderChooser -> folderChooserLauncher.launch(null)
        }
    }

    override fun onPlayerSelected(playerType: PlayerType) = viewModel.onPlayerSelected(playerType)

    override fun dialogItemCallback(tag: String?, url: String) {
        if (tag == "QualityDialog") {
            viewModel.onQualityChoosed(url)
        }
    }

    override fun onDownload(url: String, video: Video) = viewModel.onTrackForDownloadSelected(url, video)
    override fun onShare(item: SeriesDownloadItem) = viewModel.onShare(item)
    override fun onDownloadHostingSelected(video: TranslationVideo) = viewModel.onDownloadHostingSelected(video)

    override fun onRateCreated(id: Long) = viewModel.onRateCreated(id)
    override fun onEpisodeSelected(episodeId: Long, episode: Int) = viewModel.onEpisodeSelected(episodeId, episode)

    private fun copyHostingUrl(video: TranslationVideo) {
        val url = video.webPlayerUrl
        if (url.isNullOrBlank()) return
        val context = context ?: return
        context.clipboardManager().setPrimaryClip(ClipData.newPlainText(video.videoHosting.synonymType, url))
        Toast.makeText(context, R.string.series_link_copied, Toast.LENGTH_SHORT).show()
    }

    private fun checkPermissions() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            viewModel.onStoragePermissionsAccepted()
            return
        }
        storagePermissionsLauncher.launch(
                arrayOf(
                        Manifest.permission.WRITE_EXTERNAL_STORAGE,
                        Manifest.permission.READ_EXTERNAL_STORAGE
                )
        )
    }

    private fun getPathFromTreeUri(uri: Uri): String? {
        if (DocumentsContract.isTreeUri(uri)) {
            val docId = DocumentsContract.getTreeDocumentId(uri)
            val parts = docId.split(":")
            if (parts.isNotEmpty() && parts[0] == "primary") {
                return Environment.getExternalStorageDirectory().absolutePath + "/" + parts.drop(1).joinToString(":")
            }
        }
        return null
    }
}