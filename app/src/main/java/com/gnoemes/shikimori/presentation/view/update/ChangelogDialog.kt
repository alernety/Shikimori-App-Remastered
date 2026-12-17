package com.gnoemes.shikimori.presentation.view.update

import android.content.Context
import android.os.Bundle
import android.text.method.LinkMovementMethod
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import com.gnoemes.shikimori.R
import com.gnoemes.shikimori.data.local.services.impl.AppUpdateService
import com.gnoemes.shikimori.databinding.DialogBaseBottomSheetBinding
import com.gnoemes.shikimori.databinding.DialogChangelogBinding
import com.gnoemes.shikimori.entity.app.domain.SettingsExtras
import com.gnoemes.shikimori.presentation.view.base.fragment.BaseBottomSheetDialogFragment
import com.gnoemes.shikimori.utils.MarkdownRenderer
import com.gnoemes.shikimori.utils.addBackButton
import com.gnoemes.shikimori.utils.dimenAttr
import com.gnoemes.shikimori.utils.getDefaultSharedPreferences
import com.gnoemes.shikimori.utils.onClick
import com.gnoemes.shikimori.utils.withArgs

class ChangelogDialog : BaseBottomSheetDialogFragment() {

    companion object {
        const val TAG = "ChangelogDialog"

        private const val ARGUMENT_VERSION = "ARGUMENT_VERSION"
        private const val ARGUMENT_CHANGELOG = "ARGUMENT_CHANGELOG"
        private const val ARGUMENT_APK_URL = "ARGUMENT_APK_URL"

        fun newInstance(version: String, changelog: String?, apkUrl: String?) = ChangelogDialog().withArgs {
            putString(ARGUMENT_VERSION, version)
            putString(ARGUMENT_CHANGELOG, changelog)
            putString(ARGUMENT_APK_URL, apkUrl)
        }

        fun fromPreferences(context: Context): ChangelogDialog? {
            val prefs = context.getDefaultSharedPreferences()
            val version = prefs.getString(SettingsExtras.NEW_VERSION_TAG, null)

            return if (version.isNullOrBlank()) null
            else newInstance(version,
                    prefs.getString(SettingsExtras.NEW_VERSION_CHANGELOG, null),
                    prefs.getString(SettingsExtras.NEW_VERSION_APK_URL, null))
        }
    }

    private var baseBinding: DialogBaseBottomSheetBinding? = null
    private var dialogBinding: DialogChangelogBinding? = null

    private val version: String
        get() = arguments?.getString(ARGUMENT_VERSION).orEmpty()

    override fun onAttach(context: Context) {
        super.onAttach(context)
        peekHeight = context.dimenAttr(android.R.attr.actionBarSize)
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        baseBinding = DialogBaseBottomSheetBinding.inflate(inflater, container, false)
        val bb = baseBinding ?: return null
        dialogBinding = DialogChangelogBinding.inflate(inflater, bb.fragmentContent, true)
        return bb.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val b = dialogBinding ?: return

        val changelog = arguments?.getString(ARGUMENT_CHANGELOG)
        val apkUrl = arguments?.getString(ARGUMENT_APK_URL)?.takeIf { it.isNotBlank() }

        baseBinding?.toolbar?.let { toolbar ->
            toolbar.title = getString(R.string.update_changelog_title, version)
            toolbar.addBackButton(R.drawable.ic_close) { dismiss() }
        }

        b.changelogView.text =
                if (changelog.isNullOrBlank()) getString(R.string.update_changelog_empty)
                else MarkdownRenderer.render(changelog)
        b.changelogView.movementMethod = LinkMovementMethod.getInstance()

        b.downloadButton.visibility = if (apkUrl == null) View.GONE else View.VISIBLE
        b.downloadButton.onClick {
            val target = context
            if (target != null && apkUrl != null) AppUpdateService.download(target, version, apkUrl)
            dismiss()
        }
    }

    override fun onDestroyView() {
        baseBinding = null
        dialogBinding = null
        super.onDestroyView()
    }

    override fun getDialogLayout(): Int = R.layout.dialog_changelog
}