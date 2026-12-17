package com.gnoemes.shikimori.presentation.view.settings.fragments

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.gnoemes.shikimori.databinding.ItemHostingFilterBinding
import com.gnoemes.shikimori.utils.clearAndAddAll
import com.gnoemes.shikimori.utils.onClick
import com.gnoemes.shikimori.utils.visibleIf

class HostingFilterAdapter(
        private val toggleCallback: (String, Boolean) -> Unit,
        private val deleteCallback: (String) -> Unit
) : RecyclerView.Adapter<HostingFilterAdapter.ViewHolder>() {

    data class Item(val domain: String, val hidden: Boolean, val canDelete: Boolean)

    private val items = mutableListOf<Item>()

    override fun getItemCount(): Int = items.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder =
            ViewHolder(ItemHostingFilterBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: ViewHolder, position: Int) = holder.bind(items[position])

    fun bindItems(newItems: List<Item>) {
        items.clearAndAddAll(newItems)
        notifyDataSetChanged()
    }

    fun remove(domain: String) {
        val index = items.indexOfFirst { it.domain == domain }
        if (index < 0) return

        items.removeAt(index)
        notifyItemRemoved(index)
    }

    inner class ViewHolder(private val binding: ItemHostingFilterBinding) : RecyclerView.ViewHolder(binding.root) {

        private lateinit var item: Item

        init {
            binding.root.onClick { toggle() }
            binding.deleteView.onClick { deleteCallback.invoke(item.domain) }
        }

        fun bind(item: Item) {
            this.item = item
            binding.hostingName.text = item.domain
            binding.hostingCheckBox.isChecked = item.hidden
            binding.deleteView.visibleIf { item.canDelete }
        }

        private fun toggle() {
            val position = adapterPosition
            if (position == RecyclerView.NO_POSITION) return

            val hidden = !binding.hostingCheckBox.isChecked

            binding.hostingCheckBox.isChecked = hidden
            item = item.copy(hidden = hidden)
            items[position] = item

            toggleCallback.invoke(item.domain, hidden)
        }
    }
}