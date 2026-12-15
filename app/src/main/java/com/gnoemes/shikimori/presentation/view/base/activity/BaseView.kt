package com.gnoemes.shikimori.presentation.view.base.activity

import androidx.annotation.StringRes
import moxy.MvpView
import moxy.viewstate.strategy.AddToEndSingleStrategy
import moxy.viewstate.strategy.AddToEndStrategy
import moxy.viewstate.strategy.SkipStrategy
import moxy.viewstate.strategy.StateStrategyType

@StateStrategyType(AddToEndSingleStrategy::class)
interface BaseView : MvpView {

    fun hideSoftInput()

    fun onShowLoading() = Unit

    fun onHideLoading() = Unit

    fun setTitle(title: String)

    fun setTitle(@StringRes stringRes: Int)

    fun showEmptyView() = Unit

    fun hideEmptyView() = Unit

    fun showNetworkView() = Unit

    fun hideNetworkView() = Unit

    fun showContent(show : Boolean) = Unit

    fun onShowLightLoading() = Unit

    fun onHideLightLoading() = Unit

    fun showSystemMessage(message: String?) = Unit
}