package com.gnoemes.shikimori.ui.main

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.google.firebase.crashlytics.FirebaseCrashlytics
import com.google.firebase.firestore.FirebaseFirestore
import com.gnoemes.shikimori.R
import com.gnoemes.shikimori.entity.app.domain.Constants
import com.gnoemes.shikimori.entity.app.domain.SettingsExtras
import com.gnoemes.shikimori.presentation.view.base.activity.BaseThemedActivity
import com.gnoemes.shikimori.ui.theme.ShikimoriAppTheme
import com.gnoemes.shikimori.ui.update.ChangelogSheetFragment
import com.gnoemes.shikimori.ui.update.UpdateCheckRepository
import com.gnoemes.shikimori.utils.getDefaultSharedPreferences
import com.gnoemes.shikimori.utils.putString
import com.gnoemes.shikimori.utils.toUri
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : BaseThemedActivity() {

    companion object {
        const val EXTRA_SHOW_CHANGELOG = "EXTRA_SHOW_CHANGELOG"
    }

    @Inject
    lateinit var mainStateHolder: MainStateHolder

    @Inject
    lateinit var updateRepository: UpdateCheckRepository

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val notificationsLauncher = registerForActivityResult(
            ActivityResultContracts.RequestPermission()
    ) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        mainStateHolder.start()
        if (savedInstanceState == null) {
            syncValues()
            checkForUpdate()
        }

        showChangelogIfRequested()

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                mainStateHolder.onBackPressed()
            }
        })

        setContent {
            val state by mainStateHolder.state.collectAsState()

            ShikimoriAppTheme {
                MainScreen(state = state, onEvent = mainStateHolder::onEvent)

                LaunchedEffect(state.exitRequested) {
                    if (state.exitRequested) finish()
                }

                LaunchedEffect(state.showExitHint) {
                    if (state.showExitHint) {
                        Toast.makeText(this@MainActivity, getString(R.string.main_exit_message), Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        setIntent(intent)
        showChangelogIfRequested()
    }

    override fun onDestroy() {
        super.onDestroy()
        mainStateHolder.destroy()
    }

    private fun checkForUpdate() {
        scope.launch { updateRepository.checkForUpdate() }
    }

    private fun syncValues() {
        val db = FirebaseFirestore.getInstance()

        db.collection("app")
                .get()
                .addOnSuccessListener {
                    val donationLink = it.documents.firstOrNull()?.data?.get("donationLink") as? String

                    getDefaultSharedPreferences().putString(SettingsExtras.DONATION_LINK, donationLink)
                }.addOnFailureListener { FirebaseCrashlytics.getInstance().recordException(it) }
    }

    private fun showChangelogIfRequested() {
        if (intent?.getBooleanExtra(EXTRA_SHOW_CHANGELOG, false) != true) return

        intent.removeExtra(EXTRA_SHOW_CHANGELOG)
        showChangelog()
    }

    private fun showChangelog() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationsLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }

        val sheet = ChangelogSheetFragment.fromPreferences(this)

        if (sheet != null) sheet.show(supportFragmentManager, ChangelogSheetFragment.TAG)
        else startActivity(Intent(Intent.ACTION_VIEW, Constants.GITHUB_RELEASES_URL.toUri()))
    }
}