package com.gnoemes.shikimori.presentation.view.settings.fragments

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.widget.Toolbar
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.gnoemes.shikimori.R
import com.gnoemes.shikimori.databinding.DialogAddHostingBinding
import com.gnoemes.shikimori.databinding.FragmentHostingFilterBinding
import com.gnoemes.shikimori.entity.app.domain.SettingsExtras
import com.gnoemes.shikimori.presentation.view.settings.ToolbarCallback
import com.gnoemes.shikimori.utils.HostingFilter
import com.gnoemes.shikimori.utils.colorAttr
import com.gnoemes.shikimori.utils.getDefaultSharedPreferences
import com.gnoemes.shikimori.utils.onClick
import com.gnoemes.shikimori.utils.putStringSet
import com.gnoemes.shikimori.utils.visibleIf

class HostingFilterFragment : Fragment(), Toolbar.OnMenuItemClickListener {

    private lateinit var binding: FragmentHostingFilterBinding

    private val adapter by lazy { HostingFilterAdapter(::onHostingToggled, ::confirmDelete) }

    private val prefs by lazy { context!!.getDefaultSharedPreferences() }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        binding = FragmentHostingFilterBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        (activity as? ToolbarCallback)?.showToolbarHint()

        binding.recyclerView.layoutManager = LinearLayoutManager(context)
        binding.recyclerView.adapter = adapter
        binding.addButton.onClick { showAddDialog() }

        showHostings()
    }

    override fun onDestroy() {
        super.onDestroy()
        (activity as? ToolbarCallback)?.hideToolbarHint()
    }

    override fun onMenuItemClick(item: MenuItem?): Boolean {
        if (item?.itemId == R.id.item_hint) showHint()
        return true
    }

    private fun showHint() {
        MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.settings_hosting_filter_hint_title)
                .setMessage(R.string.settings_hosting_filter_hint_message)
                .setPositiveButton(R.string.common_understand, null)
                .show()
    }

    private fun showHostings() {
        val hidden = hidden()
        val seen = seen()
        val all = (seen + manual() + hidden).distinct().sorted()

        adapter.bindItems(all.map {
            HostingFilterAdapter.Item(it, hidden.contains(it), canDelete = !seen.contains(it))
        })

        binding.emptyView.visibleIf { all.isEmpty() }
        binding.recyclerView.visibleIf { all.isNotEmpty() }
    }

    private fun onHostingToggled(domain: String, isHidden: Boolean) {
        val hidden = hidden().toMutableSet()

        if (isHidden) hidden.add(domain) else hidden.remove(domain)
        prefs.putStringSet(SettingsExtras.HIDDEN_HOSTINGS, hidden)
    }

    private fun showAddDialog() {
        val input = DialogAddHostingBinding.inflate(layoutInflater)

        val dialog = MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.settings_hosting_filter_dialog_title)
                .setView(input.root)
                .setNegativeButton(R.string.common_cancel, null)
                .setPositiveButton(R.string.settings_hosting_filter_add, null)
                .create()

        dialog.show()

        input.hostingInput.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) = showHint(input.hostingHint)
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
        })

        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
            val domain = HostingFilter.normalize(input.hostingInput.text.toString())

            if (domain == null) showError(input.hostingHint)
            else {
                addHidden(domain)
                dialog.dismiss()
            }
        }
    }

    private fun addHidden(domain: String) {
        prefs.putStringSet(SettingsExtras.MANUAL_HOSTINGS, manual() + domain)
        prefs.putStringSet(SettingsExtras.HIDDEN_HOSTINGS, hidden() + domain)
        showHostings()
    }

    private fun confirmDelete(domain: String) {
        MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.settings_hosting_filter_delete)
                .setMessage(R.string.settings_hosting_filter_delete_message)
                .setNegativeButton(R.string.common_cancel, null)
                .setPositiveButton(R.string.settings_hosting_filter_delete) { _, _ -> delete(domain) }
                .show()
    }

    private fun delete(domain: String) {
        prefs.putStringSet(SettingsExtras.MANUAL_HOSTINGS, manual() - domain)
        prefs.putStringSet(SettingsExtras.HIDDEN_HOSTINGS, hidden() - domain)

        adapter.remove(domain)
        showEmptyIfNeeded()
    }

    private fun showEmptyIfNeeded() {
        val empty = adapter.itemCount == 0

        binding.emptyView.visibleIf { empty }
        binding.recyclerView.visibleIf { !empty }
    }

    private fun showHint(hint: TextView) {
        hint.setText(R.string.settings_hosting_filter_input_hint)
        hint.setTextColor(requireContext().colorAttr(R.attr.colorOnSurface))
    }

    private fun showError(hint: TextView) {
        hint.setText(R.string.settings_hosting_filter_input_error)
        hint.setTextColor(ContextCompat.getColor(requireContext(), R.color.colorSecondary_red))
    }

    private fun seen(): Set<String> = prefs.getStringSet(SettingsExtras.SEEN_HOSTINGS, emptySet()).orEmpty()

    private fun manual(): Set<String> = prefs.getStringSet(SettingsExtras.MANUAL_HOSTINGS, emptySet()).orEmpty()

    private fun hidden(): Set<String> = prefs.getStringSet(SettingsExtras.HIDDEN_HOSTINGS, emptySet()).orEmpty()
}