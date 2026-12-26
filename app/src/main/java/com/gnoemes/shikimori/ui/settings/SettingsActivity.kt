package com.gnoemes.shikimori.ui.settings

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.provider.DocumentsContract
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.lifecycleScope
import com.gnoemes.shikimori.entity.app.domain.Constants
import com.gnoemes.shikimori.ui.auth.AuthActivity
import com.gnoemes.shikimori.ui.theme.ShikimoriAppTheme
import com.gnoemes.shikimori.ui.update.ChangelogSheetFragment
import com.gnoemes.shikimori.utils.setTheme
import com.gnoemes.shikimori.utils.toUri
import kotlinx.coroutines.launch

class SettingsActivity : FragmentActivity() {

    private val holder by lazy { SettingsStateHolder(this) }

    private val folderChooserLauncher = registerForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) getPathFromTreeUri(uri)?.let { holder.setDownloadFolder(it) }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        setTheme()
        super.onCreate(savedInstanceState)

        val goBack = {
            if (holder.uiState.value.destination == SettingsDestination.ROOT) finish()
            else holder.goRoot()
        }
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() = goBack()
        })

        lifecycleScope.launch {
            holder.events.collect { event ->
                when (event) {
                    is SettingsEvent.OpenWeb -> startActivity(Intent(Intent.ACTION_VIEW, event.url.toUri()))
                    SettingsEvent.OpenFolderPicker -> folderChooserLauncher.launch(null)
                    SettingsEvent.Anime365Auth -> startActivity(AuthActivity.anime365Auth(this@SettingsActivity))
                    SettingsEvent.ShowChangelog -> showChangelog()
                    SettingsEvent.ShowBackup -> showBackupDialog()
                }
            }
        }

        setContent {
            ShikimoriAppTheme {
                SettingsScreen(holder, onBack = goBack)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        holder.sync()
    }

    private fun showChangelog() {
        val sheet = ChangelogSheetFragment.fromPreferences(this)
        if (sheet != null) sheet.show(supportFragmentManager, ChangelogSheetFragment.TAG)
        else startActivity(Intent(Intent.ACTION_VIEW, Constants.GITHUB_RELEASES_URL.toUri()))
    }

    private fun showBackupDialog() {
        BackupDialog().apply {
            onBackupRestored = { holder.sync() }
        }.show(supportFragmentManager, "BackupDialog")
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