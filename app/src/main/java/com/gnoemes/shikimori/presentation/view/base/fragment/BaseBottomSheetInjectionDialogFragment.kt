package com.gnoemes.shikimori.presentation.view.base.fragment

import com.gnoemes.shikimori.presentation.presenter.base.BasePresenter
import com.gnoemes.shikimori.presentation.view.base.activity.BaseNetworkView
import javax.inject.Inject
import javax.inject.Provider

abstract class BaseBottomSheetInjectionDialogFragment<Presenter : BasePresenter<View>, View : BaseNetworkView> : BaseBottomSheetDialogFragment(), BaseFragmentView {

    @Inject
    lateinit var presenterProvider: Provider<Presenter>

    abstract val presenter : Presenter

    override fun onBackPressed() {
        dismiss()
    }

    override fun hideSoftInput() = Unit
    override fun setTitle(title: String) = Unit
    override fun setTitle(stringRes: Int) = Unit
}