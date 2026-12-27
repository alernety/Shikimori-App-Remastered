package com.gnoemes.shikimori.ui.main

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.Toast
import androidx.fragment.app.Fragment
import com.gnoemes.shikimori.R
import com.gnoemes.shikimori.entity.common.domain.KeyScreen
import com.gnoemes.shikimori.entity.main.BottomScreens
import com.gnoemes.shikimori.entity.main.LocalCiceroneHolder
import com.gnoemes.shikimori.presentation.presenter.common.RouteHolder
import com.gnoemes.shikimori.presentation.view.base.fragment.RouterProvider
import com.gnoemes.shikimori.presentation.view.base.fragment.TabRootFragment
import com.gnoemes.shikimori.utils.navigation.SupportAppNavigator
import dagger.hilt.android.AndroidEntryPoint
import ru.terrakok.cicerone.Cicerone
import ru.terrakok.cicerone.Navigator
import ru.terrakok.cicerone.Router
import ru.terrakok.cicerone.commands.Command
import javax.inject.Inject

@AndroidEntryPoint
class TabHostFragment : Fragment(), RouterProvider, TabHost {

    companion object {
        const val ARG_SCREEN = "arg_screen"
    }

    @Inject
    lateinit var ciceroneHolder: LocalCiceroneHolder

    private val stateHolder: MainStateHolder
        get() = (requireActivity() as MainActivity).mainStateHolder

    private val screenKey: String
        get() = arguments?.getString(ARG_SCREEN) ?: BottomScreens.RATES

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        return FrameLayout(inflater.context).apply { id = R.id.tab_fragment_container }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        stateHolder.registerTabHost(screenKey, this)
        if (childFragmentManager.findFragmentById(R.id.tab_fragment_container) == null) {
            getCicerone().router.replaceScreen(KeyScreen(screenKey, pendingNavigationData()))
        }
    }

    override fun onDestroyView() {
        stateHolder.unregisterTabHost(screenKey)
        super.onDestroyView()
    }

    override fun onResume() {
        super.onResume()
        getCicerone().navigatorHolder.setNavigator(localNavigator)
        pendingNavigationData()?.let { data ->
            getCicerone().router.replaceScreen(KeyScreen(screenKey, data))
        }
    }

    override fun onPause() {
        getCicerone().navigatorHolder.removeNavigator()
        super.onPause()
    }

    override val hasInnerBackStack: Boolean
        get() = childFragmentManager.backStackEntryCount > 0

    override fun popInnerBackStack() {
        localRouter.exit()
    }

    override fun invokeTabRootActionOrClearBackStack() {
        val fragment = childFragmentManager.findFragmentById(R.id.tab_fragment_container)
        if (fragment is TabRootFragment) fragment.onTabRootAction()
        else localRouter.backTo(null)
    }

    override val localRouter: Router
        get() = getCicerone().router

    override val localNavigator: Navigator
        get() = object : SupportAppNavigator(requireActivity(), childFragmentManager, R.id.tab_fragment_container) {
            override fun createFragment(screenKey: String?, data: Any?): Fragment? =
                    RouteHolder.createFragment(screenKey, data)

            override fun createActivityIntent(context: Context?, screenKey: String?, data: Any?): Intent? =
                    RouteHolder.createActivityIntent(context, screenKey, data)

            override fun showSystemMessage(message: String?) {
                Toast.makeText(context, message, Toast.LENGTH_LONG).show()
            }

            override fun exit() {
                stateHolder.confirmExit()
            }

            override fun unknownScreen(command: Command?) {
                showSystemMessage(getString(R.string.error_not_realized))
            }
        }

    private fun getCicerone(): Cicerone<Router> = ciceroneHolder.getCicerone(screenKey)

    private fun pendingNavigationData(): Any? = when (screenKey) {
        BottomScreens.SEARCH -> stateHolder.consumePendingSearchData()
        BottomScreens.RATES -> stateHolder.consumePendingRateData()
        else -> null
    }
}