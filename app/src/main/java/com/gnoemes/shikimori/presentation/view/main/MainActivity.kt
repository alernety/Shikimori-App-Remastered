package com.gnoemes.shikimori.presentation.view.main

import android.Manifest
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.util.Log
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentTransaction
import moxy.presenter.InjectPresenter
import moxy.presenter.ProvidePresenter
import com.google.firebase.crashlytics.FirebaseCrashlytics
import com.gnoemes.shikimori.BuildConfig
import com.gnoemes.shikimori.R
import com.gnoemes.shikimori.databinding.ActivityMainBinding
import com.gnoemes.shikimori.databinding.LayoutBottomBarBinding
import com.gnoemes.shikimori.entity.app.domain.AnalyticEvent
import com.gnoemes.shikimori.entity.app.domain.Constants
import com.gnoemes.shikimori.entity.app.domain.SettingsExtras
import com.gnoemes.shikimori.data.local.services.impl.AppUpdateService
import com.gnoemes.shikimori.data.network.GithubApi
import com.gnoemes.shikimori.entity.app.data.GithubReleaseResponse
import com.gnoemes.shikimori.entity.main.BottomScreens
import com.gnoemes.shikimori.presentation.presenter.main.MainPresenter
import com.gnoemes.shikimori.presentation.view.update.ChangelogDialog
import com.gnoemes.shikimori.presentation.view.base.activity.BaseActivity
import com.gnoemes.shikimori.presentation.view.base.fragment.BottomNavigationProvider
import com.gnoemes.shikimori.presentation.view.base.fragment.RouterProvider
import com.gnoemes.shikimori.presentation.view.base.fragment.TabContainer
import com.gnoemes.shikimori.presentation.view.bottom.BottomTabContainer
import com.gnoemes.shikimori.utils.*
import com.gnoemes.shikimori.utils.navigation.SupportAppNavigator
import com.google.firebase.firestore.FirebaseFirestore
import io.reactivex.schedulers.Schedulers
import ru.terrakok.cicerone.Navigator
import ru.terrakok.cicerone.NavigatorHolder
import ru.terrakok.cicerone.Router
import ru.terrakok.cicerone.commands.Command
import ru.terrakok.cicerone.commands.Replace
import javax.inject.Inject

class MainActivity : BaseActivity<MainPresenter, MainView>(), MainView, RouterProvider, BottomNavigationProvider {

    companion object {
        const val EXTRA_SHOW_CHANGELOG = "EXTRA_SHOW_CHANGELOG"
    }

    @InjectPresenter
    lateinit var mainPresenter: MainPresenter

    @ProvidePresenter
    fun providePresenter(): MainPresenter = presenterProvider.get()

    @Inject
    lateinit var localNavigatorHolder: NavigatorHolder

    @Inject
    lateinit var githubApi: GithubApi

    private lateinit var binding: ActivityMainBinding
    private lateinit var bottomBinding: LayoutBottomBarBinding

