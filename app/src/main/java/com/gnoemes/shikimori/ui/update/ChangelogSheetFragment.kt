package com.gnoemes.shikimori.ui.update

import android.app.Dialog
import android.content.Context
import android.os.Bundle
import androidx.compose.ui.platform.ComposeView
import androidx.fragment.app.DialogFragment
import com.gnoemes.shikimori.data.local.services.impl.AppUpdateService
import com.gnoemes.shikimori.entity.app.domain.SettingsExtras
import com.gnoemes.shikimori.ui.theme.ShikimoriAppTheme
import com.gnoemes.shikimori.utils.getDefaultSharedPreferences
import com.google.android.material.bottomsheet.BottomSheetDialog

class ChangelogSheetFragment : DialogFragment() {

    companion object {
        const val TAG = "ChangelogSheetFragment"

        private const val ARG_VERSION = "version"
        private const val ARG_CHANGELOG = "changelog"
        private const val ARG_APK_URL = "apk_url"

        fun fromPreferences(context: Context): ChangelogSheetFragment? {
            val prefs = context.getDefaultSharedPreferences()
            val version = prefs.getString(SettingsExtras.NEW_VERSION_TAG, null)
            if (version.isNullOrBlank()) return null

            return ChangelogSheetFragment().apply {
                arguments = Bundle().apply {
                    putString(ARG_VERSION, version)
                    putString(ARG_CHANGELOG, prefs.getString(SettingsExtras.NEW_VERSION_CHANGELOG, null))
                    putString(ARG_APK_URL, prefs.getString(SettingsExtras.NEW_VERSION_APK_URL, null))
                }
            }
        }
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val args = requireArguments()
        val version = args.getString(ARG_VERSION).orEmpty()
        val changelog = args.getString(ARG_CHANGELOG)
        val apkUrl = args.getString(ARG_APK_URL)

        return BottomSheetDialog(requireContext()).apply {
            setContentView(
                    ComposeView(requireContext()).apply {
                        setContent {
                            ShikimoriAppTheme {
                                ChangelogSheet(
                                        version = version,
                                        changelog = changelog,
                                        apkUrl = apkUrl,
                                        onDownload = {
                                            apkUrl?.let { AppUpdateService.download(requireContext(), version, it) }
                                            dismiss()
                                        },
                                        onClose = { dismiss() }
                                )
                            }
                        }
                    }
            )
        }
    }
}