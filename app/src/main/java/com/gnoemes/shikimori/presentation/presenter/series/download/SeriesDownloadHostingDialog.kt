package com.gnoemes.shikimori.presentation.presenter.series.download

import android.content.Context
import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.LinearLayoutManager
import com.gnoemes.shikimori.R
import com.gnoemes.shikimori.databinding.DialogSeriesDownloadHostingBinding
import com.gnoemes.shikimori.entity.series.presentation.TranslationVideo
import com.gnoemes.shikimori.presentation.view.base.fragment.BaseBottomSheetDialogFragment
import com.gnoemes.shikimori.utils.dimenAttr
import com.gnoemes.shikimori.utils.dp
import com.gnoemes.shikimori.utils.widgets.VerticalSpaceItemDecorator
import com.gnoemes.shikimori.utils.withArgs

class SeriesDownloadHostingDialog : BaseBottomSheetDialogFragment() {

    private var _binding: DialogSeriesDownloadHostingBinding? = null

    companion object {
        fun newInstance(videos: List<TranslationVideo>, hasUnsupported: Boolean) = SeriesDownloadHostingDialog().withArgs {
            putParcelableArray(VIDEOS_KEY, videos.toTypedArray())
            putBoolean(UNSUPPORTED_KEY, hasUnsupported)
        }

        private const val VIDEOS_KEY = "VIDEOS_KEY"
        private const val UNSUPPORTED_KEY = "UNSUPPORTED_KEY"
    }

    override fun onAttach(context: Context) {
        super.onAttach(context)
        peekHeight = context.dimenAttr(android.R.attr.actionBarSize)
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        _binding = DialogSeriesDownloadHostingBinding.inflate(inflater, container, false)
        return _binding!!.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val b = _binding ?: return

        @Suppress("DEPRECATION")
        val videos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            arguments?.getParcelableArray(VIDEOS_KEY, TranslationVideo::class.java)
                    ?.map { it as TranslationVideo }
                    ?.toList() ?: emptyList()
        } else {
            arguments?.getParcelableArray(VIDEOS_KEY)
                    ?.map { it as TranslationVideo }
                    ?.toList() ?: emptyList()
        }

        b.hostingUnsupportedNotice.visibility = if (arguments?.getBoolean(UNSUPPORTED_KEY) ?: false) View.VISIBLE else View.GONE
        val hostingAdapter = SeriesDownloadHostingAdapter(videos, (parentFragment as? Callback)) { dismiss() }

        with(b.recyclerView) {
            adapter = hostingAdapter
            layoutManager = LinearLayoutManager(context)
            val margin = context.dp(16)
            addItemDecoration(VerticalSpaceItemDecorator(context.dp(10), true, margin, margin))
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    override fun getDialogLayout(): Int = R.layout.dialog_series_download_hosting

    interface Callback {
        fun onDownloadHostingSelected(video: TranslationVideo)
    }
}