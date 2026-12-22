package com.gnoemes.shikimori.presentation.presenter.series.download

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.gnoemes.shikimori.databinding.ItemDownloadHostingBinding
import com.gnoemes.shikimori.entity.series.presentation.TranslationVideo
import com.gnoemes.shikimori.utils.onClick

class SeriesDownloadHostingAdapter(
        private val items: List<TranslationVideo>,
        private val callback: SeriesDownloadHostingDialog.Callback?,
        private val onAction: () -> Unit
) : RecyclerView.Adapter<SeriesDownloadHostingAdapter.ViewHolder>() {

    override fun getItemCount(): Int = items.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder =
            ViewHolder(ItemDownloadHostingBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(items[position])
    }

    inner class ViewHolder(private val binding: ItemDownloadHostingBinding) : RecyclerView.ViewHolder(binding.root) {

        private lateinit var item: TranslationVideo

        init {
            binding.hostingContainer.onClick { callback?.onDownloadHostingSelected(item); onAction.invoke() }
        }

        fun bind(item: TranslationVideo) {
            this.item = item
            binding.hostingView.text = item.videoHosting.synonymType
        }
    }
}