    private val tabs = arrayOf(
            Tab(R.id.tab_rates, BottomScreens.RATES),
            Tab(R.id.tab_calendar, BottomScreens.CALENDAR),
            Tab(R.id.tab_search, BottomScreens.SEARCH),
            Tab(R.id.tab_main, BottomScreens.MAIN),
            Tab(R.id.tab_more, BottomScreens.MORE)
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        
        bottomBinding = binding.includedLayoutBottomBar

        initBottomNav()
        initContainer()
        initInsets()
        if (savedInstanceState == null) {
            syncValues()
            checkForUpdate()
        }

        showChangelogIfRequested()
    }

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        setIntent(intent)
        showChangelogIfRequested()
    }

    private fun initInsets() {
        bottomBinding.bottomNav.applySystemBarInsets(bottom = true)
        findViewById<View>(R.id.activity_container).applySystemBarInsets(bottom = true)
    }

    private fun initBottomNav() {
        bottomBinding.bottomNav.setOnNavigationItemSelectedListener { item ->
            val tab = tabs.find { it.id == item.itemId }!!
            analyzeNavigation(tab.screenKey)
            presenter.onTabItemSelected(tab.screenKey)
            true
        }
        bottomBinding.bottomNav.setOnNavigationItemReselectedListener { item ->
            val tab = tabs.find { it.id == item.itemId }!!
            presenter.onTabItemReselected(tab.screenKey)
        }

        bottomBinding.navbarDivider.visibleIf { getCurrentTheme != R.style.ShikimoriAppTheme_Amoled }
    }

    private fun initContainer() {
        val fm = fragmentManager
        val ta = fm.beginTransaction()
        tabs.forEach { tab ->
            var fragment: Fragment? = fm.findFragmentByTag(tab.screenKey)
            if (fragment == null) {
                fragment = BottomTabContainer.newInstance()
                ta.add(R.id.activity_container, fragment, tab.screenKey)
                        .detach(fragment)
            }
        }
        ta.commitNow()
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

    private fun checkForUpdate() {
        if (!getDefaultSharedPreferences().getBoolean(SettingsExtras.CHECK_UPDATES_ON_START, true)) return

        githubApi.getLatestRelease()
                .subscribeOn(Schedulers.io())
                .subscribe({ onReleaseChecked(it) }, { FirebaseCrashlytics.getInstance().recordException(it) })
    }

    private fun onReleaseChecked(release: GithubReleaseResponse) {
        val hasUpdate = compareVersions(release.tag, BuildConfig.VERSION_NAME) > 0
        val prefs = getDefaultSharedPreferences()

        prefs.putBoolean(SettingsExtras.NEW_VERSION_AVAILABLE, hasUpdate)

        if (!hasUpdate) {
            prefs.remove(SettingsExtras.NEW_VERSION_TAG)
            prefs.remove(SettingsExtras.NEW_VERSION_CHANGELOG)
            prefs.remove(SettingsExtras.NEW_VERSION_APK_URL)
            return
        }

        val version = release.tag.orEmpty().trimStart('v', 'V')

        prefs.putString(SettingsExtras.NEW_VERSION_TAG, version)
        prefs.putString(SettingsExtras.NEW_VERSION_CHANGELOG, release.localizedBody)
        prefs.putString(SettingsExtras.NEW_VERSION_APK_URL, release.apkUrl)

        AppUpdateService.notifyAvailable(applicationContext, version, release.apkUrl)
    }

    private fun showChangelogIfRequested() {
        if (intent?.getBooleanExtra(EXTRA_SHOW_CHANGELOG, false) != true) return

        intent.removeExtra(EXTRA_SHOW_CHANGELOG)
        showChangelog()
    }

    private val notificationsLauncher = registerForActivityResult(
            ActivityResultContracts.RequestPermission()
    ) { }

    private fun showChangelog() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationsLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }

        val dialog = ChangelogDialog.fromPreferences(this)

        if (dialog != null) dialog.show(supportFragmentManager, ChangelogDialog.TAG)
        else startActivity(Intent(Intent.ACTION_VIEW, Constants.GITHUB_RELEASES_URL.toUri()))
    }

    private fun invokeTabRootActionOrClearBackStack(screenKey: String) {
        val fm = fragmentManager
        val fragment: Fragment? = fm.findFragmentByTag(screenKey)
        fragment.ifNotNull {
            if (it is TabContainer && it.invokeTabRootAction())
            else (it as RouterProvider).localRouter.backTo(null)
        }
    }

    private fun clearBackStack(screenKey: String) {
        val fm = fragmentManager
        val fragment: Fragment? = fm.findFragmentByTag(screenKey)
        fragment.ifNotNull {
            (it as RouterProvider).localRouter.backTo(null)
        }
    }

    private fun analyzeNavigation(screenKey: String) {
        presenter.apply {
            when (screenKey) {
                BottomScreens.RATES -> logEvent(AnalyticEvent.NAVIGATION_BOTTOM_RATES)
                BottomScreens.CALENDAR -> logEvent(AnalyticEvent.NAVIGATION_BOTTOM_CALENDAR)
                BottomScreens.SEARCH -> logEvent(AnalyticEvent.NAVIGATION_BOTTOM_SEARCH)
                BottomScreens.MAIN -> logEvent(AnalyticEvent.NAVIGATION_BOTTOM_MAIN)
                BottomScreens.MORE -> logEvent(AnalyticEvent.NAVIGATION_BOTTOM_MORE)
            }
        }
    }

    override fun changeTab(screen: String) {
        val tab = tabs.find { it.screenKey == screen }
        if (tab != null) {
            clearBackStack(tab.screenKey)
            bottomBinding.bottomNav.selectedItemId = tab.id
        }
    }


    override fun getLayoutActivity(): Int = R.layout.activity_main

    override val presenter: MainPresenter
        get() = mainPresenter

    override fun getNavigator(): Navigator = object : SupportAppNavigator(this@MainActivity, fragmentManager, R.id.activity_container) {

        override fun createActivityIntent(context: Context?, screenKey: String?, data: Any?): Intent? = null

        override fun unknownScreen(command: Command?) {
            val message = getString(R.string.error_not_realized)
            Log.e("ERR", message)
            showSystemMessage(message)
        }

        override fun createFragment(screenKey: String?, data: Any?): Fragment? = null

        override fun showSystemMessage(message: String?) {
            Toast.makeText(this@MainActivity, message, Toast.LENGTH_SHORT).show()
        }

        override fun replace(command: Replace) {
            val fm = fragmentManager
            if (findViewById<View>(R.id.activity_container) == null) return
            val ta = fm.beginTransaction()
            tabs.forEach { tab ->
                val fragment = fm.findFragmentByTag(tab.screenKey) ?: return@forEach
                if (tab.screenKey == command.screen.screenKey) {
                    if (fragment.isDetached) {
                        ta.attach(fragment)
                    }
                    ta.show(fragment)
                } else {
                    ta.detach(fragment)
                }
            }
            ta.commitNow()
        }

        var canExit = false

        override fun exit() {
            if (!canExit) {
                presenter.viewState.showSystemMessage(getString(R.string.main_exit_message))
                canExit = true
                Handler().postDelayed({ canExit = false }, Constants.EXIT_TIMEOUT)
            } else {
                finish()
            }
        }

        override fun setupFragmentTransactionAnimation(command: Command?, currentFragment: Fragment?, nextFragment: Fragment?, ft: FragmentTransaction?) {
            if (command is Replace) {
                ft?.setCustomAnimations(android.R.animator.fade_in, android.R.animator.fade_out)
            }
        }
    }

    override fun getNavigatorHolder(): NavigatorHolder = localNavigatorHolder

    override val localRouter: Router
        get() = presenter.router

    override val localNavigator: Navigator
        get() = getNavigator()


    override fun setTitle(title: String) = Unit

    override fun clearMoreBackStack() = clearBackStack(BottomScreens.MORE)

    override fun clearMainBackStack() = clearBackStack(BottomScreens.MAIN)

    override fun searchActionOrClearSearchBackStack() = invokeTabRootActionOrClearBackStack(BottomScreens.SEARCH)

    override fun clearCalendarBackStack() = clearBackStack(BottomScreens.CALENDAR)

    override fun rateActionOrClearBackStack() = invokeTabRootActionOrClearBackStack(BottomScreens.RATES)


    data class Tab(
            val id: Int,
            val screenKey: String
    )
}
