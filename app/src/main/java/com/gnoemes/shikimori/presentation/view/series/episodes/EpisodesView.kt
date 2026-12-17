package com.gnoemes.shikimori.presentation.view.series.episodes

import moxy.viewstate.strategy.SkipStrategy
import moxy.viewstate.strategy.StateStrategyType
import com.gnoemes.shikimori.entity.series.presentation.EpisodeViewModel
import com.gnoemes.shikimori.presentation.view.base.fragment.BaseFragmentView

interface EpisodesView : BaseFragmentView {

    fun showData(newItems: List<EpisodeViewModel>)

    fun scrollToPosition(pos : Int)

    fun showSearchEmpty()

    @StateStrategyType(SkipStrategy::class)
    fun showSearchView()

    @StateStrategyType(SkipStrategy::class)
    fun hideSearchView()

    @StateStrategyType(SkipStrategy::class)
    fun showEpisodeOptionsDialog(index: Int)

    @StateStrategyType(SkipStrategy::class)
    fun onEpisodeSelected(episodeId : Long, episode : Int)

    @StateStrategyType(SkipStrategy::class)
    fun onRateCreated(id : Long)

    fun showEmptyEpisodesView(show: Boolean)

    @StateStrategyType(SkipStrategy::class)
    override fun showSystemMessage(message: String?)

}