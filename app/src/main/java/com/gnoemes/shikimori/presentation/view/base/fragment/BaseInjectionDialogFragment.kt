package com.gnoemes.shikimori.presentation.view.base.fragment

import com.gnoemes.shikimori.presentation.presenter.base.BasePresenter
import com.gnoemes.shikimori.presentation.view.base.activity.BaseNetworkView
import javax.inject.Inject
import javax.inject.Provider

abstract class BaseInjectionDialogFragment<Presenter : BasePresenter<View>, View : BaseNetworkView> : BaseDialogFragment() {

    @Inject
    lateinit var presenterProvider: Provider<Presenter>

    abstract val presenter : Presenter
}