package com.gnoemes.shikimori.presentation.view.base.activity

import android.os.Bundle
import androidx.annotation.LayoutRes
import com.gnoemes.shikimori.R
import com.gnoemes.shikimori.presentation.presenter.base.BasePresenter
import com.gnoemes.shikimori.presentation.view.base.fragment.BackButtonListener
import com.gnoemes.shikimori.utils.inputMethodManager
import moxy.MvpDelegate
import ru.terrakok.cicerone.Navigator
import ru.terrakok.cicerone.NavigatorHolder
import javax.inject.Inject
import javax.inject.Provider

abstract class BaseActivity<Presenter : BasePresenter<View>, View : BaseView> : BaseThemedActivity(),
        BaseView {

    @Inject
    lateinit var presenterProvider: Provider<Presenter>

    private val mvpDelegate by lazy { MvpDelegate(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        mvpDelegate.onCreate(savedInstanceState)
    }

    override fun onStart() {
        super.onStart()
        mvpDelegate.onAttach()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        mvpDelegate.onSaveInstanceState(outState)
    }

    override fun onStop() {
        super.onStop()
        mvpDelegate.onDetach()
    }

    override fun onDestroy() {
        super.onDestroy()
        mvpDelegate.onDestroyView()
        if (isFinishing) mvpDelegate.onDestroy()
    }

    override fun onResumeFragments() {
        super.onResumeFragments()
        getNavigatorHolder().setNavigator(getNavigator())
    }

    override fun onPause() {
        getNavigatorHolder().removeNavigator()
        super.onPause()
    }


    @LayoutRes
    protected abstract fun getLayoutActivity(): Int

    protected abstract fun getNavigator(): Navigator

    protected abstract fun getNavigatorHolder(): NavigatorHolder

    protected abstract val presenter: Presenter


    override fun hideSoftInput() {
        inputMethodManager()?.hideSoftInputFromWindow(currentFocus?.windowToken, 0)
    }

    override fun onShowLoading() = Unit

    override fun onHideLoading() = Unit

    override fun onBackPressed() {
        val fragment = supportFragmentManager.findFragmentById(R.id.activity_container)
        if (fragment != null
                && fragment is BackButtonListener
                && (fragment as BackButtonListener).onBackPressed())
            return
        else presenter.onBackPressed()
    }
}
